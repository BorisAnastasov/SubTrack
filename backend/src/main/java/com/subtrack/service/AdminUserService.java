package com.subtrack.service;

import com.subtrack.dto.request.AdminCreateUserRequest;
import com.subtrack.dto.response.AdminUserResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

public interface AdminUserService {
    Page<AdminUserResponse> getUsers(String search, LocalDate fromDate, LocalDate toDate, Pageable pageable);

    AdminUserResponse createUser(AdminCreateUserRequest request);

    void deleteUser(Long userId, Long requestingUserId);
}
