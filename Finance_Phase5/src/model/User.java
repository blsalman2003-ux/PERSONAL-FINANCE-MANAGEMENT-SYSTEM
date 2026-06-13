package model;

import javax.persistence.*;

@Entity
@Table(name = "Users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @Column(name = "email", unique = true, nullable = false)
    private String email;

    @Column(name = "password_hash")
    private String passwordHash;

    public User() {}

    public User(String id, String firstName, String lastName, String email, String passwordHash) {
        this.id           = (id == null || id.equals("0")) ? null : Integer.parseInt(id);
        this.firstName    = firstName;
        this.lastName     = lastName;
        this.email        = email;
        this.passwordHash = passwordHash;
    }

    public String getId()           { return id == null ? null : String.valueOf(id); }
    public String getFirstName()    { return firstName; }
    public String getLastName()     { return lastName; }
    public String getEmail()        { return email; }
    public String getPasswordHash() { return passwordHash; }

    public void setId(String id) {
        this.id = (id == null || id.equals("0")) ? null : Integer.parseInt(id);
    }
    public void setFirstName(String firstName)    { this.firstName = firstName; }
    public void setLastName(String lastName)      { this.lastName = lastName; }
    public void setEmail(String email)            { this.email = email; }
    public void setPasswordHash(String ph)        { this.passwordHash = ph; }

    public String getFullName() { return firstName + " " + lastName; }
}
