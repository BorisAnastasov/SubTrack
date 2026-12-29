package com.subtrack.repository;

import com.subtrack.entity.TaxObligation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaxObligationRepository extends JpaRepository<TaxObligation, Long> {
    List<TaxObligation> findByUserId(Long userId);

    void deleteByUserId(Long userId);

    Optional<TaxObligation> findByIdAndUserId(Long id, Long userId);
}