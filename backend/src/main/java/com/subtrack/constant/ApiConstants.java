package com.subtrack.constant;

public final class ApiConstants {
    private ApiConstants() { }

    public static final String API_BASE = "/api";

    // Resource base paths
    public static final String AUTH_BASE = API_BASE + "/auth";
    public static final String SUBSCRIPTIONS_BASE = API_BASE + "/subscriptions";
    public static final String TAX_OBLIGATIONS_BASE = API_BASE + "/tax-obligations";
    public static final String CATEGORIES_BASE = API_BASE + "/categories";
    public static final String CURRENCIES_BASE = API_BASE + "/currencies";
    public static final String SETTINGS_BASE = API_BASE + "/settings";
    public static final String TIPS_BASE = API_BASE + "/tips";
    public static final String ADMIN_USERS_BASE = API_BASE + "/admin/users";

    // Path variables
    public static final String PATH_ID = "/{id}";
    public static final String PATH_SUBSCRIPTION_STATUS = PATH_ID + "/status";
    public static final String PATH_TAX_OBLIGATION_PAID = PATH_ID + "/paid";

    // Authentication endpoints
    public static final String AUTH_REGISTER = AUTH_BASE + "/register";
    public static final String AUTH_VERIFY_EMAIL = AUTH_BASE + "/verify-email";
    public static final String AUTH_RESEND_VERIFICATION = AUTH_BASE + "/resend-verification";
    public static final String AUTH_FORGOT_PASSWORD = AUTH_BASE + "/forgot-password";
    public static final String AUTH_RESET_PASSWORD = AUTH_BASE + "/reset-password";
    public static final String AUTH_LOGIN = AUTH_BASE + "/login";
    public static final String AUTH_REFRESH = AUTH_BASE + "/refresh";
    public static final String AUTH_LOGOUT = AUTH_BASE + "/logout";

    // Settings preferences
    public static final String SETTINGS = SETTINGS_BASE;
    public static final String SETTINGS_PREFERRED_CURRENCY = SETTINGS_BASE + "/preferred-currency";
    public static final String SETTINGS_PREFERRED_THEME = SETTINGS_BASE + "/preferred-theme";

    // Admin user management
    public static final String ADMIN_USERS = ADMIN_USERS_BASE;
    public static final String ADMIN_USER_BY_ID = ADMIN_USERS_BASE + PATH_ID;

    // Subscription endpoints
    public static final String SUBSCRIPTIONS_CREATE = SUBSCRIPTIONS_BASE + "/create";
    public static final String SUBSCRIPTIONS_QUERY = SUBSCRIPTIONS_BASE + "/query";
    public static final String SUBSCRIPTIONS_UPCOMING = SUBSCRIPTIONS_BASE + "/upcoming";
    public static final String SUBSCRIPTIONS_SUMMARY = SUBSCRIPTIONS_BASE + "/summary";
    public static final String SUBSCRIPTIONS_EXPORT = SUBSCRIPTIONS_BASE + "/export";
    public static final String SUBSCRIPTION_EDIT = SUBSCRIPTIONS_BASE + "/edit" + PATH_ID;
    public static final String SUBSCRIPTION_DELETE = SUBSCRIPTIONS_BASE + PATH_ID;
    public static final String SUBSCRIPTION_STATUS = SUBSCRIPTIONS_BASE + PATH_SUBSCRIPTION_STATUS;
    public static final String SUBSCRIPTIONS_OPTIONS = SUBSCRIPTIONS_BASE + "/options";

    // Tax obligation endpoints
    public static final String TAX_OBLIGATIONS_CREATE = TAX_OBLIGATIONS_BASE + "/create";
    public static final String TAX_OBLIGATIONS_QUERY = TAX_OBLIGATIONS_BASE + "/query";
    public static final String TAX_OBLIGATIONS_UPCOMING = TAX_OBLIGATIONS_BASE + "/upcoming";
    public static final String TAX_OBLIGATIONS_SUMMARY = TAX_OBLIGATIONS_BASE + "/summary";
    public static final String TAX_OBLIGATIONS_EXPORT = TAX_OBLIGATIONS_BASE + "/export";
    public static final String TAX_OBLIGATION_EDIT = TAX_OBLIGATIONS_BASE + PATH_ID;
    public static final String TAX_OBLIGATION_PAID = TAX_OBLIGATIONS_BASE + PATH_TAX_OBLIGATION_PAID;
    public static final String TAX_OBLIGATION_DELETE = TAX_OBLIGATIONS_BASE + PATH_ID;

    // Tips endpoints
    public static final String TIPS = TIPS_BASE;

    // Category endpoints
    public static final String CATEGORIES = CATEGORIES_BASE;
    public static final String CATEGORY_BY_ID = CATEGORIES_BASE + PATH_ID;

    // Currency endpoints
    public static final String CURRENCY_RATES = CURRENCIES_BASE + "/rates";
    public static final String CURRENCY_CONVERT = CURRENCIES_BASE + "/convert";
}
