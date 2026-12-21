package edu.athenaeum.library.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "books")
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String isbn;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 160)
    private String author;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(length = 120)
    private String publisher;

    private Integer publicationYear;

    @Column(length = 40)
    private String shelfLocation;

    private Integer pages;

    @Column(length = 40)
    private String edition;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private int totalCopies = 1;

    @Column(nullable = false)
    private int availableCopies = 1;

    @Column(length = 16)
    private String accentColor = "#0f2238";

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Book() {
    }

    public Book(String isbn, String title, String author, String category, String publisher,
                Integer publicationYear, String shelfLocation, Integer pages, String edition,
                String description, int totalCopies, int availableCopies, String accentColor) {
        this.isbn = isbn;
        this.title = title;
        this.author = author;
        this.category = category;
        this.publisher = publisher;
        this.publicationYear = publicationYear;
        this.shelfLocation = shelfLocation;
        this.pages = pages;
        this.edition = edition;
        this.description = description;
        this.totalCopies = totalCopies;
        this.availableCopies = availableCopies;
        this.accentColor = accentColor;
        this.createdAt = LocalDateTime.now();
    }

    public boolean isAvailable() {
        return availableCopies > 0;
    }

    public boolean isLowStock() {
        return availableCopies == 1 && totalCopies > 1;
    }

    public int getBorrowedCopies() {
        return Math.max(0, totalCopies - availableCopies);
    }

    public String getAvailabilityLabel() {
        if (availableCopies <= 0) {
            return "Checked Out";
        }
        if (isLowStock()) {
            return "Low Stock";
        }
        return "Available";
    }

    public String getMonogram() {
        if (title == null || title.isBlank()) {
            return "B";
        }
        String cleaned = title.replaceAll("^(The|A|An)\\s+", "").trim();
        String[] words = cleaned.split("\\s+");
        if (words.length == 1) {
            return words[0].substring(0, Math.min(2, words[0].length())).toUpperCase();
        }
        return (words[0].substring(0, 1) + words[1].substring(0, 1)).toUpperCase();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public Integer getPublicationYear() {
        return publicationYear;
    }

    public void setPublicationYear(Integer publicationYear) {
        this.publicationYear = publicationYear;
    }

    public String getShelfLocation() {
        return shelfLocation;
    }

    public void setShelfLocation(String shelfLocation) {
        this.shelfLocation = shelfLocation;
    }

    public Integer getPages() {
        return pages;
    }

    public void setPages(Integer pages) {
        this.pages = pages;
    }

    public String getEdition() {
        return edition;
    }

    public void setEdition(String edition) {
        this.edition = edition;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getTotalCopies() {
        return totalCopies;
    }

    public void setTotalCopies(int totalCopies) {
        this.totalCopies = totalCopies;
    }

    public int getAvailableCopies() {
        return availableCopies;
    }

    public void setAvailableCopies(int availableCopies) {
        this.availableCopies = availableCopies;
    }

    public String getAccentColor() {
        return accentColor;
    }

    public void setAccentColor(String accentColor) {
        this.accentColor = accentColor;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
