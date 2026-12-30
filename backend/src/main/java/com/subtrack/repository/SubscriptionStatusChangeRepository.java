package com.subtrack.repository;

import com.subtrack.entity.SubscriptionStatusChange;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SubscriptionStatusChangeRepository extends JpaRepository<SubscriptionStatusChange, Long> {
    List<SubscriptionStatusChange> findBySubscriptionIdOrderByChangedAtDesc(Long subscriptionId);

    @Modifying
    @Query("delete from SubscriptionStatusChange change where change.subscription.id = :subscriptionId")
    void deleteAllBySubscriptionId(@Param("subscriptionId") Long subscriptionId);
}
