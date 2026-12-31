package com.subtrack.service.impl;

import com.subtrack.dto.response.TipResponse;
import com.subtrack.service.TipsService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TipsServiceImpl implements TipsService {

    private static final List<TipResponse> TIPS = List.of(
            new TipResponse(
                    "plan-ahead",
                    "calendar",
                    "PLAN AHEAD",
                    "Keep an eye on dates",
                    "Add important due dates to your calendar and give yourself a reminder "
                            + "well before they arrive."),
            new TipResponse(
                    "save-gradually",
                    "savings",
                    "MAKE IT MANAGEABLE",
                    "Set money aside gradually",
                    "If you expect a payment, setting aside a little at a time can make the due date "
                            + "feel less stressful."),
            new TipResponse(
                    "keep-records",
                    "records",
                    "STAY ORGANIZED",
                    "Keep useful records",
                    "Store receipts and confirmations somewhere easy to find, and note what each payment relates to."),
            new TipResponse(
                    "review-obligations",
                    "calendar",
                    "CHECK IN REGULARLY",
                    "Review your obligations",
                    "A quick monthly review can help you catch changed amounts, new notices, or dates "
                            + "that need updating."),
            new TipResponse(
                    "plan-irregular-payments",
                    "savings",
                    "BUILD A BUFFER",
                    "Plan for irregular payments",
                    "If your income varies, consider setting a reminder to review your savings plan "
                            + "as your circumstances change."),
            new TipResponse(
                    "save-payment-proof",
                    "records",
                    "KEEP A PAPER TRAIL",
                    "Save proof of payment",
                    "After paying, keep the confirmation or reference number with your records so it is "
                            + "easy to find later.")
    );

    @Override
    public List<TipResponse> getTips() {
        return TIPS;
    }
}
