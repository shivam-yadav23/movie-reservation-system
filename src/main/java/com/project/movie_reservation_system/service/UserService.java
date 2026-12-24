package com.project.movie_reservation_system.service;

import com.project.movie_reservation_system.dto.ChangePasswordRequestDto;
import com.project.movie_reservation_system.dto.UserResponseDto;
import com.project.movie_reservation_system.entity.User;
import com.project.movie_reservation_system.enums.Role;
import com.project.movie_reservation_system.exception.InvalidCredentialsException;
import com.project.movie_reservation_system.exception.OperationNotAllowedException;
import com.project.movie_reservation_system.exception.UserNotFoundException;
import com.project.movie_reservation_system.repository.UserRepository;
import com.project.movie_reservation_system.security.SecurityAuditLogger;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.project.movie_reservation_system.constant.ExceptionMessages.CURRENT_PASSWORD_WRONG;
import static com.project.movie_reservation_system.constant.ExceptionMessages.SUPER_ADMIN_PROTECTED;
import static com.project.movie_reservation_system.constant.ExceptionMessages.USER_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;
    private final SecurityAuditLogger auditLogger;

    @Transactional(readOnly = true)
    public UserResponseDto getUser(long userId) {
        return userRepository.findById(userId).map(UserResponseDto::from).orElseThrow(UserService::notFound);
    }

    @Transactional(readOnly = true)
    public Page<UserResponseDto> getAllUsers(int page, int size) {
        return userRepository.findAll(PageRequest.of(page, size, Sort.by("id"))).map(UserResponseDto::from);
    }

    @Transactional
    public UserResponseDto changeRole(String username, Role role) {
        User user = findChangeable(username);
        user.setRole(role);
        auditLogger.log("ROLE_CHANGED_TO_" + role, user.getUsername());
        return UserResponseDto.from(user);
    }

    @Transactional
    public UserResponseDto setEnabled(String username, boolean enabled) {
        User user = findChangeable(username);
        user.setEnabled(enabled);
        if (!enabled) {
            tokenService.endAllSessions(user);
        }
        auditLogger.log(enabled ? "USER_ENABLED" : "USER_DISABLED", user.getUsername());
        return UserResponseDto.from(user);
    }

    @Transactional
    public void changePassword(long userId, ChangePasswordRequestDto request) {
        User user = userRepository.findById(userId).orElseThrow(UserService::notFound);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new InvalidCredentialsException(CURRENT_PASSWORD_WRONG, HttpStatus.BAD_REQUEST);
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        tokenService.endAllSessions(user);
        auditLogger.log("PASSWORD_CHANGED", user.getUsername());
    }

    private User findChangeable(String username) {
        User user = userRepository.findByUsernameIgnoreCase(username).orElseThrow(UserService::notFound);
        if (user.getRole() == Role.SUPER_ADMIN) {
            throw new OperationNotAllowedException(SUPER_ADMIN_PROTECTED, HttpStatus.CONFLICT);
        }
        return user;
    }

    private static UserNotFoundException notFound() {
        return new UserNotFoundException(USER_NOT_FOUND, HttpStatus.NOT_FOUND);
    }
}
