package edu.athenaeum.library;

import edu.athenaeum.library.model.Book;
import edu.athenaeum.library.model.Loan;
import edu.athenaeum.library.model.LoanStatus;
import edu.athenaeum.library.model.Reservation;
import edu.athenaeum.library.model.ReservationStatus;
import edu.athenaeum.library.repository.BookRepository;
import edu.athenaeum.library.repository.LoanRepository;
import edu.athenaeum.library.repository.MemberRepository;
import edu.athenaeum.library.repository.ReservationRepository;
import edu.athenaeum.library.service.LoanService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:testlibrary;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class LibraryManagementApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private LoanRepository loanRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private LoanService loanService;

    @Test
    void loginPageLoadsSuccessfully() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("CYPERS KNOWLEDGE HUB")));
    }

    @Test
    void unauthenticatedDashboardRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithUserDetails("librarian@cypersknowledgehub.org")
    void librarianCanRenderEveryPageWithoutErrors() throws Exception {
        Long bookId = bookRepository.findAll().get(0).getId();
        Long memberId = memberRepository.findByEmailIgnoreCase("ayan.khan@cypersknowledgehub.org").orElseThrow().getId();

        mockMvc.perform(get("/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/books")).andExpect(status().isOk());
        mockMvc.perform(get("/books").param("view", "grid")).andExpect(status().isOk());
        mockMvc.perform(get("/books").param("q", "Algorithms").param("category", "Computer Science"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Introduction to Algorithms")));
        mockMvc.perform(get("/books/" + bookId)).andExpect(status().isOk());
        mockMvc.perform(get("/books/new")).andExpect(status().isOk());
        mockMvc.perform(get("/books/" + bookId + "/edit")).andExpect(status().isOk());
        mockMvc.perform(get("/members")).andExpect(status().isOk());
        mockMvc.perform(get("/members/" + memberId)).andExpect(status().isOk());
        mockMvc.perform(get("/members/new")).andExpect(status().isOk());
        mockMvc.perform(get("/members/" + memberId + "/edit")).andExpect(status().isOk());
        mockMvc.perform(get("/loans")).andExpect(status().isOk());
        mockMvc.perform(get("/loans").param("filter", "overdue")).andExpect(status().isOk());
        mockMvc.perform(get("/loans").param("filter", "returned")).andExpect(status().isOk());
        mockMvc.perform(get("/loans").param("filter", "all")).andExpect(status().isOk());
        mockMvc.perform(get("/loans/new")).andExpect(status().isOk());
        mockMvc.perform(get("/overdue")).andExpect(status().isOk());
        mockMvc.perform(get("/reservations")).andExpect(status().isOk());
        mockMvc.perform(get("/reservations").param("filter", "waiting")).andExpect(status().isOk());
        mockMvc.perform(get("/my-library")).andExpect(status().isOk());
    }

    @Test
    @WithUserDetails("ayan.khan@cypersknowledgehub.org")
    void memberCanAccessPortalAndDetailButNotAdminPages() throws Exception {
        Long bookId = bookRepository.findByIsbnIgnoreCase("978-1449373320").orElseThrow().getId();

        mockMvc.perform(get("/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/books")).andExpect(status().isOk());
        mockMvc.perform(get("/books/" + bookId)).andExpect(status().isOk());
        mockMvc.perform(get("/my-library")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Ayan Khan")));
        mockMvc.perform(get("/members")).andExpect(status().isForbidden());
        mockMvc.perform(get("/books/new")).andExpect(status().isForbidden());
        mockMvc.perform(get("/overdue")).andExpect(status().isForbidden());
    }

    @Test
    @Transactional
    void returningReservedBookPromotesNextWaitingReservation() {
        Book ddia = bookRepository.findByIsbnIgnoreCase("978-1449373320").orElseThrow();
        assertEquals(0, ddia.getAvailableCopies());

        Loan activeLoan = loanRepository.findByBookIdAndStatusOrderByDueDateAsc(ddia.getId(), LoanStatus.ACTIVE).get(0);
        Reservation firstWaiting = reservationRepository
                .findFirstByBookIdAndStatusOrderByReservedAtAsc(ddia.getId(), ReservationStatus.WAITING)
                .orElseThrow();

        String result = loanService.returnLoan(activeLoan.getId(), activeLoan.getMember().getId(), true);
        assertTrue(result.contains("held for reservation holder"));

        Reservation refreshedRes = reservationRepository.findById(firstWaiting.getId()).orElseThrow();
        assertEquals(ReservationStatus.READY, refreshedRes.getStatus());
        assertNotNull(refreshedRes.getReadyUntil());

        Book refreshedBook = bookRepository.findById(ddia.getId()).orElseThrow();
        assertEquals(1, refreshedBook.getAvailableCopies());
    }
}

