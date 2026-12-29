package com.subtrack.entity;

import com.subtrack.constant.DbConstants;
import com.subtrack.constant.ValidationConstants;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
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

    public static final int DEFAULT_DAYS_REMINDER = 3;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Email
    @NotBlank
    @Size(max = DbConstants.EMAIL_MAX_LENGTH)
    @Column(unique = true, nullable = false, length = DbConstants.EMAIL_MAX_LENGTH)
    private String email;

    @NotBlank
    @Size(max = DbConstants.PASSWORD_HASH_MAX_LENGTH)
    @Column(name = "password_hash", nullable = false, length = DbConstants.PASSWORD_HASH_MAX_LENGTH)
    private String passwordHash;

    @Column(name = "is_premium", nullable = false)
    private boolean isPremium = false;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "is_verified", nullable = false, columnDefinition = "boolean default true")
    private boolean isVerified = true;

    @NotBlank
    @Size(min = DbConstants.CURRENCY_CODE_LENGTH, max = DbConstants.CURRENCY_CODE_LENGTH)
    @Pattern(regexp = ValidationConstants.CURRENCY_REGEX)
    @Column(name = "preferred_currency", nullable = false, length = DbConstants.CURRENCY_CODE_LENGTH,
            columnDefinition = "varchar(3) default 'EUR'")
    private String preferredCurrency = "EUR";

    @Column(name = "night_theme_enabled", nullable = false, columnDefinition = "boolean default false")
    private boolean nightThemeEnabled = false;

    @Column(name = "email_reminder_enabled", nullable = false, columnDefinition = "boolean default false")
    private boolean emailReminderEnabled  = false;

    @Min(ValidationConstants.REMINDER_DAYS_BEFORE_MIN)
    @Max(ValidationConstants.REMINDER_DAYS_BEFORE_MAX)
    @Column(name = "reminder_days_before", nullable = false, columnDefinition = "integer default 3")
    private int reminderDaysBefore = DEFAULT_DAYS_REMINDER;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();
}