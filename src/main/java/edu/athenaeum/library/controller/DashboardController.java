package edu.athenaeum.library.controller;

import edu.athenaeum.library.model.Loan;
import edu.athenaeum.library.model.Role;
import edu.athenaeum.library.security.LibraryUserPrincipal;
import edu.athenaeum.library.service.BookService;
import edu.athenaeum.library.service.LoanService;
import edu.athenaeum.library.service.MemberService;
import edu.athenaeum.library.service.ReservationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class DashboardController {

    private final BookService bookService;
    private final LoanService loanService;
    private final MemberService memberService;
    private final ReservationService reservationService;

    public DashboardController(BookService bookService,
                               LoanService loanService,
                               MemberService memberService,
                               ReservationService reservationService) {
        this.bookService = bookService;
        this.loanService = loanService;
        this.memberService = memberService;
        this.reservationService = reservationService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal LibraryUserPrincipal principal, Model model) {
        long totalTitles = bookService.countTotalTitles();
        long totalCopies = bookService.countTotalCopies();
        long availableCopies = bookService.countAvailableCopies();
        long activeLoans = loanService.countActiveLoans();
        long overdueLoansCount = loanService.countOverdueLoans();
        long dueSoonCount = loanService.countDueSoonLoans();
        long activeMembers = memberService.countMembersByRole(Role.MEMBER);
        long activeReservations = reservationService.countActiveReservations();
        long readyReservations = reservationService.countReadyReservations();

        int availabilityPct = totalCopies > 0 ? (int) Math.round((availableCopies * 100.0) / totalCopies) : 0;

        List<Loan> overdueList = loanService.getOverdueLoans();

        model.addAttribute("activeNav", "dashboard");
        model.addAttribute("totalTitles", totalTitles);
        model.addAttribute("totalCopies", totalCopies);
        model.addAttribute("availableCopies", availableCopies);
        model.addAttribute("availabilityPct", availabilityPct);
        model.addAttribute("activeLoans", activeLoans);
        model.addAttribute("overdueCount", overdueLoansCount);
        model.addAttribute("dueSoonCount", dueSoonCount);
        model.addAttribute("activeMembers", activeMembers);
        model.addAttribute("activeReservations", activeReservations);
        model.addAttribute("readyReservations", readyReservations);

        model.addAttribute("categoryStats", bookService.getCategoryStats());
        model.addAttribute("overdueLoans", overdueList);
        model.addAttribute("recentLoans", loanService.getRecentLoans());
        model.addAttribute("activeReservationsList", reservationService.getReservationsByFilter("active"));

        if (principal != null && !principal.isLibrarian()) {
            model.addAttribute("myActiveLoans", loanService.getActiveLoansForMember(principal.getId()));
            model.addAttribute("myActiveReservations", reservationService.getActiveReservationsForMember(principal.getId()));
            model.addAttribute("myOverdueCount", loanService.countOverdueForMember(principal.getId()));
        }

        return "dashboard/index";
    }
}
