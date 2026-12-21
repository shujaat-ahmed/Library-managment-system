package edu.athenaeum.library.controller;

import edu.athenaeum.library.dto.BookForm;
import edu.athenaeum.library.exception.LibraryBusinessException;
import edu.athenaeum.library.model.Book;
import edu.athenaeum.library.security.LibraryUserPrincipal;
import edu.athenaeum.library.service.BookService;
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

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/books")
public class BookController {

    private static final List<String> COVER_COLORS = List.of(
        "#0f2238", "#1c3554", "#214663", "#5c2c2c", "#6e4c1e", "#284b3e", "#2f4f4f", "#4a3228"
    );

    private final BookService bookService;
    private final LoanService loanService;
    private final MemberService memberService;
    private final ReservationService reservationService;

    public BookController(BookService bookService,
                          LoanService loanService,
                          MemberService memberService,
                          ReservationService reservationService) {
        this.bookService = bookService;
        this.loanService = loanService;
        this.memberService = memberService;
        this.reservationService = reservationService;
    }

    @GetMapping
    public String catalog(@RequestParam(value = "q", required = false) String query,
                          @RequestParam(value = "category", required = false, defaultValue = "all") String category,
                          @RequestParam(value = "availability", required = false, defaultValue = "all") String availability,
                          @RequestParam(value = "sort", required = false, defaultValue = "title") String sort,
                          @RequestParam(value = "view", required = false, defaultValue = "table") String view,
                          Model model) {
        List<Book> books = bookService.searchBooks(query, category, availability, sort);

        model.addAttribute("activeNav", "books");
        model.addAttribute("books", books);
        model.addAttribute("categories", bookService.getUsedCategories());
        model.addAttribute("query", query == null ? "" : query);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("selectedAvailability", availability);
        model.addAttribute("selectedSort", sort);
        model.addAttribute("selectedView", "grid".equalsIgnoreCase(view) ? "grid" : "table");
        model.addAttribute("totalTitles", bookService.countTotalTitles());
        return "books/catalog";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id,
                         @AuthenticationPrincipal LibraryUserPrincipal principal,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        try {
            Book book = bookService.getById(id);
            Long userId = principal != null ? principal.getId() : null;
            boolean isLibrarian = principal != null && principal.isLibrarian();

            model.addAttribute("activeNav", "books");
            model.addAttribute("book", book);
            model.addAttribute("waitingCount", reservationService.countWaitingForBook(id));
            model.addAttribute("hasActiveLoan", userId != null && loanService.hasActiveLoan(id, userId));
            model.addAttribute("myReservation", userId != null
                    ? reservationService.getActiveReservationForMemberAndBook(id, userId).orElse(null)
                    : null);
            model.addAttribute("isHeldForOther", reservationService.isBookHeldForOtherMember(
                    id, userId, book.getAvailableCopies()));
            model.addAttribute("defaultDueDate", LocalDate.now().plusDays(loanService.getDefaultLoanDays()));

            if (isLibrarian) {
                model.addAttribute("activeLoans", loanService.getActiveLoansForBook(id));
                model.addAttribute("reservationQueue", reservationService.getActiveReservationsForBook(id));
                model.addAttribute("borrowers", memberService.findActiveMembers());
            }
            return "books/detail";
        } catch (LibraryBusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/books";
        }
    }

    @GetMapping("/new")
    public String newBookForm(Model model) {
        BookForm form = new BookForm();
        form.setPublicationYear(LocalDate.now().getYear());
        form.setTotalCopies(1);
        form.setAccentColor("#0f2238");

        model.addAttribute("activeNav", "books");
        model.addAttribute("bookForm", form);
        model.addAttribute("isEdit", false);
        model.addAttribute("categories", bookService.getAllCategories());
        model.addAttribute("coverColors", COVER_COLORS);
        return "books/form";
    }

    @PostMapping("/new")
    public String createBook(@Valid @ModelAttribute("bookForm") BookForm form,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeNav", "books");
            model.addAttribute("isEdit", false);
            model.addAttribute("categories", bookService.getAllCategories());
            model.addAttribute("coverColors", COVER_COLORS);
            return "books/form";
        }
        try {
            Book created = bookService.createBook(form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "\"" + created.getTitle() + "\" has been added to the catalog.");
            return "redirect:/books/" + created.getId();
        } catch (LibraryBusinessException ex) {
            model.addAttribute("activeNav", "books");
            model.addAttribute("isEdit", false);
            model.addAttribute("categories", bookService.getAllCategories());
            model.addAttribute("coverColors", COVER_COLORS);
            model.addAttribute("errorMessage", ex.getMessage());
            return "books/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String editBookForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        try {
            Book book = bookService.getById(id);
            model.addAttribute("activeNav", "books");
            model.addAttribute("bookForm", bookService.toForm(book));
            model.addAttribute("isEdit", true);
            model.addAttribute("bookId", id);
            model.addAttribute("borrowedCopies", book.getBorrowedCopies());
            model.addAttribute("categories", bookService.getAllCategories());
            model.addAttribute("coverColors", COVER_COLORS);
            return "books/form";
        } catch (LibraryBusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/books";
        }
    }

    @PostMapping("/{id}/edit")
    public String updateBook(@PathVariable Long id,
                             @Valid @ModelAttribute("bookForm") BookForm form,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            Book existing = bookService.getById(id);
            model.addAttribute("activeNav", "books");
            model.addAttribute("isEdit", true);
            model.addAttribute("bookId", id);
            model.addAttribute("borrowedCopies", existing.getBorrowedCopies());
            model.addAttribute("categories", bookService.getAllCategories());
            model.addAttribute("coverColors", COVER_COLORS);
            return "books/form";
        }
        try {
            Book updated = bookService.updateBook(id, form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Changes to \"" + updated.getTitle() + "\" have been saved.");
            return "redirect:/books/" + updated.getId();
        } catch (LibraryBusinessException ex) {
            Book existing = bookService.getById(id);
            model.addAttribute("activeNav", "books");
            model.addAttribute("isEdit", true);
            model.addAttribute("bookId", id);
            model.addAttribute("borrowedCopies", existing.getBorrowedCopies());
            model.addAttribute("categories", bookService.getAllCategories());
            model.addAttribute("coverColors", COVER_COLORS);
            model.addAttribute("errorMessage", ex.getMessage());
            return "books/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String deleteBook(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Book book = bookService.getById(id);
            String title = book.getTitle();
            bookService.deleteBook(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "\"" + title + "\" has been permanently removed from the catalog.");
            return "redirect:/books";
        } catch (LibraryBusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/books/" + id;
        }
    }
}
