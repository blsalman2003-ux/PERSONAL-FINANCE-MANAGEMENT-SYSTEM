package model;

public class CategorySummaryEntry {

    private final String category;
    private final double total;

    public CategorySummaryEntry(String category, double total) {
        this.category = category;
        this.total    = total;
    }

    public String getCategory() { return category; }
    public double getTotal()    { return total; }
}
