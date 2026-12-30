package com.subtrack.controller;

import com.subtrack.constant.ApiConstants;
import com.subtrack.constant.ValidationConstants;
import com.subtrack.dto.request.CreateSubscriptionRequest;
import com.subtrack.dto.request.SubscriptionFilterRequest;
import com.subtrack.dto.request.UpdateSubscriptionRequest;
import com.subtrack.dto.request.UpdateSubscriptionStatusRequest;
import com.subtrack.dto.response.CategoryOptionResponse;
import com.subtrack.dto.response.EnumOptionResponse;
import com.subtrack.dto.response.SubscriptionOptionsResponse;
import com.subtrack.dto.response.SubscriptionResponse;
import com.subtrack.dto.response.SubscriptionSummaryResponse;
import com.subtrack.entity.Category;
import com.subtrack.entity.enums.BillingCycle;
import com.subtrack.entity.enums.SubscriptionStatus;
import com.subtrack.repository.CategoryRepository;
import com.subtrack.security.CustomUserDetails;
import com.subtrack.service.SubscriptionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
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

import java.util.Arrays;
import java.util.List;

@RestController
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasAuthority('USER') and !hasAuthority('ADMIN')")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;
    private final CategoryRepository categoryRepository;

    @PostMapping(ApiConstants.SUBSCRIPTIONS_QUERY)
    public ResponseEntity<List<SubscriptionResponse>> getSubscriptions(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody SubscriptionFilterRequest request) {
        SubscriptionFilterRequest userRequest = new SubscriptionFilterRequest(
                user.getId(),
                request.searchTerm(),
                request.status(),
                request.categoryId(),
                request.billingCycle(),
                request.fromDate(),
                request.toDate(),
                request.subscriptionSortBy(),
                request.directionSortBy());
        return ResponseEntity.ok(subscriptionService.searchSubscriptions(userRequest));
    }

    @GetMapping(ApiConstants.SUBSCRIPTIONS_UPCOMING)
    public ResponseEntity<List<SubscriptionResponse>> getUpcomingSubscriptions(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @Min(ValidationConstants.UPCOMING_SUBSCRIPTIONS_DAYS_MIN)
            @Max(ValidationConstants.UPCOMING_SUBSCRIPTIONS_DAYS_MAX)
            @RequestParam(defaultValue = "30") int days) {
        return ResponseEntity.ok(subscriptionService.getUpcomingSubscriptions(
                user.getId(), days));
    }

    @GetMapping(ApiConstants.SUBSCRIPTIONS_SUMMARY)
    public ResponseEntity<SubscriptionSummaryResponse> getSummary(
            @AuthenticationPrincipal CustomUserDetails user,
            @Pattern(regexp = ValidationConstants.CURRENCY_REGEX) @RequestParam(required = false) String currency) {
        return ResponseEntity.ok(subscriptionService.getSummary(
                user.getId(), currency != null ? currency : user.getUser().getPreferredCurrency()));
    }

    @GetMapping(value = ApiConstants.SUBSCRIPTIONS_EXPORT, produces = "text/csv")
    public ResponseEntity<String> exportSubscriptions(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=subtrack-subscriptions.csv")
                .contentType(new MediaType("text", "csv"))
                .body(subscriptionService.exportSubscriptions(user.getId()));
    }

    @PostMapping(ApiConstants.SUBSCRIPTIONS_CREATE)
    public ResponseEntity<SubscriptionResponse> createSubscription(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody CreateSubscriptionRequest request) {
        return ResponseEntity.ok(subscriptionService.createSubscription(user.getId(), request));
    }

    @PutMapping(ApiConstants.SUBSCRIPTION_EDIT)
    public ResponseEntity<SubscriptionResponse> editSubscription(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id,
            @Valid @RequestBody UpdateSubscriptionRequest request) {
        return ResponseEntity.ok(subscriptionService.editSubscription(user.getId(), id, request));
    }

    @DeleteMapping(ApiConstants.SUBSCRIPTION_DELETE)
    public ResponseEntity<Void> deleteSubscription(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id) {
        subscriptionService.deleteSubscription(user.getId(), id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping(ApiConstants.SUBSCRIPTION_STATUS)
    public ResponseEntity<SubscriptionResponse> updateStatus(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id,
            @Valid @RequestBody UpdateSubscriptionStatusRequest request) {
        return ResponseEntity.ok(subscriptionService.updateStatus(user.getId(), id, request.status()));
    }

    @GetMapping(ApiConstants.SUBSCRIPTIONS_OPTIONS)
    public ResponseEntity<SubscriptionOptionsResponse> getOptions(
            @AuthenticationPrincipal CustomUserDetails user) {
        List<EnumOptionResponse> billingCycles = Arrays.stream(BillingCycle.values())
                .map(cycle -> new EnumOptionResponse(cycle.name(), toTitleCase(cycle.name())))
                .toList();

        List<EnumOptionResponse> statuses = Arrays.stream(SubscriptionStatus.values())
                .map(status -> new EnumOptionResponse(status.name(), toTitleCase(status.name())))
                .toList();

        List<CategoryOptionResponse> categories = categoryRepository.findByUserIdOrUserIsNull(user.getId())
                .stream()
                .map(this::toCategoryOption)
                .toList();

        return ResponseEntity.ok(new SubscriptionOptionsResponse(billingCycles, statuses, categories));
    }

    private CategoryOptionResponse toCategoryOption(Category category) {
        return new CategoryOptionResponse(
                category.getId(),
                category.getName(),
                category.getColor(),
                category.getUser() != null);
    }

    private String toTitleCase(String value) {
        String lowerCase = value.toLowerCase();
        return Character.toUpperCase(lowerCase.charAt(0)) + lowerCase.substring(1);
    }
}
