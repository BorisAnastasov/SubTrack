package com.subtrack.config.seeder;

import com.subtrack.entity.TaxObligation;
import com.subtrack.entity.User;
import com.subtrack.repository.TaxObligationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
public class TaxObligationSeeder {

    private final TaxObligationRepository taxObligationRepository;

    public void seed(List<User> users) {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate monthEnd = today.withDayOfMonth(today.lengthOfMonth());
        LocalDate firstMonthOverdue = clampToMonth(today.minusDays(12), monthStart, monthEnd);
        LocalDate secondMonthOverdue = clampToMonth(today.minusDays(5), monthStart, monthEnd);
        LocalDate thisMonthUpcoming = clampToMonth(today.plusDays(7), monthStart, monthEnd);
        LocalDate thisMonthLater = clampToMonth(today.plusDays(15), monthStart, monthEnd);

        for (User user : users) {
            seedObligation(user, "Annual vehicle tax", "87.00", dateInYear(today, 2, 28), 14, true);
            seedObligation(user, "Property tax", "240.00", dateInYear(today, 4, 30), 30, true);
            seedObligation(user, "Road vignette", "49.00", dateInYear(today, 6, 30), 14, true);
            seedObligation(user, "First quarterly estimated tax", "125.00", dateInYear(today, 3, 15), 7, true);
            seedObligation(user, "Second quarterly estimated tax", "125.00", dateInYear(today, 6, 15), 7, true);
            seedObligation(user, "Third quarterly estimated tax", "135.00", dateInYear(today, 9, 15), 7, false);
            seedObligation(user, "Fourth quarterly estimated tax", "135.00", dateInYear(today, 12, 15), 7, false);
            seedObligation(user, "Municipal waste fee", "68.50", dateInYear(today, 5, 20), 21, true);
            seedObligation(user, "Municipal utility tax", "92.40", dateInYear(today, 8, 20), 14, true);
            seedObligation(user, "Previous income tax installment", "310.00", dateInYear(today, 1, 31), 14, true);

            seedObligation(user, "Current month tax installment", "185.00",
                    firstMonthOverdue, 7, false);
            seedObligation(user, "Tax penalties and interest", "42.75",
                    secondMonthOverdue, 3, false);
            seedObligation(user, "Tax due today", "156.00", today, 14, false);
            seedObligation(user, "Upcoming tax payment", "220.00",
                    thisMonthUpcoming, 10, false);
            seedObligation(user, "End-of-month tax reserve", "95.00",
                    thisMonthLater, 7, false);
            seedObligation(user, "Monthly income tax advance", "175.00",
                    monthStart.plusDays(Math.min(4, monthEnd.getDayOfMonth() - 1)), 5, true);
            seedObligation(user, "Last year's income tax balance", "275.00",
                    today.minusDays(330), 14, true);
            seedObligation(user, "Freelance income tax installment", "420.00",
                    today.minusDays(95), 10, true);
            seedObligation(user, "Unpaid quarterly estimate", "385.00",
                    today.minusDays(32), 7, false);
            seedObligation(user, "Late filing fee", "35.00",
                    today.minusDays(18), 3, false);
            seedObligation(user, "Health insurance contribution", "112.50",
                    today.minusDays(4), 5, false);
            seedObligation(user, "Current quarter tax estimate", "465.00",
                    today.plusDays(12), 10, false);
            seedObligation(user, "Vehicle registration fee", "74.00",
                    today.plusDays(24), 7, false);
            seedObligation(user, "Property tax installment two", "240.00",
                    today.plusDays(48), 14, false);
            seedObligation(user, "Annual accountant fee", "180.00",
                    today.plusDays(76), 14, true);
            seedObligation(user, "Local business license", "95.00",
                    today.plusDays(110), 21, false);
            seedObligation(user, "Next year's tax prepayment", "520.00",
                    today.plusDays(185), 30, false);
            seedObligation(user, "Completed tax return payment", "198.75",
                    today.minusDays(210), 7, true);
        }
    }

    private LocalDate dateInYear(LocalDate today, int month, int day) {
        LocalDate yearDate = LocalDate.of(today.getYear(), month, 1);
        return yearDate.withDayOfMonth(Math.min(day, yearDate.lengthOfMonth()));
    }

    private LocalDate clampToMonth(LocalDate date, LocalDate monthStart, LocalDate monthEnd) {
        if (date.isBefore(monthStart)) {
            return monthStart;
        }
        if (date.isAfter(monthEnd)) {
            return monthEnd;
        }
        return date;
    }

    private void seedObligation(
            User user, String title, String amount, LocalDate dueDate, int reminderDaysBefore, boolean paid) {
        boolean alreadySeeded = taxObligationRepository.findByUserId(user.getId()).stream()
                .anyMatch(obligation -> obligation.getTitle().equalsIgnoreCase(title));
        if (alreadySeeded) {
            return;
        }

        TaxObligation obligation = new TaxObligation(
                null, user, title, new BigDecimal(amount), dueDate, paid, reminderDaysBefore);
        taxObligationRepository.save(obligation);
    }
}
