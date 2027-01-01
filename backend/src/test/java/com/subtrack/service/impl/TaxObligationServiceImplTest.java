package com.subtrack.service.impl;

import com.subtrack.dto.request.CreateTaxObligationRequest;
import com.subtrack.dto.request.TaxObligationFilterRequest;
import com.subtrack.dto.request.UpdateTaxObligationRequest;
import com.subtrack.dto.response.TaxObligationResponse;
import com.subtrack.dto.response.TaxObligationSummaryResponse;
import com.subtrack.dto.enums.DirectionSortBy;
import com.subtrack.dto.enums.TaxObligationSortBy;
import com.subtrack.entity.TaxObligation;
import com.subtrack.entity.User;
import com.subtrack.exception.validation.DateRangeInvalidException;
import com.subtrack.exception.validation.InvalidUpcomingDaysException;
import com.subtrack.exception.tax.TaxObligationNotFoundException;
import com.subtrack.exception.user.UserNotFoundException;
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
    private TaxObligationServiceImpl taxObligationService;

    @Test
    void testSearchTaxObligationsSucceeds() {
        TaxObligation obligation = createObligation(
                5L, "Income tax", new BigDecimal("500"), LocalDate.now().plusDays(10), false);
        when(taxObligationRepository.findByUserId(42L)).thenReturn(List.of(obligation));

        var response = taxObligationService.searchTaxObligations(
                new TaxObligationFilterRequest(42L, "income", false, null, null, null, null));

        assertEquals(1, response.size());
        assertEquals("Income tax", response.getFirst().title());
    }

    @Test
    void testSearchTaxObligationsAppliesFiltersAndSortOptions() {
        LocalDate today = LocalDate.now();
        TaxObligation matches = createObligation(
                1L, "Income tax", new BigDecimal("100"), today, false);
        TaxObligation paid = createObligation(
                2L, "Income tax paid", new BigDecimal("200"), today.plusDays(2), true);
        TaxObligation outsideWindow = createObligation(
                3L, "Income tax later", new BigDecimal("300"), today.plusDays(31), false);
        TaxObligation wrongSearch = createObligation(
                4L, "Property tax", new BigDecimal("400"), today, false);
        when(taxObligationRepository.findByUserId(42L))
                .thenReturn(List.of(matches, paid, outsideWindow, wrongSearch));

        var filtered = taxObligationService.searchTaxObligations(
                new TaxObligationFilterRequest(
                        42L, " INCOME ", false, today, today.plusDays(30),
                        TaxObligationSortBy.TITLE, DirectionSortBy.DESCENDING));

        assertEquals(List.of("Income tax"), filtered.stream().map(TaxObligationResponse::title).toList());

        for (TaxObligationSortBy sortBy : TaxObligationSortBy.values()) {
            var sorted = taxObligationService.searchTaxObligations(
                    new TaxObligationFilterRequest(
                            42L, null, null, null, null, sortBy, DirectionSortBy.DESCENDING));
            assertEquals(4, sorted.size());
        }
    }

    @Test
    void testSearchTaxObligationsReversedDateRangeThrows() {
        TaxObligationFilterRequest request = new TaxObligationFilterRequest(
                42L, null, null,
                LocalDate.now().plusDays(10), LocalDate.now(), null, null);

        assertThrows(
                DateRangeInvalidException.class,
                () -> taxObligationService.searchTaxObligations(request));
    }

    @Test
    void testGetUpcomingTaxObligationsInvalidDaysThrows() {
        assertThrows(
                InvalidUpcomingDaysException.class,
                () -> taxObligationService.getUpcomingTaxObligations(42L, 366));
    }

    @Test
    void testGetUpcomingTaxObligationsAcceptsBounds() {
        when(taxObligationRepository.findByUserId(42L)).thenReturn(List.of());

        assertTrue(taxObligationService.getUpcomingTaxObligations(42L, 1).isEmpty());
        assertTrue(taxObligationService.getUpcomingTaxObligations(42L, 365).isEmpty());
    }

    @Test
    void testGetSummarySucceeds() {
        LocalDate today = LocalDate.now();
        TaxObligation paid = createObligation(
                1L, "Paid", new BigDecimal("100"), today.minusDays(1), true);
        TaxObligation overdue = createObligation(
                2L, "Overdue", new BigDecimal("200"), today.minusDays(1), false);
        TaxObligation upcoming = createObligation(
                3L, "Upcoming", new BigDecimal("300"), today.plusDays(10), false);
        when(taxObligationRepository.findByUserId(42L))
                .thenReturn(List.of(paid, overdue, upcoming));

        TaxObligationSummaryResponse summary =
                taxObligationService.getSummary(42L);

        assertEquals(3, summary.totalCount());
        assertEquals(1, summary.paidCount());
        assertEquals(2, summary.unpaidCount());
        assertEquals(1, summary.overdueCount());
        assertEquals(1, summary.dueInNext30DaysCount());
        assertEquals(new BigDecimal("600"), summary.totalAmount());
        assertEquals(new BigDecimal("100"), summary.paidAmount());
    }

    @Test
    void testGetSummaryIncludesTodayAndThirtyDayBoundary() {
        LocalDate today = LocalDate.now();
        when(taxObligationRepository.findByUserId(42L)).thenReturn(List.of(
                createObligation(1L, "Today", new BigDecimal("10"), today, false),
                createObligation(2L, "Last day", new BigDecimal("20"), today.plusDays(30), false),
                createObligation(3L, "Too late", new BigDecimal("30"), today.plusDays(31), false)));

        TaxObligationSummaryResponse summary = taxObligationService.getSummary(42L);

        assertEquals(2, summary.dueInNext30DaysCount());
        assertEquals(new BigDecimal("30"), summary.dueInNext30DaysAmount());
    }

    @Test
    void testExportTaxObligationsSucceeds() {
        TaxObligation obligation = createObligation(
                5L, "Income \"tax\"", new BigDecimal("500.00"), LocalDate.now(), false);
        when(taxObligationRepository.findByUserId(42L)).thenReturn(List.of(obligation));

        String csv = taxObligationService.exportTaxObligations(42L);

        assertTrue(csv.startsWith("title,amount,dueDate,isPaid,reminderDaysBefore"));
        assertTrue(csv.contains("\"Income \"\"tax\"\"\""));
        assertTrue(csv.contains("500.00"));
    }

    @Test
    void testExportTaxObligationsHandlesNullReminder() {
        TaxObligation obligation = createObligation(
                5L, "Tax", new BigDecimal("500.00"), LocalDate.now(), false);
        obligation.setReminderDaysBefore(null);
        when(taxObligationRepository.findByUserId(42L)).thenReturn(List.of(obligation));

        assertTrue(taxObligationService.exportTaxObligations(42L).contains(",\"false\",\n"));
    }

    @Test
    void testCreateTaxObligationSucceeds() {
        User user = createUser();
        CreateTaxObligationRequest request = new CreateTaxObligationRequest(
                "  Income tax  ", new BigDecimal("500"), LocalDate.now().plusDays(10), 7, false);
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));
        when(taxObligationRepository.save(any(TaxObligation.class))).thenAnswer(invocation -> {
            TaxObligation obligation = invocation.getArgument(0);
            obligation.setId(5L);
            return obligation;
        });

        TaxObligationResponse response =
                taxObligationService.createTaxObligation(42L, request);

        assertEquals(5L, response.id());
        assertEquals("Income tax", response.title());
        assertEquals(new BigDecimal("500"), response.amount());
    }

    @Test
    void testCreateTaxObligationUserNotFoundThrows() {
        CreateTaxObligationRequest request = new CreateTaxObligationRequest(
                "Income tax", new BigDecimal("500"), LocalDate.now(), 7, false);
        when(userRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(
                UserNotFoundException.class,
                () -> taxObligationService.createTaxObligation(42L, request));
    }

    @Test
    void testEditTaxObligationSucceeds() {
        TaxObligation obligation = createObligation(
                5L, "Old", new BigDecimal("100"), LocalDate.now(), false);
        UpdateTaxObligationRequest request = new UpdateTaxObligationRequest(
                " Updated ", new BigDecimal("250"), LocalDate.now().plusDays(5), 3, true);
        when(taxObligationRepository.findByIdAndUserId(5L, 42L))
                .thenReturn(Optional.of(obligation));
        when(taxObligationRepository.save(obligation)).thenReturn(obligation);

        TaxObligationResponse response =
                taxObligationService.editTaxObligation(42L, 5L, request);

        assertEquals("Updated", response.title());
        assertEquals(new BigDecimal("250"), response.amount());
        assertTrue(response.isPaid());
        verify(taxObligationRepository).save(obligation);
    }

    @Test
    void testEditTaxObligationWithNoChangesSucceeds() {
        TaxObligation obligation = createObligation(
                5L, "Tax", new BigDecimal("100"), LocalDate.now(), false);
        when(taxObligationRepository.findByIdAndUserId(5L, 42L))
                .thenReturn(Optional.of(obligation));
        when(taxObligationRepository.save(obligation)).thenReturn(obligation);

        TaxObligationResponse response = taxObligationService.editTaxObligation(
                42L, 5L, new UpdateTaxObligationRequest(null, null, null, null, null));

        assertEquals("Tax", response.title());
        assertEquals(new BigDecimal("100"), response.amount());
        assertEquals(LocalDate.now(), response.dueDate());
    }

    @Test
    void testEditTaxObligationNotFoundThrows() {
        when(taxObligationRepository.findByIdAndUserId(5L, 42L))
                .thenReturn(Optional.empty());

        assertThrows(
                TaxObligationNotFoundException.class,
                () -> taxObligationService.editTaxObligation(
                        42L, 5L,
                        new UpdateTaxObligationRequest(
                                "Updated", null, null, null, null)));
    }

    @Test
    void testUpdatePaidSucceeds() {
        TaxObligation obligation = createObligation(
                5L, "Tax", new BigDecimal("100"), LocalDate.now(), false);
        when(taxObligationRepository.findByIdAndUserId(5L, 42L))
                .thenReturn(Optional.of(obligation));
        when(taxObligationRepository.save(obligation)).thenReturn(obligation);

        TaxObligationResponse response =
                taxObligationService.updatePaid(42L, 5L, true);

        assertTrue(response.isPaid());
        verify(taxObligationRepository).save(obligation);
    }

    @Test
    void testDeleteTaxObligationSucceeds() {
        TaxObligation obligation = createObligation(
                5L, "Tax", new BigDecimal("100"), LocalDate.now(), false);
        when(taxObligationRepository.findByIdAndUserId(5L, 42L))
                .thenReturn(Optional.of(obligation));

        taxObligationService.deleteTaxObligation(42L, 5L);

        verify(taxObligationRepository).delete(obligation);
    }

    private User createUser() {
        User user = new User();
        user.setId(42L);
        return user;
    }

    private TaxObligation createObligation(
            Long id, String title, BigDecimal amount, LocalDate dueDate, boolean paid) {
        TaxObligation obligation = new TaxObligation();
        obligation.setId(id);
        obligation.setUser(createUser());
        obligation.setTitle(title);
        obligation.setAmount(amount);
        obligation.setDueDate(dueDate);
        obligation.setPaid(paid);
        obligation.setReminderDaysBefore(7);
        return obligation;
    }
}
