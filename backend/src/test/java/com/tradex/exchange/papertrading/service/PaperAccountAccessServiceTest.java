package com.tradex.exchange.papertrading.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.model.UserRole;
import com.tradex.exchange.user.model.UserStatus;
import com.tradex.exchange.user.repository.UserRepository;


class PaperAccountAccessServiceTest {

    private static final Long USER_ID = 1L;

    private UserRepository userRepository;

    private PaperAccountAccessService service;

    private User user;


    @BeforeEach
    void setUp() {

        userRepository = mock(UserRepository.class);

        service =
            new PaperAccountAccessService(userRepository);

        user = mock(User.class);

    }


    @Test
    void allowsActiveTrader() {

        when(userRepository.findById(USER_ID))
            .thenReturn(Optional.of(user));

        when(user.getRole())
            .thenReturn(UserRole.TRADER);

        when(user.getStatus())
            .thenReturn(UserStatus.ACTIVE);

        assertDoesNotThrow(() ->
            service.requireActiveTrader(USER_ID)
        );

    }


    @Test
    void rejectsSuspendedTrader() {

        when(userRepository.findById(USER_ID))
            .thenReturn(Optional.of(user));

        when(user.getRole())
            .thenReturn(UserRole.TRADER);

        when(user.getStatus())
            .thenReturn(UserStatus.SUSPENDED);

        assertThrows(
            ResponseStatusException.class,
            () -> service.requireActiveTrader(USER_ID)
        );

    }

}
