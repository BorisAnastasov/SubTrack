package com.subtrack.service.impl;

import com.subtrack.constant.RoleConstants;
import com.subtrack.dto.request.AdminCreateUserRequest;
import com.subtrack.entity.Role;
import com.subtrack.entity.Subscription;
import com.subtrack.entity.User;
import com.subtrack.exception.role.RoleNotFoundException;
import com.subtrack.exception.user.EmailAlreadyTakenException;
import com.subtrack.exception.user.LastAdminCannotBeDeletedException;
import com.subtrack.exception.user.UserNotFoundException;
import com.subtrack.exception.validation.DateRangeInvalidException;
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
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private SubscriptionRepository subscriptionRepository;
    @Mock
    private SubscriptionReminderRepository reminderRepository;
    @Mock
    private SubscriptionStatusChangeRepository statusChangeRepository;
    @Mock
    private TaxObligationRepository taxObligationRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private EmailVerificationTokenRepository verificationTokenRepository;
    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @InjectMocks
    private AdminUserServiceImpl adminUserService;

    @Test
    void testGetUsersSucceeds() {
        var pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));
        LocalDate fromDate = LocalDate.of(2026, 1, 10);
        LocalDate toDate = LocalDate.of(2026, 1, 20);
        when(userRepository.findAll(
                org.mockito.ArgumentMatchers.<Specification<User>>any(), eq(pageable)))
                .thenReturn(Page.empty(pageable));

        adminUserService.getUsers(null, fromDate, toDate, pageable);

        verify(userRepository).findAll(
                org.mockito.ArgumentMatchers.<Specification<User>>any(), eq(pageable));
    }

    @Test
    void testGetUsersAppliesSearchAndBothDateBounds() {
        var pageable = PageRequest.of(0, 10);
        LocalDate fromDate = LocalDate.of(2026, 1, 10);
        LocalDate toDate = LocalDate.of(2026, 1, 20);
        when(userRepository.findAll(
                org.mockito.ArgumentMatchers.<Specification<User>>any(), eq(pageable)))
                .thenReturn(Page.empty(pageable));
        adminUserService.getUsers(" Person@Example.com ", fromDate, toDate, pageable);

        ArgumentCaptor<Specification<User>> specificationCaptor = ArgumentCaptor.forClass(Specification.class);
        verify(userRepository).findAll(specificationCaptor.capture(), eq(pageable));

        Root<User> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder builder = mock(CriteriaBuilder.class);
        Path<String> emailPath = mock(Path.class);
        Path<LocalDateTime> createdAtPath = mock(Path.class);
        Expression<String> loweredEmail = mock(Expression.class);
        Predicate predicate = mock(Predicate.class);
        when(root.<String>get("email")).thenReturn(emailPath);
        when(root.<LocalDateTime>get("createdAt")).thenReturn(createdAtPath);
        when(builder.lower(emailPath)).thenReturn(loweredEmail);
        when(builder.like(loweredEmail, "%person@example.com%")).thenReturn(predicate);
        when(builder.greaterThanOrEqualTo(createdAtPath, fromDate.atStartOfDay())).thenReturn(predicate);
        when(builder.lessThan(createdAtPath, toDate.plusDays(1).atStartOfDay())).thenReturn(predicate);
        when(builder.and(any(Predicate[].class))).thenReturn(predicate);

        assertEquals(predicate, specificationCaptor.getValue().toPredicate(root, query, builder));

        verify(builder).like(loweredEmail, "%person@example.com%");
        verify(builder).greaterThanOrEqualTo(createdAtPath, fromDate.atStartOfDay());
        verify(builder).lessThan(createdAtPath, toDate.plusDays(1).atStartOfDay());
    }

    @Test
    void testGetUsersWithoutFiltersBuildsEmptyPredicateSet() {
        var pageable = PageRequest.of(0, 10);
        when(userRepository.findAll(
                org.mockito.ArgumentMatchers.<Specification<User>>any(), eq(pageable)))
                .thenReturn(Page.empty(pageable));
        adminUserService.getUsers("  ", null, null, pageable);

        ArgumentCaptor<Specification<User>> specificationCaptor = ArgumentCaptor.forClass(Specification.class);
        verify(userRepository).findAll(specificationCaptor.capture(), eq(pageable));
        CriteriaBuilder builder = mock(CriteriaBuilder.class);
        Predicate predicate = mock(Predicate.class);
        when(builder.and(any(Predicate[].class))).thenReturn(predicate);

        assertEquals(predicate, specificationCaptor.getValue().toPredicate(
                mock(Root.class), mock(CriteriaQuery.class), builder));

        verify(builder).and(any(Predicate[].class));
    }

    @Test
    void testGetUsersReversedDateRangeThrows() {
        var pageable = PageRequest.of(0, 10);

        assertThrows(DateRangeInvalidException.class, () -> adminUserService.getUsers(
                "", LocalDate.of(2026, 1, 20), LocalDate.of(2026, 1, 10), pageable));

        verify(userRepository, never()).findAll(
                org.mockito.ArgumentMatchers.<Specification<User>>any(),
                org.mockito.ArgumentMatchers.any(org.springframework.data.domain.Pageable.class));
    }

    @Test
    void testCreateUserSucceeds() {
        Role userRole = new Role(1L, RoleConstants.ROLE_USER);
        when(userRepository.existsByEmailIgnoreCase("person@example.com")).thenReturn(false);
        when(roleRepository.findByName(RoleConstants.ROLE_USER)).thenReturn(Optional.of(userRole));
        when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User savedUser = invocation.getArgument(0);
            savedUser.setId(5L);
            return savedUser;
        });

        var response = adminUserService.createUser(
                new AdminCreateUserRequest(" Person@Example.com ", "password123"));

        assertEquals(5L, response.id());
        assertEquals("person@example.com", response.email());
        assertTrue(response.verified());
        assertEquals(List.of(RoleConstants.ROLE_USER), response.roles());
        verify(passwordEncoder).encode("password123");
    }

    @Test
    void testCreateUserAlreadyExistsThrows() {
        when(userRepository.existsByEmailIgnoreCase("person@example.com")).thenReturn(true);

        assertThrows(EmailAlreadyTakenException.class, () -> adminUserService.createUser(
                new AdminCreateUserRequest(" Person@Example.com ", "password123")));

        verify(roleRepository, never()).findByName(RoleConstants.ROLE_USER);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void testCreateUserRoleMissingThrows() {
        when(userRepository.existsByEmailIgnoreCase("person@example.com")).thenReturn(false);
        when(roleRepository.findByName(RoleConstants.ROLE_USER)).thenReturn(Optional.empty());

        assertThrows(RoleNotFoundException.class, () -> adminUserService.createUser(
                new AdminCreateUserRequest("person@example.com", "password123")));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void testDeleteUserSucceeds() {
        User user = new User();
        user.setId(5L);
        user.setRoles(new HashSet<>());
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(subscriptionRepository.findByUserId(5L)).thenReturn(List.of());

        adminUserService.deleteUser(5L, 10L);

        verify(subscriptionRepository).deleteAll(List.of());
        verify(taxObligationRepository).deleteByUserId(5L);
        verify(categoryRepository).deleteByUserId(5L);
        verify(refreshTokenRepository).deleteByUserId(5L);
        verify(verificationTokenRepository).deleteByUserId(5L);
        verify(passwordResetTokenRepository).deleteByUserId(5L);
        verify(userRepository).delete(user);
    }

    @Test
    void testDeleteUserNotFoundThrows() {
        when(userRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> adminUserService.deleteUser(5L, 10L));

        verify(subscriptionRepository, never()).findByUserId(5L);
    }

    @Test
    void testDeleteUserLastAdminThrows() {
        User admin = new User();
        admin.setId(5L);
        admin.setRoles(Set.of(new Role(1L, RoleConstants.ROLE_ADMIN)));
        when(userRepository.findById(5L)).thenReturn(Optional.of(admin));
        when(userRepository.countByRolesName(RoleConstants.ROLE_ADMIN)).thenReturn(1L);

        assertThrows(LastAdminCannotBeDeletedException.class, () -> adminUserService.deleteUser(5L, 5L));
        assertThrows(LastAdminCannotBeDeletedException.class, () -> adminUserService.deleteUser(5L, 10L));
        verify(subscriptionRepository, never()).deleteByUserId(anyLong());
        verify(userRepository, never()).delete(any(User.class));
    }

    @Test
    void testDeleteUserWithSubscriptionsAndRemainingAdminSucceeds() {
        User admin = new User();
        admin.setId(5L);
        admin.setRoles(Set.of(new Role(1L, RoleConstants.ROLE_ADMIN)));
        Subscription subscription = new Subscription();
        subscription.setId(12L);
        when(userRepository.findById(5L)).thenReturn(Optional.of(admin));
        when(userRepository.countByRolesName(RoleConstants.ROLE_ADMIN)).thenReturn(2L);
        when(subscriptionRepository.findByUserId(5L)).thenReturn(List.of(subscription));

        adminUserService.deleteUser(5L, 10L);

        verify(reminderRepository).deleteAllBySubscriptionId(12L);
        verify(statusChangeRepository).deleteAllBySubscriptionId(12L);
        verify(subscriptionRepository).deleteAll(List.of(subscription));
        verify(userRepository).delete(admin);
    }
}
