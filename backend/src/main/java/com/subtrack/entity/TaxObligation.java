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
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "tax_obligations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TaxObligation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @NotBlank
    @Size(max = DbConstants.TAX_TITLE_MAX_LENGTH)
    @Column(nullable = false, length = DbConstants.TAX_TITLE_MAX_LENGTH)
    private String title;

    @NotNull
    @DecimalMin(ValidationConstants.MIN_SUBSCRIPTION_PRICE)
    @Digits(integer = DbConstants.DECIMAL_PRECISION - DbConstants.DECIMAL_SCALE,
            fraction = DbConstants.DECIMAL_SCALE)
    @Column(nullable = false, precision = DbConstants.DECIMAL_PRECISION, scale = DbConstants.DECIMAL_SCALE)
    private BigDecimal amount;

    @NotNull
    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "is_paid", nullable = false)
    private boolean isPaid = false;

    @Min(ValidationConstants.REMINDER_DAYS_BEFORE_MIN)
    @Max(ValidationConstants.REMINDER_DAYS_BEFORE_MAX)
    @Column(name = "reminder_days_before")
    private Integer reminderDaysBefore;
}