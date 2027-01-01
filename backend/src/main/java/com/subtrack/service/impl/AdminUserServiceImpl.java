package com.subtrack.service.impl;

import com.subtrack.constant.MessageConstants;
import com.subtrack.constant.RoleConstants;
import com.subtrack.dto.request.AdminCreateUserRequest;
import com.subtrack.dto.response.AdminUserResponse;
import com.subtrack.entity.Role;
import com.subtrack.entity.Subscription;
import com.subtrack.entity.User;
import com.subtrack.exception.role.RoleNotFoundException;
import com.subtrack.exception.user.LastAdminCannotBeDeletedException;
import com.subtrack.exception.user.EmailAlreadyTakenException;
import com.subtrack.exception.validation.DateRangeInvalidException;
import com.subtrack.exception.user.UserNotFoundException;
import com.subtrack.repository.CategoryRepository;
import com.subtrack.repository.EmailVerificationTokenRepository;
import com.subtrack.repository.PasswordResetTokenRepository;
import com.subtrack.repository.RefreshTokenRepository;
import com.subtrack.repository.RoleRepository;
import com.subtrack.repository.SubscriptionReminderRepository;
import com.subtrack.repository.SubscriptionRepository;
import com.subtrack.repository.SubscriptionStatusChangeRepository;
import com.subtrack.repository.TaxObligationRepository;
import com.subtrack.repository.UserRepository;
import com.subtrack.service.AdminUserService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionReminderRepository reminderRepository;
    private final SubscriptionStatusChangeRepository statusChangeRepository;
    private final TaxObligationRepository taxObligationRepository;
    private final CategoryRepository categoryRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final EmailVerificationTokenRepository verificationTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<AdminUserResponse> getUsers(String search, LocalDate fromDate, LocalDate toDate, Pageable pageable) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new DateRangeInvalidException("From date must be on or before to date");
        }
        String normalizedSearch = search == null ? "" : search.trim();
        LocalDateTime start = fromDate == null ? null : fromDate.atStartOfDay();
        LocalDateTime endExclusive = toDate == null ? null : toDate.plusDays(1).atStartOfDay();
        Specification<User> filters = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (!normalizedSearch.isEmpty()) {
                predicates.add(builder.like(
                        builder.lower(root.get("email")), "%" + normalizedSearch.toLowerCase(Locale.ROOT) + "%"));
            }
            if (start != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("createdAt"), start));
            }
            if (endExclusive != null) {
                predicates.add(builder.lessThan(root.get("createdAt"), endExclusive));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        Page<User> users = userRepository.findAll(filters, pageable);
        return users.map(this::toResponse);
    }

    @Override
    @Transactional
    public AdminUserResponse createUser(AdminCreateUserRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyTakenException(MessageConstants.ERROR_EMAIL_ALREADY_TAKEN);
        }

        Role userRole = roleRepository.findByName(RoleConstants.ROLE_USER)
                .orElseThrow(() -> new RoleNotFoundException(MessageConstants.ERROR_ROLE_NOT_FOUND));
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRoles(new HashSet<>(Set.of(userRole)));
        user.setVerified(true);
        user.setPreferredCurrency("EUR");
        return toResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public void deleteUser(Long userId, Long requestingUserId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with id " + userId));

        boolean isAdmin = user.getRoles().stream()
                .anyMatch(role -> RoleConstants.ROLE_ADMIN.equals(role.getName()));
        if (isAdmin && userRepository.countByRolesName(RoleConstants.ROLE_ADMIN) <= 1) {
            throw new LastAdminCannotBeDeletedException("The last admin account cannot be deleted");
        }

        List<Subscription> subscriptions = subscriptionRepository.findByUserId(userId);
        for (Subscription subscription : subscriptions) {
            reminderRepository.deleteAllBySubscriptionId(subscription.getId());
            statusChangeRepository.deleteAllBySubscriptionId(subscription.getId());
        }
        subscriptionRepository.deleteAll(subscriptions);
        taxObligationRepository.deleteByUserId(userId);
        categoryRepository.deleteByUserId(userId);
        refreshTokenRepository.deleteByUserId(userId);
        verificationTokenRepository.deleteByUserId(userId);
        passwordResetTokenRepository.deleteByUserId(userId);
        userRepository.delete(user);
    }

    private AdminUserResponse toResponse(User user) {
        List<String> roles = user.getRoles().stream().map(Role::getName).sorted().toList();
        return new AdminUserResponse(
                user.getId(),
                user.getEmail(),
                user.isPremium(),
                user.isVerified(),
                user.getCreatedAt(),
                roles
        );
    }
}
