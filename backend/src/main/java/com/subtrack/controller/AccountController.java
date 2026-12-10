package com.subtrack.controller;

import com.subtrack.constant.ApiConstants;
import com.subtrack.dto.request.UpdatePreferredCurrencyRequest;
import com.subtrack.dto.request.UpdateNightThemeRequest;
import com.subtrack.security.CustomUserDetails;
import com.subtrack.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PutMapping(ApiConstants.ACCOUNT_PREFERRED_CURRENCY)
    public ResponseEntity<String> updatePreferredCurrency(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdatePreferredCurrencyRequest request) {
        return ResponseEntity.ok(accountService.updatePreferredCurrency(userDetails.getId(), request.currency()));
    }

    @PutMapping(ApiConstants.ACCOUNT_PREFERRED_THEME)
    public ResponseEntity<String> updatePreferredColorMode(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateNightThemeRequest request) {
        return ResponseEntity.ok(accountService.updateNightThemeEnabled(
                userDetails.getId(), request.nightThemeEnabled()));
    }

}
