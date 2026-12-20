package com.gymapp.auth;

import com.gymapp.shared.domain.Email;
import com.gymapp.shared.error.InvalidDataException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
public class DevSeed implements ApplicationRunner {

    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;

    private final String name;

    private final String email;

    private final String password;

    public DevSeed(PasswordEncoder passwordEncoder,
                   UserRepository userRepository,
                   @Value("${app.seed.admin.name}") String name,
                   @Value("${app.seed.admin.email}") String email,
                   @Value("${app.seed.admin.password}") String password) {
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.name = name;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {

        boolean exist = userRepository.existsByEmail(new Email(email));

        if(exist) return;

        User user = User.invite(name, new Email(email), Role.ADMIN);
        user.definePassword(passwordEncoder.encode(password));
        userRepository.save(user);
    }
}
