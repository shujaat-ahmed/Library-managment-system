package edu.athenaeum.library.repository;

import edu.athenaeum.library.model.Reservation;
import edu.athenaeum.library.model.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    List<Reservation> findByBookIdAndStatusInOrderByReservedAtAsc(Long bookId, Collection<ReservationStatus> statuses);

    List<Reservation> findByBookIdAndStatusOrderByReservedAtAsc(Long bookId, ReservationStatus status);

    Optional<Reservation> findFirstByBookIdAndStatusOrderByReservedAtAsc(Long bookId, ReservationStatus status);

    Optional<Reservation> findFirstByBookIdAndMemberIdAndStatusIn(Long bookId, Long memberId, Collection<ReservationStatus> statuses);

    List<Reservation> findByMemberIdAndStatusInOrderByReservedAtAsc(Long memberId, Collection<ReservationStatus> statuses);

    List<Reservation> findByMemberIdOrderByReservedAtDesc(Long memberId);

    List<Reservation> findByStatusInOrderByReservedAtAsc(Collection<ReservationStatus> statuses);

    List<Reservation> findAllByOrderByStatusAscReservedAtAsc();

    long countByStatus(ReservationStatus status);

    long countByStatusIn(Collection<ReservationStatus> statuses);

    long countByBookIdAndStatusIn(Long bookId, Collection<ReservationStatus> statuses);

    @Query("SELECT COUNT(r) FROM Reservation r WHERE r.book.id = :bookId AND r.status IN :statuses AND r.reservedAt <= :reservedAt")
    long findQueuePosition(@Param("bookId") Long bookId,
                           @Param("statuses") Collection<ReservationStatus> statuses,
                           @Param("reservedAt") java.time.LocalDateTime reservedAt);

    boolean existsByBookIdAndMemberIdAndStatusIn(Long bookId, Long memberId, Collection<ReservationStatus> statuses);

    void deleteByBookId(Long bookId);

    void deleteByMemberId(Long memberId);
}
