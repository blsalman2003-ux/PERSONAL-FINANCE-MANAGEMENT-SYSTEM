package model;

import javax.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "Transactions")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(name = "amount")
    private double amount;

    @Column(name = "type")
    private String type;

    @Column(name = "date")
    @Temporal(TemporalType.DATE)
    private java.util.Date date;

    @Column(name = "description", length = 500)
    private String description;

    public Transaction() {}

    public Transaction(String id, User user, Category category,
                       double amount, String type, LocalDate date, String description) {
        this.id          = (id == null || id.equals("0")) ? null : Integer.parseInt(id);
        this.user        = user;
        this.category    = category;
        this.amount      = amount;
        this.type        = type;
        this.description = description;
        setDate(date);
    }

    public String getId()         { return id == null ? null : String.valueOf(id); }
    public User getUser()         { return user; }
    public Category getCategory() { return category; }
    public double getAmount()     { return amount; }
    public String getType()       { return type; }
    public String getDescription(){ return description; }

    public String getUserId()     { return user == null ? null : user.getId(); }
    public String getCategoryId() { return category == null ? null : category.getId(); }

    public LocalDate getDate() {
        if (this.date == null) return null;
        if (this.date instanceof java.sql.Date)
            return ((java.sql.Date) this.date).toLocalDate();
        return new java.sql.Date(this.date.getTime()).toLocalDate();
    }

    public void setId(String id) {
        this.id = (id == null || id.equals("0")) ? null : Integer.parseInt(id);
    }
    public void setUser(User user)             { this.user = user; }
    public void setCategory(Category category) { this.category = category; }
    public void setAmount(double amount)       { this.amount = amount; }
    public void setType(String type)           { this.type = type; }
    public void setDescription(String d)       { this.description = d; }
    public void setDate(LocalDate date) {
        this.date = (date == null) ? null : java.sql.Date.valueOf(date);
    }
}
