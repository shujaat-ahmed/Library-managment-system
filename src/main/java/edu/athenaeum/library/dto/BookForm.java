package edu.athenaeum.library.dto;

import jakarta.validation.constraints.*;

public class BookForm {

    private Long id;

    @NotBlank(message = "ISBN is required.")
    @Size(min = 10, max = 32, message = "ISBN must be between 10 and 32 characters.")
    @Pattern(regexp = "^[0-9Xx\\-\\s]+$", message = "ISBN may only contain digits, hyphens, spaces, or X.")
    private String isbn;

    @NotBlank(message = "Book title is required.")
    @Size(max = 200, message = "Title must not exceed 200 characters.")
    private String title;

    @NotBlank(message = "Author name is required.")
    @Size(max = 160, message = "Author name must not exceed 160 characters.")
    private String author;

    @NotBlank(message = "Please select or enter a category.")
    @Size(max = 80, message = "Category must not exceed 80 characters.")
    private String category;

    @Size(max = 120, message = "Publisher must not exceed 120 characters.")
    private String publisher;

    @NotNull(message = "Publication year is required.")
    @Min(value = 1450, message = "Publication year must be 1450 or later.")
    @Max(value = 2030, message = "Publication year cannot be in the distant future.")
    private Integer publicationYear;

    @NotBlank(message = "Shelf location is required (e.g., CS-204-A).")
    @Size(max = 40, message = "Shelf location must not exceed 40 characters.")
    private String shelfLocation;

    @Min(value = 1, message = "Page count must be at least 1.")
    @Max(value = 10000, message = "Page count seems unrealistically large.")
    private Integer pages;

    @Size(max = 40, message = "Edition must not exceed 40 characters.")
    private String edition;

    @Size(max = 2000, message = "Description must not exceed 2000 characters.")
    private String description;

    @NotNull(message = "Total copies is required.")
    @Min(value = 1, message = "Total copies must be at least 1.")
    @Max(value = 200, message = "Total copies cannot exceed 200.")
    private Integer totalCopies = 1;

    private String accentColor = "#0f2238";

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

    public Integer getTotalCopies() {
        return totalCopies;
    }

    public void setTotalCopies(Integer totalCopies) {
        this.totalCopies = totalCopies;
    }

    public String getAccentColor() {
        return accentColor;
    }

    public void setAccentColor(String accentColor) {
        this.accentColor = accentColor;
    }
}
