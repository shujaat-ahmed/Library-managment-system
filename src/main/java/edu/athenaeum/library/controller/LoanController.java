package edu.athenaeum.library.controller;

import edu.athenaeum.library.dto.LoanForm;
import edu.athenaeum.library.exception.LibraryBusinessException;
import edu.athenaeum.library.model.Loan;
import edu.athenaeum.library.security.LibraryUserPrincipal;
import edu.athenaeum.library.service.BookService;
import edu.athenaeum.library.service.LoanService;
import edu.athenaeum.library.service.MemberService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Controller
public class LoanController {

    private final LoanService loanService;
    private final BookService bookService;
    private final MemberService memberService;

    public LoanController(LoanService loanService,
                          BookService bookService,
                          MemberService memberService) {
        this.loanService = loanService;
        this.bookService = bookService;
        this.memberService = memberService;
    }

    @GetMapping("/loans")
    public String listLoans(@RequestParam(value = "filter", required = false, defaultValue = "active") String filter,
                            Model model) {
        String cleanFilter = filter.toLowerCase();
        List<Loan> loans = loanService.getLoansByFilter(cleanFilter);
        model.addAttribute("activeNav", "loans");
        model.addAttribute("loans", loans);
        model.addAttribute("selectedFilter", cleanFilter);
        model.addAttribute("activeCount", loanService.countActiveLoans());
        model.addAttribute("overdueCount", loanService.countOverdueLoans());
        model.addAttribute("dueSoonCount", loanService.countDueSoonLoans());
        return "loans/list";
    }

    @GetMapping("/overdue")
    public String overdueTracking(Model model) {
        List<Loan> overdueLoans = loanService.getOverdueLoans();
        long affectedBorrowers = overdueLoans.stream()
                .map(l -> l.getMember().getId())
                .distinct()
                .count();
        double avgDays = overdueLoans.stream()
                .mapToLong(Loan::getDaysOverdue)
                .average()
                .orElse(0.0);
        BigDecimal totalFees = loanService.getTotalAccruedOverdueFees(overdueLoans);

        model.addAttribute("activeNav", "overdue");
        model.addAttribute("overdueLoans", overdueLoans);
        model.addAttribute("affectedBorrowers", affectedBorrowers);
        model.addAttribute("averageDaysOverdue", BigDecimal.valueOf(avgDays).setScale(1, RoundingMode.HALF_UP));
        model.addAttribute("totalAccruedFees", totalFees);
        return "loans/overdue";
    }

    @GetMapping("/loans/new")
    public String newLoanForm(@RequestParam(value = "bookId", required = false) Long bookId,
                              @RequestParam(value = "memberId", required = false) Long memberId,
                              Model model) {
        LoanForm form = new LoanForm();
        form.setBookId(bookId);
        form.setMemberId(memberId);
        form.setDueDate(LocalDate.now().plusDays(loanService.getDefaultLoanDays()));

        populateLoanFormModel(model, form);
        return "loans/form";
    }

    @PostMapping("/loans/issue")
    public String issueLoan(@Valid @ModelAttribute("loanForm") LoanForm form,
                            BindingResult bindingResult,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            populateLoanFormModel(model, form);
            return "loans/form";
        }
        try {
            Loan loan = loanService.issueLoan(form.getBookId(), form.getMemberId(), form.getDueDate(), form.getNotes());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Checked out \"" + loan.getBook().getTitle() + "\" to " + loan.getMember().getFullName()
                    + " (due " + loan.getDueDate() + ").");
            return "redirect:/loans";
        } catch (LibraryBusinessException ex) {
            populateLoanFormModel(model, form);
            model.addAttribute("errorMessage", ex.getMessage());
            return "loans/form";
        }
    }

    @PostMapping("/books/{id}/borrow")
    public String borrowFromBookPage(@PathVariable Long id,
                                     @RequestParam(value = "memberId", required = false) Long requestedMemberId,
                                     @AuthenticationPrincipal LibraryUserPrincipal principal,
                                     RedirectAttributes redirectAttributes) {
        try {
            Long borrowerId = (principal.isLibrarian() && requestedMemberId != null)
                    ? requestedMemberId
                    : principal.getId();
            LocalDate dueDate = LocalDate.now().plusDays(loanService.getDefaultLoanDays());
            Loan loan = loanService.issueLoan(id, borrowerId, dueDate, null);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Borrowed \"" + loan.getBook().getTitle() + "\" successfully. Due date: " + loan.getDueDate() + ".");
            return principal.isLibrarian() && requestedMemberId != null
                    ? "redirect:/books/" + id
                    : "redirect:/my-library";
        } catch (LibraryBusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/books/" + id;
        }
    }

    @PostMapping("/loans/{id}/return")
    public String returnBook(@PathVariable Long id,
                             @RequestParam(value = "redirectTo", required = false, defaultValue = "/loans") String redirectTo,
                             @AuthenticationPrincipal LibraryUserPrincipal principal,
                             RedirectAttributes redirectAttributes) {
        try {
            String message = loanService.returnLoan(id, principal.getId(), principal.isLibrarian());
            redirectAttributes.addFlashAttribute("successMessage", message);
        } catch (LibraryBusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:" + sanitizeRedirect(redirectTo);
    }

    @PostMapping("/loans/{id}/renew")
    public String renewLoan(@PathVariable Long id,
                            @RequestParam(value = "redirectTo", required = false, defaultValue = "/my-library") String redirectTo,
                            @AuthenticationPrincipal LibraryUserPrincipal principal,
                            RedirectAttributes redirectAttributes) {
        try {
            Loan renewed = loanService.renewLoan(id, principal.getId(), principal.isLibrarian());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Renewed \"" + renewed.getBook().getTitle() + "\". New due date: " + renewed.getDueDate() + ".");
        } catch (LibraryBusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:" + sanitizeRedirect(redirectTo);
    }

    private void populateLoanFormModel(Model model, LoanForm form) {
        model.addAttribute("activeNav", "loans");
        model.addAttribute("loanForm", form);
        model.addAttribute("books", bookService.findAll());
        model.addAttribute("members", memberService.findActiveMembers());
        model.addAttribute("defaultLoanDays", loanService.getDefaultLoanDays());
    }

    private String sanitizeRedirect(String path) {
        if (path == null || !path.startsWith("/") || path.startsWith("//")) {
            return "/dashboard";
        }
        return path;
    }
}
