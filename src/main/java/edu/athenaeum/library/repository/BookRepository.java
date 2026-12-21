package edu.athenaeum.library.repository;

import edu.athenaeum.library.model.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {

    Optional<Book> findByIsbnIgnoreCase(String isbn);

    boolean existsByIsbnIgnoreCase(String isbn);

    boolean existsByIsbnIgnoreCaseAndIdNot(String isbn, Long id);

    @Query("SELECT DISTINCT b.category FROM Book b ORDER BY b.category ASC")
    List<String> findAllCategories();

    @Query("SELECT COALESCE(SUM(b.totalCopies), 0) FROM Book b")
    long sumTotalCopies();

    @Query("SELECT COALESCE(SUM(b.availableCopies), 0) FROM Book b")
    long sumAvailableCopies();

    @Query("SELECT b.category, COUNT(b), COALESCE(SUM(b.totalCopies), 0), COALESCE(SUM(b.availableCopies), 0) " +
           "FROM Book b GROUP BY b.category ORDER BY COUNT(b) DESC, b.category ASC")
    List<Object[]> findCategoryStats();

    @Query("SELECT b FROM Book b WHERE " +
           "(:query IS NULL OR LOWER(b.title) LIKE LOWER(CONCAT('%', :query, '%')) " +
           " OR LOWER(b.author) LIKE LOWER(CONCAT('%', :query, '%')) " +
           " OR LOWER(b.isbn) LIKE LOWER(CONCAT('%', :query, '%'))) " +
           "AND (:category IS NULL OR b.category = :category) " +
           "AND (:availability IS NULL " +
           "     OR (:availability = 'available' AND b.availableCopies > 0) " +
           "     OR (:availability = 'unavailable' AND b.availableCopies = 0))")
    List<Book> searchBooks(@Param("query") String query,
                           @Param("category") String category,
                           @Param("availability") String availability);
}
