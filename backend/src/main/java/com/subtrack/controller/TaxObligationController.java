package com.subtrack.controller;

import com.subtrack.constant.ApiConstants;
import com.subtrack.dto.request.CreateTaxObligationRequest;
import com.subtrack.dto.request.TaxObligationFilterRequest;
import com.subtrack.dto.request.UpdateTaxObligationPaidRequest;
import com.subtrack.dto.request.UpdateTaxObligationRequest;
import com.subtrack.dto.response.TaxObligationResponse;
import com.subtrack.dto.response.TaxObligationSummaryResponse;
import com.subtrack.security.CustomUserDetails;
import com.subtrack.service.TaxObligationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasAuthority('USER') and !hasAuthority('ADMIN')")
public class TaxObligationController {

    public static final int MAX_DAYS = 365;
    public static final int MIN_DAYS = 1;
    private final TaxObligationService taxObligationService;

    @PostMapping(ApiConstants.TAX_OBLIGATIONS_QUERY)
    public ResponseEntity<List<TaxObligationResponse>> getTaxObligations(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody TaxObligationFilterRequest request) {
        TaxObligationFilterRequest userRequest = new TaxObligationFilterRequest(
                user.getId(),
                request.searchTerm(),
                request.isPaid(),
                request.fromDate(),
                request.toDate(),
                request.sortBy(),
                request.directionSortBy());
        return ResponseEntity.ok(taxObligationService.searchTaxObligations(userRequest));
    }

    @GetMapping(ApiConstants.TAX_OBLIGATIONS_UPCOMING)
    public ResponseEntity<List<TaxObligationResponse>> getUpcomingTaxObligations(
            @AuthenticationPrincipal CustomUserDetails user,
            @Min(MIN_DAYS) @Max(MAX_DAYS) @RequestParam(defaultValue = "30") int days) {
        return ResponseEntity.ok(taxObligationService.getUpcomingTaxObligations(user.getId(), days));
    }

    @GetMapping(ApiConstants.TAX_OBLIGATIONS_SUMMARY)
    public ResponseEntity<TaxObligationSummaryResponse> getSummary(
            @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(taxObligationService.getSummary(user.getId()));
    }

    @GetMapping(value = ApiConstants.TAX_OBLIGATIONS_EXPORT, produces = "text/csv")
    public ResponseEntity<String> exportTaxObligations(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=subtrack-tax-obligations.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(taxObligationService.exportTaxObligations(user.getId()));
    }

    @PostMapping(ApiConstants.TAX_OBLIGATIONS_CREATE)
    public ResponseEntity<TaxObligationResponse> createTaxObligation(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody CreateTaxObligationRequest request) {
        return ResponseEntity.ok(taxObligationService.createTaxObligation(user.getId(), request));
    }

    @PutMapping(ApiConstants.TAX_OBLIGATION_EDIT)
    public ResponseEntity<TaxObligationResponse> editTaxObligation(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaxObligationRequest request) {
        return ResponseEntity.ok(taxObligationService.editTaxObligation(user.getId(), id, request));
    }

    @PatchMapping(ApiConstants.TAX_OBLIGATION_PAID)
    public ResponseEntity<TaxObligationResponse> updatePaid(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaxObligationPaidRequest request) {
        return ResponseEntity.ok(taxObligationService.updatePaid(user.getId(), id, request.isPaid()));
    }

    @DeleteMapping(ApiConstants.TAX_OBLIGATION_DELETE)
    public ResponseEntity<Void> deleteTaxObligation(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id) {
        taxObligationService.deleteTaxObligation(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
