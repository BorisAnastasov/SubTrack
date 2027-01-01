package com.subtrack.security;

import com.subtrack.constant.RoleConstants;
import com.subtrack.entity.Role;
import com.subtrack.entity.User;
import com.subtrack.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomUserDetailsService userDetailsService;

    @Test
    void testLoadUserByUsernameSucceeds() {
        User user = new User();
        user.setId(42L);
        user.setEmail("person@example.com");
        user.setPasswordHash("encoded-password");
        user.setRoles(new HashSet<>(Set.of(new Role(1L, RoleConstants.ROLE_USER))));
        when(userRepository.findByEmailIgnoreCase("person@example.com"))
                .thenReturn(Optional.of(user));

        CustomUserDetails details = (CustomUserDetails)
                userDetailsService.loadUserByUsername("person@example.com");

        assertEquals(42L, details.getId());
        assertEquals("person@example.com", details.getUsername());
        assertEquals("encoded-password", details.getPassword());
        assertTrue(details.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals(RoleConstants.ROLE_USER)));
    }

    @Test
    void testLoadUserByUsernameNotFoundThrows() {
        when(userRepository.findByEmailIgnoreCase("missing@example.com"))
                .thenReturn(Optional.empty());

        UsernameNotFoundException exception = assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("missing@example.com"));

        assertEquals(
                "User not found with email: missing@example.com",
                exception.getMessage());
    }
}
