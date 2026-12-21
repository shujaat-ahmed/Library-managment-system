package edu.athenaeum.library.service;

import edu.athenaeum.library.config.LibraryPolicyProperties;
import edu.athenaeum.library.dto.ReservationView;
import edu.athenaeum.library.exception.LibraryBusinessException;
import edu.athenaeum.library.model.*;
import edu.athenaeum.library.repository.BookRepository;
import edu.athenaeum.library.repository.LoanRepository;
import edu.athenaeum.library.repository.MemberRepository;
import edu.athenaeum.library.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ReservationService {

    public static final List<ReservationStatus> ACTIVE_STATUSES =
            List.of(ReservationStatus.WAITING, ReservationStatus.READY);

    private final ReservationRepository reservationRepository;
    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;
    private final LoanRepository loanRepository;
    private final LoanService loanService;
    private final LibraryPolicyProperties policy;

    public ReservationService(ReservationRepository reservationRepository,
                              BookRepository bookRepository,
                              MemberRepository memberRepository,
                              LoanRepository loanRepository,
                              LoanService loanService,
                              LibraryPolicyProperties policy) {
        this.reservationRepository = reservationRepository;
        this.bookRepository = bookRepository;
        this.memberRepository = memberRepository;
        this.loanRepository = loanRepository;
        this.loanService = loanService;
        this.policy = policy;
    }

    public List<ReservationView> getReservationsByFilter(String filter) {
        String key = filter == null ? "active" : filter.toLowerCase();
        List<Reservation> list = switch (key) {
            case "ready" -> reservationRepository.findByStatusInOrderByReservedAtAsc(List.of(ReservationStatus.READY));
            case "waiting" -> reservationRepository.findByStatusInOrderByReservedAtAsc(List.of(ReservationStatus.WAITING));
            case "closed" -> reservationRepository.findByStatusInOrderByReservedAtAsc(
                    List.of(ReservationStatus.FULFILLED, ReservationStatus.CANCELLED, ReservationStatus.EXPIRED));
            case "all" -> reservationRepository.findAllByOrderByStatusAscReservedAtAsc();
            default -> reservationRepository.findByStatusInOrderByReservedAtAsc(ACTIVE_STATUSES);
        };
        return toViews(list);
    }

    public List<ReservationView> getActiveReservationsForBook(Long bookId) {
        return toViews(reservationRepository.findByBookIdAndStatusInOrderByReservedAtAsc(bookId, ACTIVE_STATUSES));
    }

    public List<ReservationView> getActiveReservationsForMember(Long memberId) {
        return toViews(reservationRepository.findByMemberIdAndStatusInOrderByReservedAtAsc(memberId, ACTIVE_STATUSES));
    }

    public List<Reservation> getAllReservationsForMember(Long memberId) {
        return reservationRepository.findByMemberIdOrderByReservedAtDesc(memberId);
    }

    public Optional<ReservationView> getActiveReservationForMemberAndBook(Long bookId, Long memberId) {
        return reservationRepository.findFirstByBookIdAndMemberIdAndStatusIn(bookId, memberId, ACTIVE_STATUSES)
                .map(this::toView);
    }

    public long countActiveReservations() {
        return reservationRepository.countByStatusIn(ACTIVE_STATUSES);
    }

    public long countReadyReservations() {
        return reservationRepository.countByStatus(ReservationStatus.READY);
    }

    public long countWaitingForBook(Long bookId) {
        return reservationRepository.countByBookIdAndStatusIn(bookId, ACTIVE_STATUSES);
    }

    @Transactional
    public Reservation placeReservation(Long bookId, Long memberId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new LibraryBusinessException("Book not found."));
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new LibraryBusinessException("Member account not found."));

        if (!member.isActive()) {
            throw new LibraryBusinessException("Inactive accounts cannot place reservations.");
        }
        if (loanRepository.existsByBookIdAndMemberIdAndStatus(bookId, memberId, LoanStatus.ACTIVE)) {
            throw new LibraryBusinessException("You already have \"" + book.getTitle() + "\" checked out.");
        }
        if (reservationRepository.existsByBookIdAndMemberIdAndStatusIn(bookId, memberId, ACTIVE_STATUSES)) {
            throw new LibraryBusinessException("You already have an active reservation for \"" + book.getTitle() + "\".");
        }

        // Allow reserving when 0 copies are free OR when remaining copies are already held by READY reservations
        long readyCount = reservationRepository.countByBookIdAndStatusIn(bookId, List.of(ReservationStatus.READY));
        if (book.getAvailableCopies() > readyCount) {
            throw new LibraryBusinessException("Copies of \"" + book.getTitle() + "\" are available now — you can borrow it directly.");
        }

        Reservation reservation = new Reservation();
        reservation.setBook(book);
        reservation.setMember(member);
        reservation.setReservedAt(LocalDateTime.now());
        reservation.setStatus(ReservationStatus.WAITING);
        return reservationRepository.save(reservation);
    }

    @Transactional
    public String cancelReservation(Long reservationId, Long actorId, boolean isLibrarian) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new LibraryBusinessException("Reservation record not found."));

        if (!isLibrarian && !reservation.getMember().getId().equals(actorId)) {
            throw new LibraryBusinessException("You can only cancel your own reservations.");
        }
        if (!reservation.isActive()) {
            throw new LibraryBusinessException("This reservation is already closed.");
        }

        boolean wasReady = reservation.getStatus() == ReservationStatus.READY;
        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setReadyUntil(null);
        reservationRepository.save(reservation);

        // If a READY hold is released, promote the next waiting member in FIFO order
        if (wasReady && reservation.getBook().getAvailableCopies() > 0) {
            Optional<Reservation> next = reservationRepository.findFirstByBookIdAndStatusOrderByReservedAtAsc(
                    reservation.getBook().getId(), ReservationStatus.WAITING
            );
            if (next.isPresent()) {
                Reservation promoted = next.get();
                promoted.setStatus(ReservationStatus.READY);
                promoted.setReadyUntil(LocalDate.now().plusDays(policy.getReservationHoldDays()));
                reservationRepository.save(promoted);
                return "Reservation cancelled. Next member in queue (" + promoted.getMember().getFullName() + ") is now ready for pickup.";
            }
        }

        return "Reservation for \"" + reservation.getBook().getTitle() + "\" cancelled.";
    }

    @Transactional
    public Loan fulfillReservation(Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new LibraryBusinessException("Reservation record not found."));

        if (reservation.getStatus() != ReservationStatus.READY) {
            throw new LibraryBusinessException("Only reservations marked Ready for Pickup can be fulfilled.");
        }

        return loanService.issueLoan(
                reservation.getBook().getId(),
                reservation.getMember().getId(),
                LocalDate.now().plusDays(policy.getLoanDays()),
                "Fulfilled from reservation #" + reservation.getId()
        );
    }

    public boolean isBookHeldForOtherMember(Long bookId, Long memberId, int availableCopies) {
        List<Reservation> readyHolds = reservationRepository.findByBookIdAndStatusOrderByReservedAtAsc(
                bookId, ReservationStatus.READY
        );
        if (readyHolds.isEmpty()) {
            return false;
        }
        boolean userHasHold = memberId != null && readyHolds.stream()
                .anyMatch(r -> r.getMember().getId().equals(memberId));
        return !userHasHold && availableCopies <= readyHolds.size();
    }

    private List<ReservationView> toViews(List<Reservation> reservations) {
        List<ReservationView> views = new ArrayList<>();
        for (Reservation r : reservations) {
            views.add(toView(r));
        }
        return views;
    }

    private ReservationView toView(Reservation r) {
        long position = r.isActive()
                ? reservationRepository.findQueuePosition(r.getBook().getId(), ACTIVE_STATUSES, r.getReservedAt())
                : 0;
        return new ReservationView(r, position);
    }
}
