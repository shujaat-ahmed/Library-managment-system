package edu.athenaeum.library.dto;

public class CategoryStat {
    private final String category;
    private final long titleCount;
    private final long totalCopies;
    private final long availableCopies;
    private final int barPercent;

    public CategoryStat(String category, long titleCount, long totalCopies, long availableCopies, int barPercent) {
        this.category = category;
        this.titleCount = titleCount;
        this.totalCopies = totalCopies;
        this.availableCopies = availableCopies;
        this.barPercent = barPercent;
    }

    public String getCategory() {
        return category;
    }

    public long getTitleCount() {
        return titleCount;
    }

    public long getTotalCopies() {
        return totalCopies;
    }

    public long getAvailableCopies() {
        return availableCopies;
    }

    public int getBarPercent() {
        return barPercent;
    }
}
