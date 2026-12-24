package com.project.movie_reservation_system.service;

import com.project.movie_reservation_system.dto.AuthRequestDto;
import com.project.movie_reservation_system.dto.AuthResponseDto;
import com.project.movie_reservation_system.dto.SignupRequestDto;
import com.project.movie_reservation_system.entity.User;
import com.project.movie_reservation_system.enums.Role;
import com.project.movie_reservation_system.exception.InvalidCredentialsException;
import com.project.movie_reservation_system.exception.UserExistsException;
import com.project.movie_reservation_system.repository.UserRepository;
import com.project.movie_reservation_system.security.SecurityAuditLogger;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.project.movie_reservation_system.constant.ExceptionMessages.INVALID_CREDENTIALS;
import static com.project.movie_reservation_system.constant.ExceptionMessages.USER_EXISTS;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final TokenService tokenService;
    private final LoginAttemptService loginAttemptService;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;
    private final SecurityAuditLogger auditLogger;

    @Transactional
    public AuthResponseDto signupUser(SignupRequestDto request) {
        if (userRepository.existsByUsernameIgnoreCase(request.username())
                || userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new UserExistsException(USER_EXISTS, HttpStatus.CONFLICT);
        }
        User user = userRepository.saveAndFlush(User.builder()
                .username(request.username())
                .firstName(request.firstName())
                .lastName(request.lastName())
                .password(passwordEncoder.encode(request.password()))
                .email(request.email())
                .role(Role.USER)
                .build());
        auditLogger.log("SIGNUP", user.getUsername());
        return tokenService.issueTokens(user);
    }

    public AuthResponseDto login(AuthRequestDto request) {
        try {
            authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
        } catch (BadCredentialsException exception) {
            loginAttemptService.recordFailure(request.username());
            throw loginFailed("LOGIN_FAILED", request.username());
        } catch (AccountStatusException exception) {
            throw loginFailed("LOGIN_BLOCKED", request.username());
        }
        User user = userRepository.findByUsernameIgnoreCase(request.username())
                .orElseThrow(() -> loginFailed("LOGIN_FAILED", request.username()));
        loginAttemptService.recordSuccess(user.getId());
        auditLogger.log("LOGIN", user.getUsername());
        return tokenService.issueTokens(user);
    }

    private InvalidCredentialsException loginFailed(String event, String username) {
        auditLogger.log(event, username);
        return new InvalidCredentialsException(INVALID_CREDENTIALS, HttpStatus.UNAUTHORIZED);
    }
}
