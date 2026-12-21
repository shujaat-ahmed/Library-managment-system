package edu.athenaeum.library.service;

import edu.athenaeum.library.config.LibraryPolicyProperties;
import edu.athenaeum.library.exception.LibraryBusinessException;
import edu.athenaeum.library.model.*;
import edu.athenaeum.library.repository.BookRepository;
import edu.athenaeum.library.repository.LoanRepository;
import edu.athenaeum.library.repository.MemberRepository;
import edu.athenaeum.library.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class LoanService {

    private final LoanRepository loanRepository;
    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;
    private final ReservationRepository reservationRepository;
    private final LibraryPolicyProperties policy;

    public LoanService(LoanRepository loanRepository,
                       BookRepository bookRepository,
                       MemberRepository memberRepository,
                       ReservationRepository reservationRepository,
                       LibraryPolicyProperties policy) {
        this.loanRepository = loanRepository;
        this.bookRepository = bookRepository;
        this.memberRepository = memberRepository;
        this.reservationRepository = reservationRepository;
        this.policy = policy;
    }

    public List<Loan> getLoansByFilter(String filter) {
        String key = filter == null ? "active" : filter.toLowerCase();
        return switch (key) {
            case "overdue" -> loanRepository.findOverdueLoans(LoanStatus.ACTIVE, LocalDate.now());
            case "returned" -> loanRepository.findByStatusOrderByReturnDateDescIdDesc(LoanStatus.RETURNED);
            case "all" -> loanRepository.findAllByOrderByStatusAscDueDateAscIdDesc();
            default -> loanRepository.findByStatusOrderByDueDateAsc(LoanStatus.ACTIVE);
        };
    }

    public List<Loan> getOverdueLoans() {
        return loanRepository.findOverdueLoans(LoanStatus.ACTIVE, LocalDate.now());
    }

    public List<Loan> getRecentLoans() {
        return loanRepository.findTop6ByOrderByLoanDateDescIdDesc();
    }

    public List<Loan> getActiveLoansForBook(Long bookId) {
        return loanRepository.findByBookIdAndStatusOrderByDueDateAsc(bookId, LoanStatus.ACTIVE);
    }

    public List<Loan> getActiveLoansForMember(Long memberId) {
        return loanRepository.findByMemberIdAndStatusOrderByDueDateAsc(memberId, LoanStatus.ACTIVE);
    }

    public List<Loan> getReturnedLoansForMember(Long memberId) {
        return loanRepository.findByMemberIdAndStatusOrderByReturnDateDescIdDesc(memberId, LoanStatus.RETURNED);
    }

    public long countActiveLoans() {
        return loanRepository.countByStatus(LoanStatus.ACTIVE);
    }

    public long countOverdueLoans() {
        return loanRepository.countOverdue(LoanStatus.ACTIVE, LocalDate.now());
    }

    public long countDueSoonLoans() {
        LocalDate today = LocalDate.now();
        return loanRepository.countDueSoon(LoanStatus.ACTIVE, today, today.plusDays(3));
    }

    public long countActiveForMember(Long memberId) {
        return loanRepository.countByMemberIdAndStatus(memberId, LoanStatus.ACTIVE);
    }

    public long countOverdueForMember(Long memberId) {
        return loanRepository.countMemberOverdue(memberId, LoanStatus.ACTIVE, LocalDate.now());
    }

    public boolean hasActiveLoan(Long bookId, Long memberId) {
        return loanRepository.existsByBookIdAndMemberIdAndStatus(bookId, memberId, LoanStatus.ACTIVE);
    }

    public BigDecimal getTotalAccruedOverdueFees(List<Loan> overdueLoans) {
        BigDecimal total = BigDecimal.ZERO;
        for (Loan loan : overdueLoans) {
            total = total.add(loan.calculateLateFee(policy.getDailyLateFee()));
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getDailyLateFee() {
        return policy.getDailyLateFee();
    }

    public int getDefaultLoanDays() {
        return policy.getLoanDays();
    }

    public int getMaxRenewals() {
        return policy.getMaxRenewals();
    }

    @Transactional
    public Loan issueLoan(Long bookId, Long memberId, LocalDate dueDate, String notes) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new LibraryBusinessException("Selected book not found."));
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new LibraryBusinessException("Selected member not found."));

        if (!member.isActive()) {
            throw new LibraryBusinessException("Cannot issue a loan to an inactive member account.");
        }
        if (loanRepository.existsByBookIdAndMemberIdAndStatus(bookId, memberId, LoanStatus.ACTIVE)) {
            throw new LibraryBusinessException(member.getFullName() + " already has an active loan for \"" + book.getTitle() + "\".");
        }
        if (book.getAvailableCopies() <= 0) {
            throw new LibraryBusinessException("All copies of \"" + book.getTitle() + "\" are currently checked out. Place a reservation instead.");
        }

        // Respect READY reservation holds so members cannot jump the queue
        List<Reservation> readyHolds = reservationRepository.findByBookIdAndStatusOrderByReservedAtAsc(
                bookId, ReservationStatus.READY
        );
        Optional<Reservation> membersReadyHold = readyHolds.stream()
                .filter(r -> r.getMember().getId().equals(memberId))
                .findFirst();

        if (!readyHolds.isEmpty() && membersReadyHold.isEmpty() && book.getAvailableCopies() <= readyHolds.size()) {
            throw new LibraryBusinessException(
                "The available copy of \"" + book.getTitle() + "\" is currently held for a reservation pickup."
            );
        }

        LocalDate today = LocalDate.now();
        LocalDate effectiveDueDate = (dueDate != null) ? dueDate : today.plusDays(policy.getLoanDays());
        if (effectiveDueDate.isBefore(today)) {
            throw new LibraryBusinessException("Due date cannot be earlier than today.");
        }

        book.setAvailableCopies(book.getAvailableCopies() - 1);
        bookRepository.save(book);

        // Fulfill any active reservation this member had for this book
        Optional<Reservation> activeReservation = reservationRepository.findFirstByBookIdAndMemberIdAndStatusIn(
                bookId, memberId, List.of(ReservationStatus.READY, ReservationStatus.WAITING)
        );
        activeReservation.ifPresent(r -> {
            r.setStatus(ReservationStatus.FULFILLED);
            r.setReadyUntil(null);
            reservationRepository.save(r);
        });

        Loan loan = new Loan();
        loan.setBook(book);
        loan.setMember(member);
        loan.setLoanDate(today);
        loan.setDueDate(effectiveDueDate);
        loan.setStatus(LoanStatus.ACTIVE);
        loan.setRenewalsCount(0);
        loan.setNotes((notes == null || notes.isBlank()) ? null : notes.trim());
        return loanRepository.save(loan);
    }

    @Transactional
    public String returnLoan(Long loanId, Long actorId, boolean isLibrarian) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new LibraryBusinessException("Loan record not found."));

        if (!isLibrarian && !loan.getMember().getId().equals(actorId)) {
            throw new LibraryBusinessException("You are only permitted to return your own borrowed books.");
        }
        if (loan.getStatus() == LoanStatus.RETURNED) {
            throw new LibraryBusinessException("This loan has already been marked as returned.");
        }

        loan.setStatus(LoanStatus.RETURNED);
        loan.setReturnDate(LocalDate.now());
        loanRepository.save(loan);

        Book book = loan.getBook();
        book.setAvailableCopies(Math.min(book.getTotalCopies(), book.getAvailableCopies() + 1));
        bookRepository.save(book);

        // Check if someone is waiting in the FIFO reservation queue
        Optional<Reservation> nextWaiting = reservationRepository.findFirstByBookIdAndStatusOrderByReservedAtAsc(
                book.getId(), ReservationStatus.WAITING
        );
        if (nextWaiting.isPresent()) {
            Reservation promoted = nextWaiting.get();
            promoted.setStatus(ReservationStatus.READY);
            promoted.setReadyUntil(LocalDate.now().plusDays(policy.getReservationHoldDays()));
            reservationRepository.save(promoted);
            return "Returned \"" + book.getTitle() + "\". Copy is now held for reservation holder "
                    + promoted.getMember().getFullName() + " until " + promoted.getReadyUntil() + ".";
        }

        return "Returned \"" + book.getTitle() + "\" successfully. Inventory updated.";
    }

    @Transactional
    public Loan renewLoan(Long loanId, Long actorId, boolean isLibrarian) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new LibraryBusinessException("Loan record not found."));

        if (!isLibrarian && !loan.getMember().getId().equals(actorId)) {
            throw new LibraryBusinessException("You can only renew your own borrowed books.");
        }
        if (loan.getStatus() != LoanStatus.ACTIVE) {
            throw new LibraryBusinessException("Only active loans can be renewed.");
        }
        if (loan.isOverdue()) {
            throw new LibraryBusinessException("Overdue loans cannot be self-renewed. Please return the item to the desk.");
        }
        if (loan.getRenewalsCount() >= policy.getMaxRenewals()) {
            throw new LibraryBusinessException("Maximum renewal limit (" + policy.getMaxRenewals() + ") has been reached.");
        }
        long waitingCount = reservationRepository.countByBookIdAndStatusIn(
                loan.getBook().getId(), List.of(ReservationStatus.WAITING, ReservationStatus.READY)
        );
        if (waitingCount > 0) {
            throw new LibraryBusinessException("This book has an active reservation queue and cannot be renewed.");
        }

        loan.setDueDate(loan.getDueDate().plusDays(policy.getRenewalDays()));
        loan.setRenewalsCount(loan.getRenewalsCount() + 1);
        return loanRepository.save(loan);
    }
}
