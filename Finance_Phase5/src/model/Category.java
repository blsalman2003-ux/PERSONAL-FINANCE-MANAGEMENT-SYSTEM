package model;

import javax.persistence.*;

@Entity
@Table(name = "Categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "name", unique = true, nullable = false)
    private String name;

    public Category() {}

    public Category(String id, String name) {
        this.id   = (id == null || id.equals("0")) ? null : Integer.parseInt(id);
        this.name = name;
    }

    public String getId()   { return id == null ? null : String.valueOf(id); }
    public String getName() { return name; }

    public void setId(String id) {
        this.id = (id == null || id.equals("0")) ? null : Integer.parseInt(id);
    }
    public void setName(String name) { this.name = name; }

    @Override
    public String toString() { return name; }
}
