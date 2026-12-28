package com.subtrack.constant;

public final class ValidationConstants {

    private ValidationConstants() { }

    public static final int SEARCH_TERM_MAX_LENGTH = 100;

    public static final String CURRENCY_REGEX = "[A-Z]{3}";
    public static final String MIN_SUBSCRIPTION_PRICE = "0.01";

    //subscription
    public static final int UPCOMING_SUBSCRIPTIONS_DAYS_MIN = 1;
    public static final int UPCOMING_SUBSCRIPTIONS_DAYS_MAX = 365;

    public static final int REMINDER_DAYS_BEFORE_MIN = 0;
    public static final int REMINDER_DAYS_BEFORE_MAX = 365;
    public static final int SAFE_TOKEN_LENGTH = 43;
}
