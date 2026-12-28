package com.subtrack.constant;

public final class MessageConstants {

    private MessageConstants() { }

    public static final String VALIDATION_EMAIL_REQUIRED = "Email is required";
    public static final String VALIDATION_EMAIL_INVALID = "Invalid email format";
    public static final String VALIDATION_EMAIL_TOO_LONG
            = "Email must not exceed " + DbConstants.EMAIL_MAX_LENGTH + " characters";
    public static final String VALIDATION_PASSWORD_REQUIRED = "Password is required";
    public static final String VALIDATION_PASSWORD_LENGTH
            = "Password must be between " + DbConstants.PASSWORD_MIN_LENGTH + " and "
            + DbConstants.PASSWORD_MAX_LENGTH + " characters";
    public static final String VALIDATION_REFRESH_TOKEN_REQUIRED = "Refresh token is required";
    public static final String VALIDATION_NAME_REQUIRED = "Name is required";
    public static final String VALIDATION_SUBSCRIPTION_NAME_TOO_LONG
            = "Name must not exceed " + DbConstants.SUBSCRIPTION_NAME_MAX_LENGTH + " characters";
    public static final String VALIDATION_TAX_TITLE_TOO_LONG
            = "Title must not exceed " + DbConstants.TAX_TITLE_MAX_LENGTH + " characters";
    public static final String VALIDATION_CATEGORY_NAME_TOO_LONG
            = "Category name must not exceed " + DbConstants.CATEGORY_NAME_MAX_LENGTH + " characters";
    public static final String VALIDATION_CATEGORY_COLOR_INVALID = "Color must be a valid hex color";
    public static final String VALIDATION_PRICE_REQUIRED = "Price is required";
    public static final String VALIDATION_PRICE_POSITIVE = "Price must be greater than zero";
    public static final String VALIDATION_DECIMAL_FORMAT
            = "Value must have at most " + (DbConstants.DECIMAL_PRECISION - DbConstants.DECIMAL_SCALE)
            + " integer digits and " + DbConstants.DECIMAL_SCALE + " decimal places";
    public static final String VALIDATION_CURRENCY_REQUIRED = "Currency is required";
    public static final String VALIDATION_CURRENCY_FORMAT = "Currency must be a three-letter uppercase code";
    public static final String VALIDATION_BILLING_CYCLE_REQUIRED = "Billing cycle is required";
    public static final String VALIDATION_START_DATE_REQUIRED = "Start date is required";
    public static final String VALIDATION_NEXT_BILLING_DATE_REQUIRED = "Next billing date is required";
    public static final String VALIDATION_DUE_DATE_REQUIRED = "Due date is required";
    public static final String VALIDATION_REMINDER_DAYS_RANGE
            = "Reminder days must be between " + ValidationConstants.REMINDER_DAYS_BEFORE_MIN + " and "
            + ValidationConstants.REMINDER_DAYS_BEFORE_MAX;
    public static final String VALIDATION_TOKEN_LENGTH = "Token has an invalid length";
    public static final String VALIDATION_VERIFICATION_TOKEN_REQUIRED = "Verification token is required";
    public static final String VALIDATION_SEARCH_TERM_MAX_LENGTH
            = "Search term must be at most " + ValidationConstants.SEARCH_TERM_MAX_LENGTH + " characters";

    public static final String ERROR_EMAIL_ALREADY_TAKEN = "Email is already taken!";
    public static final String ERROR_EMAIL_NOT_VERIFIED = "Verify your email before signing in";
    public static final String ERROR_VERIFICATION_TOKEN_INVALID = "Verification link is invalid or already used";
    public static final String ERROR_VERIFICATION_TOKEN_EXPIRED = "Verification link has expired";
    public static final String ERROR_INVALID_CREDENTIALS = "Invalid email or password";
    public static final String ERROR_REFRESH_TOKEN_EXPIRED
            = "Refresh token was expired. Please make a new signin request";
    public static final String ERROR_REFRESH_TOKEN_NOT_FOUND = "Refresh token is not in database!";
    public static final String ERROR_RESET_PASSWORD_TOKEN_INVALID = "Reset password link is invalid or already used";
    public static final String ERROR_RESET_PASSWORD_TOKEN_EXPIRED = "Reset password link has expired";
    public static final String ERROR_USER_ALREADY_VERIFIED = "User is already verified";
    public static final String ERROR_USER_NOT_FOUND = "User not found with id: ";
    public static final String ERROR_USER_EMAIL_NOT_FOUND = "User not found with email: ";
    public static final String ERROR_ROLE_NOT_FOUND = "Default user role not found in database";
    public static final String ERROR_DATE_RANGE_INVALID = "fromDate must not be after toDate";
    public static final String ERROR_SUBSCRIPTION_UPCOMING_DAYS_INVALID = "Days must be 7, 30, or 90.";
    public static final String ERROR_UPCOMING_DAYS_RANGE_INVALID = "Days must be between 1 and 365.";
    public static final String VALIDATION_RESET_TOKEN_REQUIRED = "Reset token is required";


    public static final String ERROR_SUBSCRIPTION_NOT_FOUND = "Subscription not found with id: ";
    public static final String ERROR_CATEGORY_NOT_FOUND = "Category not found with id: ";
    public static final String ERROR_TAX_OBLIGATION_NOT_FOUND = "Tax obligation not found with id: ";

    public static final String SUCCESS_LOGOUT = "Logged out successfully";
}