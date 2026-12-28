package com.soa.auth.config;

import com.soa.auth.entity.AppUser;
import com.soa.auth.repository.AppUserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner seedDefaultUsers(AppUserRepository repository, PasswordEncoder encoder) {
        return args -> {
            if (!repository.existsByUsername("admin")) {
                repository.save(new AppUser("admin", encoder.encode("123456")));
            }
            if (!repository.existsByUsername("customer")) {
                repository.save(new AppUser("customer", encoder.encode("123456")));
            }
        };
    }
}
