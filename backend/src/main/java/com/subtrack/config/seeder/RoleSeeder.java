package com.subtrack.config.seeder;

import com.subtrack.constant.RoleConstants;
import com.subtrack.entity.Role;
import com.subtrack.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class RoleSeeder {

    private final RoleRepository roleRepository;

    public Map<String, Role> seed() {
        return Map.of(
                RoleConstants.ROLE_USER, seedRole(RoleConstants.ROLE_USER),
                RoleConstants.ROLE_ADMIN, seedRole(RoleConstants.ROLE_ADMIN));
    }

    private Role seedRole(String roleName) {
        return roleRepository.findByName(roleName)
                .orElseGet(() -> {
                    log.info("Seeding role: {}", roleName);
                    return roleRepository.save(new Role(null, roleName));
                });
    }
}
