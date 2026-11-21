package kz.kyzuzatu.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** Пользователь: клиент, менеджер или владелец. Пароль хранится только как BCrypt-хеш. */
@Entity
@Table(name = "users")
public class User {
    public static final String CLIENT = "client", MANAGER = "manager", OWNER = "owner";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false, length = 20)
    private String role = CLIENT;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public User() {}

    public User(String name, String email, String passwordHash, String role) {
        this.name = name; this.email = email; this.passwordHash = passwordHash; this.role = role;
    }

    public boolean isStaff() { return MANAGER.equals(role) || OWNER.equals(role); }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public Instant getCreatedAt() { return createdAt; }
}
