package com.tradex.exchange.auth.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.auth.dto.AuthResponse;
import com.tradex.exchange.auth.dto.LoginRequest;
import com.tradex.exchange.auth.dto.RegisterRequest;

import com.tradex.exchange.security.JwtService;
import com.tradex.exchange.security.CustomUserDetailsService;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.model.UserRole;
import com.tradex.exchange.user.model.UserStatus;
import com.tradex.exchange.user.repository.UserRepository;
import com.tradex.exchange.wallet.service.WalletService;

@Service
public class AuthService {

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    private final JwtService jwtService;

    private final AuthenticationManager authenticationManager;

    private final CustomUserDetailsService userDetailsService;

    private final WalletService walletService;

    public AuthService(
    UserRepository userRepository,
    PasswordEncoder passwordEncoder,
    JwtService jwtService,
    AuthenticationManager authenticationManager,
    CustomUserDetailsService userDetailsService,
    WalletService walletService
) {

    this.userRepository = userRepository;

    this.passwordEncoder = passwordEncoder;

    this.jwtService = jwtService;

    this.authenticationManager = authenticationManager;

    this.userDetailsService = userDetailsService;

    this.walletService = walletService;
}

    // Register user
    @Transactional
    public AuthResponse register(RegisterRequest request) {

        String email = normalizeEmail(request.email());

        validatePassword(request.password());

        if (userRepository.existsByEmail(email)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Email already registered"
            );
        }

        User user = new User();

        user.setFullName(request.fullName().trim());
        user.setEmail(email);

        user.setPasswordHash(
            passwordEncoder.encode(request.password())
        );

        user.setRole(UserRole.TRADER);
        user.setStatus(UserStatus.ACTIVE);

        User savedUser;

        try {

            savedUser = userRepository.saveAndFlush(user);

        } catch (DataIntegrityViolationException exception) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Unable to register user due to a data conflict"
            );
        }

        // Automatically create wallet for new trader
        walletService.createWallet(savedUser.getId());
        
        UserDetails userDetails =
            userDetailsService.loadUserByUsername(email);

        String token = jwtService.generateToken(userDetails);

        return buildAuthResponse(savedUser, token);
    }

    // Login user
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {

        String email = normalizeEmail(request.email());

        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid email or password"
            );
        }

        Authentication authentication;

        try {

            authentication = authenticationManager.authenticate(

                new UsernamePasswordAuthenticationToken(
                    email,
                    request.password()
                )
            );

        } catch (AuthenticationException exception) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid email or password"
            );
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid email or password"
                    )
                );

        if (user.getStatus() != UserStatus.ACTIVE) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid email or password"
            );
        }

        UserDetails userDetails =
            (UserDetails) authentication.getPrincipal();

        String token = jwtService.generateToken(userDetails);

        return buildAuthResponse(user, token);
    }

    private AuthResponse buildAuthResponse(
        User user,
        String token
    ) {

        return new AuthResponse(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole(),
            token,
            "Bearer",
            jwtService.getExpiration() / 1000
        );
    }

    private String normalizeEmail(String email) {

        return email.trim()
                .toLowerCase(Locale.ROOT);
    }

    private void validatePassword(String password) {

        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Password exceeds BCrypt's 72-byte limit"
            );
        }
    }
}