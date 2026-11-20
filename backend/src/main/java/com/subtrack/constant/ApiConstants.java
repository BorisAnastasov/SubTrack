package com.subtrack.constant;

public final class ApiConstants {
    private ApiConstants() { }

    public static final String API_BASE = "/api";

    // Resource base paths
    public static final String AUTH_BASE = API_BASE + "/auth";
    public static final String SUBSCRIPTIONS_BASE = API_BASE + "/subscriptions";
    public static final String CATEGORIES_BASE = API_BASE + "/categories";
    public static final String CURRENCIES_BASE = API_BASE + "/currencies";

    // Path variables
    public static final String PATH_ID = "/{id}";
    public static final String PATH_SUBSCRIPTION_STATUS = PATH_ID + "/status";

    // Authentication endpoints
    public static final String AUTH_REGISTER = AUTH_BASE + "/register";
    public static final String AUTH_VERIFY_EMAIL = AUTH_BASE + "/verify-email";
    public static final String AUTH_RESEND_VERIFICATION = AUTH_BASE + "/resend-verification";
    public static final String AUTH_FORGOT_PASSWORD = AUTH_BASE + "/forgot-password";
    public static final String AUTH_RESET_PASSWORD = AUTH_BASE + "/reset-password";
    public static final String AUTH_LOGIN = AUTH_BASE + "/login";
    public static final String AUTH_REFRESH = AUTH_BASE + "/refresh";
    public static final String AUTH_LOGOUT = AUTH_BASE + "/logout";

    // Subscription endpoints
    public static final String SUBSCRIPTIONS = SUBSCRIPTIONS_BASE;
    public static final String SUBSCRIPTIONS_UPCOMING = SUBSCRIPTIONS_BASE + "/upcoming";
    public static final String SUBSCRIPTIONS_SUMMARY = SUBSCRIPTIONS_BASE + "/summary";
    public static final String SUBSCRIPTIONS_EXPORT = SUBSCRIPTIONS_BASE + "/export";
    public static final String SUBSCRIPTION_BY_ID = SUBSCRIPTIONS_BASE + PATH_ID;
    public static final String SUBSCRIPTION_STATUS = SUBSCRIPTIONS_BASE + PATH_SUBSCRIPTION_STATUS;
    public static final String SUBSCRIPTIONS_OPTIONS = SUBSCRIPTIONS_BASE + "/options";

    // Category endpoints
    public static final String CATEGORIES = CATEGORIES_BASE;
    public static final String CATEGORY_BY_ID = CATEGORIES_BASE + PATH_ID;

    // Currency endpoints
    public static final String CURRENCY_RATES = CURRENCIES_BASE + "/rates";
    public static final String CURRENCY_CONVERT = CURRENCIES_BASE + "/convert";
}
