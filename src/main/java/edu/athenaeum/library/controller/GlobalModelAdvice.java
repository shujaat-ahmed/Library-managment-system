package edu.athenaeum.library.controller;

import edu.athenaeum.library.model.Member;
import edu.athenaeum.library.repository.MemberRepository;
import edu.athenaeum.library.security.LibraryUserPrincipal;
import edu.athenaeum.library.service.LoanService;
import edu.athenaeum.library.service.ReservationService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.math.BigDecimal;

@ControllerAdvice
public class GlobalModelAdvice {

    private final LoanService loanService;
    private final ReservationService reservationService;
    private final MemberRepository memberRepository;

    public GlobalModelAdvice(LoanService loanService,
                             ReservationService reservationService,
                             MemberRepository memberRepository) {
        this.loanService = loanService;
        this.reservationService = reservationService;
        this.memberRepository = memberRepository;
    }

    @ModelAttribute("currentUser")
    public LibraryUserPrincipal currentUser(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof LibraryUserPrincipal principal) {
            return principal;
        }
        return null;
    }

    @ModelAttribute("currentUserInitials")
    public String currentUserInitials(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof LibraryUserPrincipal principal) {
            return memberRepository.findById(principal.getId())
                    .map(Member::getInitials)
                    .orElse("AU");
        }
        return "AU";
    }

    @ModelAttribute("navOverdueCount")
    public long navOverdueCount(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return 0;
        }
        return loanService.countOverdueLoans();
    }

    @ModelAttribute("navReservationCount")
    public long navReservationCount(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return 0;
        }
        return reservationService.countActiveReservations();
    }

    @ModelAttribute("dailyLateFee")
    public BigDecimal dailyLateFee() {
        return loanService.getDailyLateFee();
    }
}
