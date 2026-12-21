package edu.athenaeum.library.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "loans")
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(nullable = false)
    private LocalDate loanDate;

    @Column(nullable = false)
    private LocalDate dueDate;

    private LocalDate returnDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoanStatus status = LoanStatus.ACTIVE;

    @Column(nullable = false)
    private int renewalsCount = 0;

    @Column(length = 300)
    private String notes;

    public Loan() {
    }

    public Loan(Book book, Member member, LocalDate loanDate, LocalDate dueDate,
                LocalDate returnDate, LoanStatus status, int renewalsCount, String notes) {
        this.book = book;
        this.member = member;
        this.loanDate = loanDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
        this.status = status;
        this.renewalsCount = renewalsCount;
        this.notes = notes;
    }

    public boolean isOverdue() {
        return status == LoanStatus.ACTIVE && dueDate != null && dueDate.isBefore(LocalDate.now());
    }

    public boolean isDueSoon() {
        if (status != LoanStatus.ACTIVE || dueDate == null || isOverdue()) {
            return false;
        }
        long days = ChronoUnit.DAYS.between(LocalDate.now(), dueDate);
        return days >= 0 && days <= 3;
    }

    public boolean isReturnedLate() {
        return status == LoanStatus.RETURNED && returnDate != null && dueDate != null && returnDate.isAfter(dueDate);
    }

    public long getDaysOverdue() {
        if (isOverdue()) {
            return ChronoUnit.DAYS.between(dueDate, LocalDate.now());
        }
        if (isReturnedLate()) {
            return ChronoUnit.DAYS.between(dueDate, returnDate);
        }
        return 0;
    }

    public long getDaysRemaining() {
        if (status != LoanStatus.ACTIVE || dueDate == null) {
            return 0;
        }
        return ChronoUnit.DAYS.between(LocalDate.now(), dueDate);
    }

    public BigDecimal calculateLateFee(BigDecimal dailyRate) {
        long days = getDaysOverdue();
        if (days <= 0 || dailyRate == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return dailyRate.multiply(BigDecimal.valueOf(days)).setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Book getBook() {
        return book;
    }

    public void setBook(Book book) {
        this.book = book;
    }

    public Member getMember() {
        return member;
    }

    public void setMember(Member member) {
        this.member = member;
    }

    public LocalDate getLoanDate() {
        return loanDate;
    }

    public void setLoanDate(LocalDate loanDate) {
        this.loanDate = loanDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public void setReturnDate(LocalDate returnDate) {
        this.returnDate = returnDate;
    }

    public LoanStatus getStatus() {
        return status;
    }

    public void setStatus(LoanStatus status) {
        this.status = status;
    }

    public int getRenewalsCount() {
        return renewalsCount;
    }

    public void setRenewalsCount(int renewalsCount) {
        this.renewalsCount = renewalsCount;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
