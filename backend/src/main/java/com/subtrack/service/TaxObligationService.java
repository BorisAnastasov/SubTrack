package com.subtrack.service;

import com.subtrack.dto.request.TaxObligationFilterRequest;
import com.subtrack.dto.request.CreateTaxObligationRequest;
import com.subtrack.dto.request.UpdateTaxObligationRequest;
import com.subtrack.dto.response.TaxObligationResponse;
import com.subtrack.dto.response.TaxObligationSummaryResponse;

import java.util.List;

public interface TaxObligationService {
    List<TaxObligationResponse> searchTaxObligations(TaxObligationFilterRequest request);

    List<TaxObligationResponse> getUpcomingTaxObligations(Long userId, int days);

    TaxObligationSummaryResponse getSummary(Long userId);

    String exportTaxObligations(Long userId);

    TaxObligationResponse createTaxObligation(Long userId, CreateTaxObligationRequest request);

    TaxObligationResponse editTaxObligation(Long userId, Long obligationId, UpdateTaxObligationRequest request);

    TaxObligationResponse updatePaid(Long userId, Long obligationId, boolean isPaid);

    void deleteTaxObligation(Long userId, Long obligationId);
}
