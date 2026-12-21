package edu.athenaeum.library.controller;

import edu.athenaeum.library.exception.LibraryBusinessException;
import edu.athenaeum.library.model.Loan;
import edu.athenaeum.library.model.Reservation;
import edu.athenaeum.library.security.LibraryUserPrincipal;
import edu.athenaeum.library.service.ReservationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping("/reservations")
    public String listReservations(@RequestParam(value = "filter", required = false, defaultValue = "active") String filter,
                                   Model model) {
        String cleanFilter = filter.toLowerCase();
        model.addAttribute("activeNav", "reservations");
        model.addAttribute("reservations", reservationService.getReservationsByFilter(cleanFilter));
        model.addAttribute("selectedFilter", cleanFilter);
        model.addAttribute("activeCount", reservationService.countActiveReservations());
        model.addAttribute("readyCount", reservationService.countReadyReservations());
        return "reservations/list";
    }

    @PostMapping("/books/{id}/reserve")
    public String reserveBook(@PathVariable Long id,
                              @AuthenticationPrincipal LibraryUserPrincipal principal,
                              RedirectAttributes redirectAttributes) {
        try {
            Reservation reservation = reservationService.placeReservation(id, principal.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Reservation placed for \"" + reservation.getBook().getTitle()
                    + "\". You will be notified when a copy becomes available.");
        } catch (LibraryBusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/books/" + id;
    }

    @PostMapping("/reservations/{id}/cancel")
    public String cancelReservation(@PathVariable Long id,
                                    @RequestParam(value = "redirectTo", required = false, defaultValue = "/my-library") String redirectTo,
                                    @AuthenticationPrincipal LibraryUserPrincipal principal,
                                    RedirectAttributes redirectAttributes) {
        try {
            String message = reservationService.cancelReservation(id, principal.getId(), principal.isLibrarian());
            redirectAttributes.addFlashAttribute("successMessage", message);
        } catch (LibraryBusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:" + sanitizeRedirect(redirectTo);
    }

    @PostMapping("/reservations/{id}/fulfill")
    public String fulfillReservation(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Loan loan = reservationService.fulfillReservation(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Reservation fulfilled! \"" + loan.getBook().getTitle() + "\" issued to "
                    + loan.getMember().getFullName() + " (due " + loan.getDueDate() + ").");
        } catch (LibraryBusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/reservations";
    }

    private String sanitizeRedirect(String path) {
        if (path == null || !path.startsWith("/") || path.startsWith("//")) {
            return "/my-library";
        }
        return path;
    }
}
