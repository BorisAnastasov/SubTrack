package com.subtrack.repository;

import com.subtrack.entity.SubscriptionReminder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;

public interface SubscriptionReminderRepository extends JpaRepository<SubscriptionReminder, Long> {
    boolean existsBySubscriptionIdAndBillingDate(Long subscriptionId, LocalDate billingDate);

    @Modifying
    @Query("delete from SubscriptionReminder reminder where reminder.subscription.id = :subscriptionId")
    void deleteAllBySubscriptionId(@Param("subscriptionId") Long subscriptionId);
}
