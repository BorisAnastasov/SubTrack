package com.subtrack.service.impl;

import com.subtrack.constant.MessageConstants;
import com.subtrack.dto.enums.DirectionSortBy;
import com.subtrack.dto.enums.TaxObligationSortBy;
import com.subtrack.dto.request.CreateTaxObligationRequest;
import com.subtrack.dto.request.TaxObligationFilterRequest;
import com.subtrack.dto.request.UpdateTaxObligationRequest;
import com.subtrack.dto.response.TaxObligationResponse;
import com.subtrack.dto.response.TaxObligationSummaryResponse;
import com.subtrack.entity.TaxObligation;
import com.subtrack.entity.User;
import com.subtrack.exception.tax.TaxObligationNotFoundException;
import com.subtrack.exception.user.UserNotFoundException;
import com.subtrack.repository.TaxObligationRepository;
import com.subtrack.repository.UserRepository;
import com.subtrack.service.TaxObligationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class TaxObligationServiceImpl implements TaxObligationService {

    private final TaxObligationRepository taxObligationRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public List<TaxObligationResponse> searchTaxObligations(TaxObligationFilterRequest request) {
        if (request.fromDate() != null && request.toDate() != null
                && request.fromDate().isAfter(request.toDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MessageConstants.ERROR_DATE_RANGE_INVALID);
        }

        String searchTerm = request.searchTerm() == null
                ? null
                : request.searchTerm().trim().toLowerCase(Locale.ROOT);
        Comparator<TaxObligation> comparator = obligationComparator(request.sortBy(), request.directionSortBy());

        return taxObligationRepository.findByUserId(request.userId()).stream()
                .filter(item -> request.isPaid() == null || item.isPaid() == request.isPaid())
                .filter(item -> request.fromDate() == null || !item.getDueDate().isBefore(request.fromDate()))
                .filter(item -> request.toDate() == null || !item.getDueDate().isAfter(request.toDate()))
                .filter(item -> matchesQuery(item, searchTerm))
                .sorted(comparator)
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaxObligationResponse> getUpcomingTaxObligations(Long userId, int days) {
        if (days < 1 || days > 365) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, MessageConstants.ERROR_UPCOMING_DAYS_RANGE_INVALID);
        }
        return searchTaxObligations(new TaxObligationFilterRequest(userId, days));
    }

    @Override
    @Transactional(readOnly = true)
    public TaxObligationSummaryResponse getSummary(Long userId) {
        LocalDate today = LocalDate.now();
        LocalDate endOfWindow = today.plusDays(30);
        int paidCount = 0;
        int overdueCount = 0;
        int dueInNext30DaysCount = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal paidAmount = BigDecimal.ZERO;
        BigDecimal unpaidAmount = BigDecimal.ZERO;
        BigDecimal overdueAmount = BigDecimal.ZERO;
        BigDecimal dueInNext30DaysAmount = BigDecimal.ZERO;

        List<TaxObligation> obligations = taxObligationRepository.findByUserId(userId);
        for (TaxObligation obligation : obligations) {
            BigDecimal amount = obligation.getAmount();
            totalAmount = totalAmount.add(amount);
            if (obligation.isPaid()) {
                paidCount++;
                paidAmount = paidAmount.add(amount);
            } else {
                unpaidAmount = unpaidAmount.add(amount);
                if (obligation.getDueDate().isBefore(today)) {
                    overdueCount++;
                    overdueAmount = overdueAmount.add(amount);
                } else if (!obligation.getDueDate().isAfter(endOfWindow)) {
                    dueInNext30DaysCount++;
                    dueInNext30DaysAmount = dueInNext30DaysAmount.add(amount);
                }
            }
        }

        return new TaxObligationSummaryResponse(
                obligations.size(),
                paidCount,
                obligations.size() - paidCount,
                overdueCount,
                dueInNext30DaysCount,
                totalAmount,
                paidAmount,
                unpaidAmount,
                overdueAmount,
                dueInNext30DaysAmount);
    }

    @Override
    @Transactional(readOnly = true)
    public String exportTaxObligations(Long userId) {
        StringBuilder csv = new StringBuilder("title,amount,dueDate,isPaid,reminderDaysBefore\n");
        for (TaxObligation obligation : taxObligationRepository.findByUserId(userId)) {
            csv.append(csvValue(obligation.getTitle())).append(',')
                    .append(csvValue(obligation.getAmount().toPlainString())).append(',')
                    .append(csvValue(obligation.getDueDate().toString())).append(',')
                    .append(csvValue(Boolean.toString(obligation.isPaid()))).append(',')
                    .append(csvValue(obligation.getReminderDaysBefore() == null
                            ? null : obligation.getReminderDaysBefore().toString()))
                    .append('\n');
        }
        return csv.toString();
    }

    @Override
    public TaxObligationResponse createTaxObligation(Long userId, CreateTaxObligationRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(MessageConstants.ERROR_USER_NOT_FOUND + userId));

        TaxObligation obligation = new TaxObligation();
        obligation.setUser(user);
        obligation.setTitle(request.title().trim());
        obligation.setAmount(request.amount());
        obligation.setDueDate(request.dueDate());
        obligation.setReminderDaysBefore(request.reminderDaysBefore());
        obligation.setPaid(Boolean.TRUE.equals(request.isPaid()));
        return toResponse(taxObligationRepository.save(obligation));
    }

    @Override
    public TaxObligationResponse editTaxObligation(
            Long userId, Long obligationId, UpdateTaxObligationRequest request) {
        TaxObligation obligation = getOwnedObligation(userId, obligationId);
        if (request.title() != null) {
            obligation.setTitle(request.title().trim());
        }
        if (request.amount() != null) {
            obligation.setAmount(request.amount());
        }
        if (request.dueDate() != null) {
            obligation.setDueDate(request.dueDate());
        }
        if (request.reminderDaysBefore() != null) {
            obligation.setReminderDaysBefore(request.reminderDaysBefore());
        }
        if (request.isPaid() != null) {
            obligation.setPaid(request.isPaid());
        }
        return toResponse(taxObligationRepository.save(obligation));
    }

    @Override
    public TaxObligationResponse updatePaid(Long userId, Long obligationId, boolean isPaid) {
        TaxObligation obligation = getOwnedObligation(userId, obligationId);
        obligation.setPaid(isPaid);
        return toResponse(taxObligationRepository.save(obligation));
    }

    @Override
    public void deleteTaxObligation(Long userId, Long obligationId) {
        taxObligationRepository.delete(getOwnedObligation(userId, obligationId));
    }

    private TaxObligation getOwnedObligation(Long userId, Long obligationId) {
        return taxObligationRepository.findByIdAndUserId(obligationId, userId)
                .orElseThrow(() -> new TaxObligationNotFoundException(
                        MessageConstants.ERROR_TAX_OBLIGATION_NOT_FOUND + obligationId));
    }

    private TaxObligationResponse toResponse(TaxObligation obligation) {
        return new TaxObligationResponse(
                obligation.getId(),
                obligation.getTitle(),
                obligation.getAmount(),
                obligation.getDueDate(),
                obligation.isPaid(),
                obligation.getReminderDaysBefore());
    }

    private Comparator<TaxObligation> obligationComparator(
            TaxObligationSortBy sortBy, DirectionSortBy directionSortBy) {
        sortBy = sortBy == null ? TaxObligationSortBy.DUE_DATE : sortBy;
        Comparator<TaxObligation> comparator = switch (sortBy) {
            case TITLE -> Comparator.comparing(TaxObligation::getTitle, String.CASE_INSENSITIVE_ORDER);
            case AMOUNT -> Comparator.comparing(TaxObligation::getAmount);
            case PAID -> Comparator.comparing(TaxObligation::isPaid);
            case DUE_DATE -> Comparator.comparing(TaxObligation::getDueDate);
        };
        if (directionSortBy == DirectionSortBy.DESCENDING) {
            return comparator.reversed();
        }
        return comparator;
    }

    private boolean matchesQuery(TaxObligation obligation, String searchTerm) {
        return searchTerm == null || searchTerm.isBlank()
                || obligation.getTitle().toLowerCase(Locale.ROOT).contains(searchTerm);
    }

    private String csvValue(String value) {
        return value == null ? "" : "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
