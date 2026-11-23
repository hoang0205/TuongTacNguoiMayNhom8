package vn.edu.uet.learning;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "accounts")
public class Account {
    static final String PARENT = "PARENT", TEACHER = "TEACHER";
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, unique = true) public String username;
    // Encoded by the delegating PasswordEncoder, e.g. "{bcrypt}$2a$10$...".
    @Column(nullable = false) public String passwordHash;
    public String displayName;
    @Column(nullable = false) public String role;
    public boolean enabled;
    @Column(nullable = false) public Instant createdAt;
    protected Account() {}
    Account(String username, String passwordHash, String displayName, String role) {
        this.username = username; this.passwordHash = passwordHash; this.displayName = displayName; this.role = role;
        this.enabled = true; this.createdAt = Instant.now();
    }
}
