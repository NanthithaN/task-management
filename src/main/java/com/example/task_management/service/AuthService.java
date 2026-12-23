
package com.example.task_management.service;

import com.example.task_management.dto.LoginRequest;
import com.example.task_management.dto.LoginResponse;
import com.example.task_management.model.User;
import com.example.task_management.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final String issuer;

    private static final Logger log =
            LoggerFactory.getLogger(AuthService.class);
    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtEncoder jwtEncoder,
            @Value("${jwt.issuer}") String issuer) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.issuer = issuer;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        // 1. Check whether user exists
        User user = userRepository.findByEmail(request.getEmail())
                .orElse(null);

        log.info("User found: {}", user != null);

        if (user == null) {
            throw new BadCredentialsException("Invalid email or password");
        }

        // 2. Check whether user is active
        log.info("User active: {}", user.isActive());

        if (!user.isActive()) {
            throw new BadCredentialsException("Invalid email or password");
        }

        // 3. Check password
        boolean passwordMatches = passwordEncoder.matches(
                request.getPassword(),
                user.getPassword()
        );

        log.info("Password matches: {}", passwordMatches);

        if (!passwordMatches) {
            throw new BadCredentialsException("Invalid email or password");
        }

        // Keep your existing JWT generation code below this point.

        // 4. Generate JWT claims
        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .expiresAt(now.plus(15, ChronoUnit.MINUTES))
                .subject(user.getUserId().toString())
                .build();

        // 5. Specify RS256 signing algorithm
        JwsHeader header = JwsHeader
                .with(SignatureAlgorithm.RS256)
                .build();

        // 6. Sign and generate JWT
        String token = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        // 7. Return response
        return new LoginResponse(
                token,
                "Bearer",
                900
        );
    }
}
