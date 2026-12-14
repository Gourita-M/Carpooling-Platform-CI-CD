package org.carpooling.platform.service.impl;

import org.carpooling.platform.dto.request.RegisterRequestDTO;
import org.carpooling.platform.dto.response.UserResponseDTO;
import org.carpooling.platform.entity.Passenger;
import org.carpooling.platform.entity.User;
import org.carpooling.platform.enums.UserRole;
import org.carpooling.platform.repository.DriverRepository;
import org.carpooling.platform.repository.PassengerRepository;
import org.carpooling.platform.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock
    private PassengerRepository passengerRepository;
    @Mock
    private DriverRepository driverRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private CustomUserDetailsService userDetailsService;

    @InjectMocks
    private AuthService authService;

    @Test
    void ShouldRegisterUser(){
        RegisterRequestDTO request = new RegisterRequestDTO(
                "Doe",
                "Jane",
                "0612345678",
                "  Jane.Doe@example.com  ",
                "password123",
                UserRole.PASSENGER,
                null
        );

        when(userRepository.existsByEmail("jane.doe@example.com"))
                .thenReturn(false);
        when(passwordEncoder.encode("password123"))
                .thenReturn("hashed-password");
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User user = invocation.getArgument(0);
                    user.setId(42L);
                    return user;
                });
        when(passengerRepository.save(any(Passenger.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponseDTO result = authService.register(request);

        assertThat(result.id()).isEqualTo(42L);
        assertThat(result.email()).isEqualTo("jane.doe@example.com");
        assertThat(result.role()).isEqualTo(UserRole.PASSENGER);

        verify(userRepository).save(argThat(user ->
                user.getLastName().equals("Doe")
                        && user.getFirstName().equals("Jane")
                        && user.getPhone().equals("0612345678")
                        && user.getEmail().equals("jane.doe@example.com")
                        && user.getPassword().equals("hashed-password")
                        && user.getRole() == UserRole.PASSENGER
        ));
        verify(passengerRepository).save(argThat(passenger ->
                passenger.getUser() != null
                        && passenger.getUser().getId().equals(42L)
        ));
        verifyNoInteractions(driverRepository);
    }

    @Test
    void ShouldRefreshTokensWithValidRefreshToken() {
        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("jane.doe@example.com")
                .password("hashed-password")
                .roles("PASSENGER")
                .build();

        when(jwtService.extractUsername("refresh-token"))
                .thenReturn("jane.doe@example.com");
        when(userDetailsService.loadUserByUsername("jane.doe@example.com"))
                .thenReturn(userDetails);
        when(jwtService.isRefreshTokenValid("refresh-token", userDetails))
                .thenReturn(true);
        when(jwtService.generateAccessToken(userDetails))
                .thenReturn("new-access-token");
        when(jwtService.generateRefreshToken(userDetails))
                .thenReturn("new-refresh-token");

        var result = authService.refresh("refresh-token");

        assertThat(result.accessToken()).isEqualTo("new-access-token");
        assertThat(result.refreshToken()).isEqualTo("new-refresh-token");
    }

    @Test
    void ShouldRejectInvalidRefreshToken() {
        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("jane.doe@example.com")
                .password("hashed-password")
                .roles("PASSENGER")
                .build();

        when(jwtService.extractUsername("invalid-token"))
                .thenReturn("jane.doe@example.com");
        when(userDetailsService.loadUserByUsername("jane.doe@example.com"))
                .thenReturn(userDetails);
        when(jwtService.isRefreshTokenValid("invalid-token", userDetails))
                .thenReturn(false);

        assertThatThrownBy(() -> authService.refresh("invalid-token"))
                .isInstanceOfSatisfying(ResponseStatusException.class, exception -> {
                    assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(exception.getReason()).isEqualTo("Invalid or expired refresh token");
                });
    }

    @Test
    void ShouldRevokeAccessAndRefreshTokensOnLogout() {
        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("jane.doe@example.com")
                .password("hashed-password")
                .roles("PASSENGER")
                .build();

        when(jwtService.extractUsername("access-token"))
                .thenReturn("jane.doe@example.com");
        when(jwtService.extractUsername("refresh-token"))
                .thenReturn("jane.doe@example.com");
        when(userDetailsService.loadUserByUsername("jane.doe@example.com"))
                .thenReturn(userDetails);
        when(jwtService.isTokenValid("access-token", userDetails))
                .thenReturn(true);
        when(jwtService.isRefreshTokenValid("refresh-token", userDetails))
                .thenReturn(true);

        authService.logout("access-token", "refresh-token");

        verify(jwtService).revoke("access-token");
        verify(jwtService).revoke("refresh-token");
    }

    @Test
    void ShouldRejectLogoutWhenTokensBelongToDifferentUsers() {
        when(jwtService.extractUsername("access-token"))
                .thenReturn("one@example.com");
        when(jwtService.extractUsername("refresh-token"))
                .thenReturn("two@example.com");

        assertThatThrownBy(() -> authService.logout("access-token", "refresh-token"))
                .isInstanceOfSatisfying(ResponseStatusException.class, exception ->
                        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED)
                );

        verify(jwtService, never()).revoke(any());
    }
}
