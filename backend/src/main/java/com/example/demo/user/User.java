package com.example.demo.user;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "users", schema = "public")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "username", nullable = false, unique = true, length = 20)
    private String username;

    @Column(name = "password_hash", nullable = false, columnDefinition = "text")
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private UserRole role = UserRole.USER;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(name = "is_blocked", nullable = false)
    private boolean blocked;

    @Column(name = "blocked_until")
    private OffsetDateTime blockedUntil;

    public boolean isBlocked() {
        return blocked && (blockedUntil == null || blockedUntil.isAfter(OffsetDateTime.now()));
    }

    public OffsetDateTime getBlockedUntil() { return blockedUntil; }

    @Column(name = "nickname", length = 20)
    private String nickname;

    public String getNickname() { return nickname; }
    public String getDisplayName() { return displayName(id, nickname); }

    public static String displayName(UUID id, String nickname) {
        if (nickname != null && !nickname.isBlank()) {
            return nickname;
        }
        int number = 1000 + Math.floorMod(id.hashCode(), 9000);
        return "웹툰 이용자 " + number;
    }

    public User() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public UserRole getRole() { return role; }
    public void setRole(UserRole role) { this.role = role; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
