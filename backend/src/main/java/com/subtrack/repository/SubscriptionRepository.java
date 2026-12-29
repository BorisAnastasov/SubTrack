package com.subtrack.repository;

import com.subtrack.entity.Subscription;
import com.subtrack.entity.enums.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {
    List<Subscription> findByUserId(Long userId);

    List<Subscription> findByUserIdAndStatus(Long userId, SubscriptionStatus status);

    void deleteByUserId(Long userId);

    @EntityGraph(attributePaths = "user")
    List<Subscription> findByStatusAndNextBillingDateBetween(
            SubscriptionStatus status, LocalDate fromDate, LocalDate toDate);

    List<Subscription> findByStatusAndNextBillingDateLessThanEqual(
            SubscriptionStatus status, LocalDate date);

    Optional<Subscription> findByIdAndUserId(Long id, Long userId);
}