package com.swiftaid.config;

import com.swiftaid.model.Role;
import com.swiftaid.model.User;
import com.swiftaid.repository.RoleRepository;
import com.swiftaid.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(RoleRepository roleRepository, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        // Create roles if they don't exist
        if (roleRepository.findByName(Role.ERole.ADMIN).isEmpty()) {
            Role adminRole = new Role();
            adminRole.setName(Role.ERole.ADMIN);
            roleRepository.save(adminRole);
        }

        if (roleRepository.findByName(Role.ERole.RESPONDER).isEmpty()) {
            Role responderRole = new Role();
            responderRole.setName(Role.ERole.RESPONDER);
            roleRepository.save(responderRole);
        }

        if (roleRepository.findByName(Role.ERole.USER).isEmpty()) {
            Role userRole = new Role();
            userRole.setName(Role.ERole.USER);
            roleRepository.save(userRole);
        }

        // Create default admin user if it doesn't exist
        if (userRepository.findByEmail("admin@swiftaid.com").isEmpty()) {
            User admin = new User();
            admin.setFirstName("Admin");
            admin.setLastName("User");
            admin.setEmail("admin@swiftaid.com");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setRole(roleRepository.findByName(Role.ERole.ADMIN).orElseThrow());
            admin.setIsVerified(true);
            userRepository.save(admin);
            System.out.println("Default admin user created: admin@swiftaid.com / admin123");
        }
    }
}

