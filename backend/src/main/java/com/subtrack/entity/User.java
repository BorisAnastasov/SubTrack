package com.subtrack.entity;

import com.subtrack.constant.DbConstants;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = DbConstants.EMAIL_MAX_LENGTH)
    private String email;

    @Column(name = "password_hash", nullable = false, length = DbConstants.PASSWORD_HASH_MAX_LENGTH)
    private String passwordHash;

    @Column(name = "is_premium", nullable = false)
    private boolean isPremium = false;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "is_verified", nullable = false, columnDefinition = "boolean default true")
    private boolean isVerified = true;

    @Column(name = "preferred_currency", nullable = false, length = 3, columnDefinition = "varchar(3) default 'EUR'")
    private String preferredCurrency = "EUR";

    @Column(name = "night_theme_enabled", nullable = false, columnDefinition = "boolean default false")
    private boolean nightThemeEnabled = false;

    @Column(name = "email_reminder_enabled", nullable = false, columnDefinition = "boolean default false")
    private boolean emailReminderEnabled  = false;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();
}