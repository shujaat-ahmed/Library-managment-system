package edu.athenaeum.library.repository;

import edu.athenaeum.library.model.Loan;
import edu.athenaeum.library.model.LoanStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    List<Loan> findByStatusOrderByDueDateAsc(LoanStatus status);

    List<Loan> findByStatusOrderByReturnDateDescIdDesc(LoanStatus status);

    List<Loan> findAllByOrderByStatusAscDueDateAscIdDesc();

    List<Loan> findByBookIdAndStatusOrderByDueDateAsc(Long bookId, LoanStatus status);

    List<Loan> findByBookId(Long bookId);

    List<Loan> findByMemberIdAndStatusOrderByDueDateAsc(Long memberId, LoanStatus status);

    List<Loan> findByMemberIdAndStatusOrderByReturnDateDescIdDesc(Long memberId, LoanStatus status);

    List<Loan> findByMemberId(Long memberId);

    boolean existsByBookIdAndStatus(Long bookId, LoanStatus status);

    boolean existsByMemberIdAndStatus(Long memberId, LoanStatus status);

    boolean existsByBookIdAndMemberIdAndStatus(Long bookId, Long memberId, LoanStatus status);

    long countByStatus(LoanStatus status);

    long countByBookIdAndStatus(Long bookId, LoanStatus status);

    long countByMemberIdAndStatus(Long memberId, LoanStatus status);

    @Query("SELECT COUNT(l) FROM Loan l WHERE l.status = :status AND l.dueDate < :today")
    long countOverdue(@Param("status") LoanStatus status, @Param("today") LocalDate today);

    @Query("SELECT l FROM Loan l WHERE l.status = :status AND l.dueDate < :today ORDER BY l.dueDate ASC")
    List<Loan> findOverdueLoans(@Param("status") LoanStatus status, @Param("today") LocalDate today);

    @Query("SELECT COUNT(l) FROM Loan l WHERE l.status = :status AND l.dueDate >= :today AND l.dueDate <= :soon")
    long countDueSoon(@Param("status") LoanStatus status,
                      @Param("today") LocalDate today,
                      @Param("soon") LocalDate soon);

    @Query("SELECT COUNT(l) FROM Loan l WHERE l.member.id = :memberId AND l.status = :status AND l.dueDate < :today")
    long countMemberOverdue(@Param("memberId") Long memberId,
                            @Param("status") LoanStatus status,
                            @Param("today") LocalDate today);

    List<Loan> findTop6ByOrderByLoanDateDescIdDesc();

    void deleteByBookId(Long bookId);

    void deleteByMemberId(Long memberId);
}
