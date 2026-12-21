package edu.athenaeum.library.service;

import edu.athenaeum.library.dto.BookForm;
import edu.athenaeum.library.dto.CategoryStat;
import edu.athenaeum.library.exception.LibraryBusinessException;
import edu.athenaeum.library.model.Book;
import edu.athenaeum.library.model.LoanStatus;
import edu.athenaeum.library.repository.BookRepository;
import edu.athenaeum.library.repository.LoanRepository;
import edu.athenaeum.library.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class BookService {

    public static final List<String> DEFAULT_CATEGORIES = List.of(
        "Art & Architecture",
        "Computer Science",
        "Economics",
        "History",
        "Literature",
        "Mathematics",
        "Philosophy",
        "Sciences"
    );

    private final BookRepository bookRepository;
    private final LoanRepository loanRepository;
    private final ReservationRepository reservationRepository;

    public BookService(BookRepository bookRepository,
                       LoanRepository loanRepository,
                       ReservationRepository reservationRepository) {
        this.bookRepository = bookRepository;
        this.loanRepository = loanRepository;
        this.reservationRepository = reservationRepository;
    }

    public List<Book> searchBooks(String query, String category, String availability, String sort) {
        String cleanQuery = (query == null || query.isBlank()) ? null : query.trim();
        String cleanCategory = (category == null || category.isBlank() || "all".equalsIgnoreCase(category)) ? null : category.trim();
        String cleanAvailability = (availability == null || availability.isBlank() || "all".equalsIgnoreCase(availability)) ? null : availability.trim().toLowerCase();

        List<Book> books = bookRepository.searchBooks(cleanQuery, cleanCategory, cleanAvailability);

        String sortKey = sort == null ? "title" : sort.toLowerCase();
        Comparator<Book> comparator = switch (sortKey) {
            case "author" -> Comparator.comparing(Book::getAuthor, String.CASE_INSENSITIVE_ORDER);
            case "newest" -> Comparator.comparing(Book::getPublicationYear, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER);
            case "available" -> Comparator.comparingInt(Book::getAvailableCopies).reversed()
                    .thenComparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER);
            default -> Comparator.comparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER);
        };
        books.sort(comparator);
        return books;
    }

    public List<Book> findAll() {
        return bookRepository.findAll().stream()
                .sorted(Comparator.comparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public Book getById(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new LibraryBusinessException("Book record not found."));
    }

    public List<String> getAllCategories() {
        List<String> existing = bookRepository.findAllCategories();
        List<String> merged = new ArrayList<>(DEFAULT_CATEGORIES);
        for (String cat : existing) {
            if (!merged.contains(cat)) {
                merged.add(cat);
            }
        }
        merged.sort(String.CASE_INSENSITIVE_ORDER);
        return merged;
    }

    public List<String> getUsedCategories() {
        return bookRepository.findAllCategories();
    }

    public long countTotalTitles() {
        return bookRepository.count();
    }

    public long countTotalCopies() {
        return bookRepository.sumTotalCopies();
    }

    public long countAvailableCopies() {
        return bookRepository.sumAvailableCopies();
    }

    public List<CategoryStat> getCategoryStats() {
        List<Object[]> rows = bookRepository.findCategoryStats();
        long maxCopies = 1;
        for (Object[] row : rows) {
            long copies = ((Number) row[2]).longValue();
            if (copies > maxCopies) {
                maxCopies = copies;
            }
        }
        List<CategoryStat> stats = new ArrayList<>();
        for (Object[] row : rows) {
            String category = (String) row[0];
            long titles = ((Number) row[1]).longValue();
            long total = ((Number) row[2]).longValue();
            long available = ((Number) row[3]).longValue();
            int pct = (int) Math.round((total * 100.0) / maxCopies);
            stats.add(new CategoryStat(category, titles, total, available, Math.max(pct, 8)));
        }
        return stats;
    }

    @Transactional
    public Book createBook(BookForm form) {
        String normalizedIsbn = form.getIsbn().trim();
        if (bookRepository.existsByIsbnIgnoreCase(normalizedIsbn)) {
            throw new LibraryBusinessException("A book with ISBN \"" + normalizedIsbn + "\" already exists in the catalog.");
        }

        Book book = new Book();
        applyForm(book, form);
        book.setIsbn(normalizedIsbn);
        book.setTotalCopies(form.getTotalCopies());
        book.setAvailableCopies(form.getTotalCopies());
        return bookRepository.save(book);
    }

    @Transactional
    public Book updateBook(Long id, BookForm form) {
        Book book = getById(id);
        String normalizedIsbn = form.getIsbn().trim();
        if (bookRepository.existsByIsbnIgnoreCaseAndIdNot(normalizedIsbn, id)) {
            throw new LibraryBusinessException("Another book already uses ISBN \"" + normalizedIsbn + "\".");
        }

        long activeLoanCount = loanRepository.countByBookIdAndStatus(id, LoanStatus.ACTIVE);
        if (form.getTotalCopies() < activeLoanCount) {
            throw new LibraryBusinessException(
                "Total copies cannot be less than the " + activeLoanCount + " copy/copies currently loaned out."
            );
        }

        applyForm(book, form);
        book.setIsbn(normalizedIsbn);
        book.setTotalCopies(form.getTotalCopies());
        book.setAvailableCopies((int) (form.getTotalCopies() - activeLoanCount));
        return bookRepository.save(book);
    }

    @Transactional
    public void deleteBook(Long id) {
        Book book = getById(id);
        if (loanRepository.existsByBookIdAndStatus(id, LoanStatus.ACTIVE)) {
            throw new LibraryBusinessException(
                "Cannot remove \"" + book.getTitle() + "\" while copies are currently borrowed. Return all active loans first."
            );
        }
        reservationRepository.deleteByBookId(id);
        loanRepository.deleteByBookId(id);
        bookRepository.delete(book);
    }

    public BookForm toForm(Book book) {
        BookForm form = new BookForm();
        form.setId(book.getId());
        form.setIsbn(book.getIsbn());
        form.setTitle(book.getTitle());
        form.setAuthor(book.getAuthor());
        form.setCategory(book.getCategory());
        form.setPublisher(book.getPublisher());
        form.setPublicationYear(book.getPublicationYear());
        form.setShelfLocation(book.getShelfLocation());
        form.setPages(book.getPages());
        form.setEdition(book.getEdition());
        form.setDescription(book.getDescription());
        form.setTotalCopies(book.getTotalCopies());
        form.setAccentColor(book.getAccentColor());
        return form;
    }

    private void applyForm(Book book, BookForm form) {
        book.setTitle(form.getTitle().trim());
        book.setAuthor(form.getAuthor().trim());
        book.setCategory(form.getCategory().trim());
        book.setPublisher(trimOrNull(form.getPublisher()));
        book.setPublicationYear(form.getPublicationYear());
        book.setShelfLocation(form.getShelfLocation().trim().toUpperCase());
        book.setPages(form.getPages());
        book.setEdition(trimOrNull(form.getEdition()));
        book.setDescription(trimOrNull(form.getDescription()));
        String color = trimOrNull(form.getAccentColor());
        book.setAccentColor(color != null ? color : "#0f2238");
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
