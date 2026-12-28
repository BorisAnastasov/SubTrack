package com.subtrack.entity;

import com.subtrack.constant.DbConstants;
import com.subtrack.constant.ValidationConstants;
import com.subtrack.entity.enums.BillingCycle;
import com.subtrack.entity.enums.SubscriptionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "subscriptions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @NotBlank
    @Size(max = DbConstants.SUBSCRIPTION_NAME_MAX_LENGTH)
    @Column(nullable = false, length = DbConstants.SUBSCRIPTION_NAME_MAX_LENGTH)
    private String name;

    @NotNull
    @DecimalMin(ValidationConstants.MIN_SUBSCRIPTION_PRICE)
    @Digits(integer = DbConstants.DECIMAL_PRECISION - DbConstants.DECIMAL_SCALE,
            fraction = DbConstants.DECIMAL_SCALE)
    @Column(nullable = false, precision = DbConstants.DECIMAL_PRECISION, scale = DbConstants.DECIMAL_SCALE)
    private BigDecimal price;

    @NotBlank
    @Size(min = DbConstants.CURRENCY_CODE_LENGTH, max = DbConstants.CURRENCY_CODE_LENGTH)
    @Pattern(regexp = ValidationConstants.CURRENCY_REGEX)
    @Column(nullable = false, length = DbConstants.CURRENCY_CODE_LENGTH)
    private String currency;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "billing_cycle", nullable = false, length = DbConstants.ENUM_COLUMN_MAX_LENGTH)
    private BillingCycle billingCycle;

    @Column(name = "start_date")
    private LocalDate startDate;

    @NotNull
    @Column(name = "next_billing_date", nullable = false)
    private LocalDate nextBillingDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Size(max = DbConstants.PAYMENT_METHOD_MAX_LENGTH)
    @Column(name = "payment_method", length = DbConstants.PAYMENT_METHOD_MAX_LENGTH)
    private String paymentMethod;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = DbConstants.ENUM_COLUMN_MAX_LENGTH)
    private SubscriptionStatus status;

    @Column(columnDefinition = "TEXT")
    private String notes;
}