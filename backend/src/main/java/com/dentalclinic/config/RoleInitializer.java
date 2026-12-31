package com.dentalclinic.config;

import com.dentalclinic.entity.Role;
import com.dentalclinic.repository.RoleRepository;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RoleInitializer implements CommandLineRunner {
    private final RoleRepository roles;

    @Override
    @Transactional
    public void run(String... args) {
        for (String name : List.of("ADMIN", "DOCTOR", "RECEPTIONIST")) {
            if (roles.findByRoleName(name).isEmpty()) roles.save(Role.builder().roleName(name).build());
        }
    }

    public RoleInitializer(RoleRepository roles) {
        this.roles = roles;
    }
}
