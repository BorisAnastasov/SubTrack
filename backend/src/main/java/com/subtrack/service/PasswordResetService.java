package com.subtrack.service;

import com.subtrack.dto.request.ForgotPasswordRequest;
import com.subtrack.dto.request.ResetPasswordRequest;

public interface PasswordResetService {
    void forgotPassword(ForgotPasswordRequest request);

    void resetPassword(ResetPasswordRequest request);
}
