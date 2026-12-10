package com.subtrack.service.impl;

import com.subtrack.dto.enums.SortDirection;
import com.subtrack.dto.enums.TaxObligationSortBy;
import com.subtrack.dto.request.CreateTaxObligationRequest;
import com.subtrack.dto.request.TaxObligationFilterRequest;
import com.subtrack.dto.response.TaxObligationResponse;
import com.subtrack.dto.response.TaxObligationSummaryResponse;
import com.subtrack.entity.TaxObligation;
import com.subtrack.entity.User;
import com.subtrack.repository.TaxObligationRepository;
import com.subtrack.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaxObligationServiceImplTest {

    @Mock
    private TaxObligationRepository taxObligationRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TaxObligationServiceImpl service;

    @Test
    void createsTaxObligationForUser() {
        Long userId = 1L;
        User user = new User();
        user.setId(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(taxObligationRepository.save(any(TaxObligation.class))).thenAnswer(invocation -> {
            TaxObligation saved = invocation.getArgument(0);
            saved.setId(42L);
            return saved;
        });

        TaxObligationResponse response = service.createTaxObligation(userId, new CreateTaxObligationRequest(
                " Property tax ",
                new BigDecimal("125.50"),
                LocalDate.of(2027, 1, 15),
                14,
                false));

        assertEquals(42L, response.id());
        assertEquals("Property tax", response.title());
        assertEquals(new BigDecimal("125.50"), response.amount());
        assertEquals(LocalDate.of(2027, 1, 15), response.dueDate());
        assertEquals(14, response.reminderDaysBefore());
        assertFalse(response.isPaid());
        verify(taxObligationRepository).save(any(TaxObligation.class));
    }

    @Test
    void filtersAndSortsObligationsForUser() {
        Long userId = 1L;
        TaxObligation later = obligation(2L, "Vehicle tax", "80.00", LocalDate.of(2027, 3, 1), false);
        TaxObligation earlier = obligation(1L, "Property tax", "200.00", LocalDate.of(2027, 1, 1), false);
        when(taxObligationRepository.findByUserId(userId)).thenReturn(List.of(later, earlier));

        List<TaxObligationResponse> result = service.searchTaxObligations(new TaxObligationFilterRequest(
                userId,
                "tax",
                false,
                LocalDate.of(2027, 1, 1),
                LocalDate.of(2027, 2, 1),
                TaxObligationSortBy.AMOUNT,
                SortDirection.DESCENDING));

        assertEquals(List.of(1L), result.stream().map(TaxObligationResponse::id).toList());
    }

    @Test
    void rejectsInvalidDateRange() {
        TaxObligationFilterRequest request = new TaxObligationFilterRequest(
                1L,
                null,
                null,
                LocalDate.of(2027, 2, 1),
                LocalDate.of(2027, 1, 1),
                null,
                null);

        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> service.searchTaxObligations(request));
    }

    @Test
    void updatesPaidStatusAndDeletesOnlyOwnedObligation() {
        TaxObligation obligation = obligation(2L, "Property tax", "200.00", LocalDate.now(), false);
        when(taxObligationRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.of(obligation));
        when(taxObligationRepository.save(obligation)).thenReturn(obligation);

        TaxObligationResponse response = service.updatePaid(1L, 2L, true);

        assertTrue(response.isPaid());
        service.deleteTaxObligation(1L, 2L);

        verify(taxObligationRepository).save(obligation);
        verify(taxObligationRepository).delete(obligation);
    }

    @Test
    void doesNotAllowUpdatingAnotherUsersObligation() {
        when(taxObligationRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.empty());

        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> service.updatePaid(1L, 2L, true));
    }

    @Test
    void returnsPaidUnpaidAndDueSummaryTotals() {
        LocalDate today = LocalDate.now();
        when(taxObligationRepository.findByUserId(1L)).thenReturn(List.of(
                obligation(1L, "Overdue", "30.00", today.minusDays(1), false),
                obligation(2L, "Upcoming", "50.00", today.plusDays(20), false),
                obligation(3L, "Paid", "20.00", today, true)));

        TaxObligationSummaryResponse summary = service.getSummary(1L);

        assertEquals(3, summary.totalCount());
        assertEquals(1, summary.paidCount());
        assertEquals(2, summary.unpaidCount());
        assertEquals(1, summary.overdueCount());
        assertEquals(1, summary.dueInNext30DaysCount());
        assertEquals(new BigDecimal("100.00"), summary.totalAmount());
        assertEquals(new BigDecimal("20.00"), summary.paidAmount());
        assertEquals(new BigDecimal("80.00"), summary.unpaidAmount());
        assertEquals(new BigDecimal("30.00"), summary.overdueAmount());
        assertEquals(new BigDecimal("50.00"), summary.dueInNext30DaysAmount());
    }

    private TaxObligation obligation(
            Long id, String title, String amount, LocalDate dueDate, boolean isPaid) {
        TaxObligation obligation = new TaxObligation();
        obligation.setId(id);
        obligation.setTitle(title);
        obligation.setAmount(new BigDecimal(amount));
        obligation.setDueDate(dueDate);
        obligation.setPaid(isPaid);
        return obligation;
    }
}
