package edu.athenaeum.library.controller;

import edu.athenaeum.library.dto.MemberForm;
import edu.athenaeum.library.exception.LibraryBusinessException;
import edu.athenaeum.library.model.Member;
import edu.athenaeum.library.model.Role;
import edu.athenaeum.library.security.LibraryUserPrincipal;
import edu.athenaeum.library.service.LoanService;
import edu.athenaeum.library.service.MemberService;
import edu.athenaeum.library.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class MemberController {

    private final MemberService memberService;
    private final LoanService loanService;
    private final ReservationService reservationService;

    public MemberController(MemberService memberService,
                            LoanService loanService,
                            ReservationService reservationService) {
        this.memberService = memberService;
        this.loanService = loanService;
        this.reservationService = reservationService;
    }

    @GetMapping("/my-library")
    public String myLibrary(@AuthenticationPrincipal LibraryUserPrincipal principal, Model model) {
        Member member = memberService.getById(principal.getId());
        var activeLoans = loanService.getActiveLoansForMember(member.getId());
        var returnedLoans = loanService.getReturnedLoansForMember(member.getId());
        var activeReservations = reservationService.getActiveReservationsForMember(member.getId());
        var allReservations = reservationService.getAllReservationsForMember(member.getId());
        long overdueCount = loanService.countOverdueForMember(member.getId());

        model.addAttribute("activeNav", "my-library");
        model.addAttribute("member", member);
        model.addAttribute("activeLoans", activeLoans);
        model.addAttribute("returnedLoans", returnedLoans);
        model.addAttribute("activeReservations", activeReservations);
        model.addAttribute("allReservations", allReservations);
        model.addAttribute("overdueCount", overdueCount);
        model.addAttribute("maxRenewals", loanService.getMaxRenewals());
        return "members/my-library";
    }

    @GetMapping("/members")
    public String listMembers(@RequestParam(value = "q", required = false) String query,
                              @RequestParam(value = "status", required = false, defaultValue = "all") String status,
                              Model model) {
        List<Member> members = memberService.searchMembers(query, status);
        Map<Long, Long> activeLoanCounts = new HashMap<>();
        Map<Long, Long> overdueLoanCounts = new HashMap<>();
        for (Member m : members) {
            activeLoanCounts.put(m.getId(), loanService.countActiveForMember(m.getId()));
            overdueLoanCounts.put(m.getId(), loanService.countOverdueForMember(m.getId()));
        }

        model.addAttribute("activeNav", "members");
        model.addAttribute("members", members);
        model.addAttribute("activeLoanCounts", activeLoanCounts);
        model.addAttribute("overdueLoanCounts", overdueLoanCounts);
        model.addAttribute("query", query == null ? "" : query);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("totalMembers", memberService.countMembersByRole(Role.MEMBER));
        model.addAttribute("totalLibrarians", memberService.countMembersByRole(Role.LIBRARIAN));
        return "members/list";
    }

    @GetMapping("/members/{id}")
    public String memberDetail(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        try {
            Member member = memberService.getById(id);
            model.addAttribute("activeNav", "members");
            model.addAttribute("member", member);
            model.addAttribute("activeLoans", loanService.getActiveLoansForMember(id));
            model.addAttribute("returnedLoans", loanService.getReturnedLoansForMember(id));
            model.addAttribute("activeReservations", reservationService.getActiveReservationsForMember(id));
            model.addAttribute("overdueCount", loanService.countOverdueForMember(id));
            return "members/detail";
        } catch (LibraryBusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/members";
        }
    }

    @GetMapping("/members/new")
    public String newMemberForm(Model model) {
        MemberForm form = new MemberForm();
        form.setMemberCode(memberService.suggestNextMemberCode());
        form.setRole(Role.MEMBER);
        form.setActive(true);

        model.addAttribute("activeNav", "members");
        model.addAttribute("memberForm", form);
        model.addAttribute("isEdit", false);
        model.addAttribute("roles", Role.values());
        return "members/form";
    }

    @PostMapping("/members/new")
    public String createMember(@Valid @ModelAttribute("memberForm") MemberForm form,
                               BindingResult bindingResult,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        if (form.getPassword() == null || form.getPassword().trim().length() < 6) {
            bindingResult.rejectValue("password", "password.length",
                    "Please enter an initial password of at least 6 characters.");
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeNav", "members");
            model.addAttribute("isEdit", false);
            model.addAttribute("roles", Role.values());
            return "members/form";
        }
        try {
            Member created = memberService.createMember(form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Account for " + created.getFullName() + " (" + created.getMemberCode() + ") created successfully.");
            return "redirect:/members/" + created.getId();
        } catch (LibraryBusinessException ex) {
            model.addAttribute("activeNav", "members");
            model.addAttribute("isEdit", false);
            model.addAttribute("roles", Role.values());
            model.addAttribute("errorMessage", ex.getMessage());
            return "members/form";
        }
    }

    @GetMapping("/members/{id}/edit")
    public String editMemberForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        try {
            Member member = memberService.getById(id);
            model.addAttribute("activeNav", "members");
            model.addAttribute("memberForm", memberService.toForm(member));
            model.addAttribute("isEdit", true);
            model.addAttribute("memberId", id);
            model.addAttribute("roles", Role.values());
            return "members/form";
        } catch (LibraryBusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/members";
        }
    }

    @PostMapping("/members/{id}/edit")
    public String updateMember(@PathVariable Long id,
                               @Valid @ModelAttribute("memberForm") MemberForm form,
                               BindingResult bindingResult,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeNav", "members");
            model.addAttribute("isEdit", true);
            model.addAttribute("memberId", id);
            model.addAttribute("roles", Role.values());
            return "members/form";
        }
        try {
            Member updated = memberService.updateMember(id, form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Profile for " + updated.getFullName() + " has been updated.");
            return "redirect:/members/" + updated.getId();
        } catch (LibraryBusinessException ex) {
            model.addAttribute("activeNav", "members");
            model.addAttribute("isEdit", true);
            model.addAttribute("memberId", id);
            model.addAttribute("roles", Role.values());
            model.addAttribute("errorMessage", ex.getMessage());
            return "members/form";
        }
    }

    @PostMapping("/members/{id}/delete")
    public String deleteMember(@PathVariable Long id,
                               @AuthenticationPrincipal LibraryUserPrincipal principal,
                               RedirectAttributes redirectAttributes) {
        try {
            Member member = memberService.getById(id);
            String name = member.getFullName();
            memberService.deleteMember(id, principal.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Member account for " + name + " has been removed.");
            return "redirect:/members";
        } catch (LibraryBusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/members/" + id;
        }
    }
}
