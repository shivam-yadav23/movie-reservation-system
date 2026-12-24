package com.project.movie_reservation_system.controller;

import com.project.movie_reservation_system.dto.ChangePasswordRequestDto;
import com.project.movie_reservation_system.dto.PagedApiResponseDto;
import com.project.movie_reservation_system.dto.UserResponseDto;
import com.project.movie_reservation_system.enums.Role;
import com.project.movie_reservation_system.security.CurrentUser;
import com.project.movie_reservation_system.security.SuperAdminOnly;
import com.project.movie_reservation_system.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/user/me")
    public ResponseEntity<UserResponseDto> currentUser(@AuthenticationPrincipal CurrentUser currentUser) {
        return ResponseEntity.ok(userService.getUser(currentUser.id()));
    }

    @PostMapping("/user/change-password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal CurrentUser currentUser,
                                               @Valid @RequestBody ChangePasswordRequestDto request) {
        userService.changePassword(currentUser.id(), request);
        return ResponseEntity.noContent().build();
    }

    @SuperAdminOnly
    @GetMapping("/all")
    public ResponseEntity<PagedApiResponseDto> getAllUsers(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(PagedApiResponseDto.from(userService.getAllUsers(page, size)));
    }

    @SuperAdminOnly
    @PostMapping("/user/promote/{username}")
    public ResponseEntity<UserResponseDto> promoteUserToAdmin(@PathVariable String username) {
        return ResponseEntity.ok(userService.changeRole(username, Role.ADMIN));
    }

    @SuperAdminOnly
    @PostMapping("/user/demote/{username}")
    public ResponseEntity<UserResponseDto> demoteAdminToUser(@PathVariable String username) {
        return ResponseEntity.ok(userService.changeRole(username, Role.USER));
    }

    @SuperAdminOnly
    @PostMapping("/user/disable/{username}")
    public ResponseEntity<UserResponseDto> disableUser(@PathVariable String username) {
        return ResponseEntity.ok(userService.setEnabled(username, false));
    }

    @SuperAdminOnly
    @PostMapping("/user/enable/{username}")
    public ResponseEntity<UserResponseDto> enableUser(@PathVariable String username) {
        return ResponseEntity.ok(userService.setEnabled(username, true));
    }
}
