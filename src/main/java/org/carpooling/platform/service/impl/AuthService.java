package org.carpooling.platform.service.impl;

import lombok.RequiredArgsConstructor;
import org.carpooling.platform.dto.request.RegisterRequestDTO;
import org.carpooling.platform.dto.response.AuthResponseDTO;
import org.carpooling.platform.dto.response.UserResponseDTO;
import org.carpooling.platform.entity.Driver;
import org.carpooling.platform.entity.Passenger;
import org.carpooling.platform.entity.User;
import org.carpooling.platform.enums.UserRole;
import org.carpooling.platform.repository.DriverRepository;
import org.carpooling.platform.repository.PassengerRepository;
import org.carpooling.platform.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import io.jsonwebtoken.JwtException;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    private final PassengerRepository passengerRepository;
    private final DriverRepository driverRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    public UserResponseDTO register(RegisterRequestDTO request) {

        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists"
            );
        }

        String hashedPassword = passwordEncoder.encode(request.password());

        User user = new User();
        user.setLastName(request.lastName());
        user.setFirstName(request.firstName());
        user.setPhone(request.phone());
        user.setEmail(email);
        user.setPassword(hashedPassword);
        user.setRole(request.role());

        userRepository.save(user);

        if(request.role() == UserRole.PASSENGER){
            Passenger passenger = new Passenger();
            passenger.setUser(user);
            passengerRepository.save(passenger);
        }else{
            Driver driver = new Driver();
            if(request.licenseNumber().isEmpty()){
                driver.setLicenseNumber("C00000");
            }else {
                driver.setLicenseNumber(request.licenseNumber());
            }
            driver.setUser(user);
            driverRepository.save(driver);
        }

        return new UserResponseDTO(
                user.getId(),
                user.getEmail(),
                user.getRole()
        );
    }

    public AuthResponseDTO createTokens(UserDetails userDetails) {
        return new AuthResponseDTO(
                jwtService.generateAccessToken(userDetails),
                jwtService.generateRefreshToken(userDetails)
        );
    }

    public AuthResponseDTO refresh(String refreshToken) {
        try {
            String username = jwtService.extractUsername(refreshToken);
            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(username);

            if (!jwtService.isRefreshTokenValid(refreshToken, userDetails)) {
                throw invalidRefreshToken();
            }

            return createTokens(userDetails);
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException ex) {
            throw invalidRefreshToken();
        }
    }

    public void logout(String accessToken, String refreshToken) {
        try {
            String accessUsername = jwtService.extractUsername(accessToken);
            String refreshUsername = jwtService.extractUsername(refreshToken);

            if (!accessUsername.equals(refreshUsername)) {
                throw invalidRefreshToken();
            }

            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(accessUsername);

            if (!jwtService.isTokenValid(accessToken, userDetails)
                    || !jwtService.isRefreshTokenValid(refreshToken, userDetails)) {
                throw invalidRefreshToken();
            }

            jwtService.revoke(accessToken);
            jwtService.revoke(refreshToken);
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException ex) {
            throw invalidRefreshToken();
        }
    }

    private ResponseStatusException invalidRefreshToken() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid or expired refresh token"
        );
    }
}