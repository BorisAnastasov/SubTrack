package com.subtrack.controller;

import com.subtrack.constant.ApiConstants;
import com.subtrack.dto.request.AdminCreateUserRequest;
import com.subtrack.dto.response.AdminUserResponse;
import com.subtrack.security.CustomUserDetails;
import com.subtrack.service.AdminUserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDate;

@RestController
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasAuthority('ADMIN')")
public class AdminUserController {

    public static final int MAX_VALUE = 100;
    public static final int MIN_VALUE = 1;

    private final AdminUserService adminUserService;

    @GetMapping(ApiConstants.ADMIN_USERS)
    public ResponseEntity<Page<AdminUserResponse>> getUsers(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(MIN_VALUE) @Max(MAX_VALUE) int size,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(sortDirection, "createdAt"));
        return ResponseEntity.ok(adminUserService.getUsers(search, fromDate, toDate, pageable));
    }

    @PostMapping(ApiConstants.ADMIN_USERS)
    public ResponseEntity<AdminUserResponse> createUser(
            @Valid @RequestBody AdminCreateUserRequest request) {
        AdminUserResponse user = adminUserService.createUser(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path(ApiConstants.PATH_ID)
                .buildAndExpand(user.id())
                .toUri()).body(user);
    }

    @DeleteMapping(ApiConstants.ADMIN_USER_BY_ID)
    public ResponseEntity<Void> deleteUser(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        adminUserService.deleteUser(id, userDetails.getId());
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
