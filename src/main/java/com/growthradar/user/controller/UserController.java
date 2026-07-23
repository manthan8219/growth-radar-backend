package com.growthradar.user.controller;

import com.growthradar.common.dto.ApiResponse;
import com.growthradar.common.exception.GrowthRadarException;
import com.growthradar.security.JwtUtil;
import com.growthradar.user.application.UserService;
import com.growthradar.user.dto.ChangePasswordRequest;
import com.growthradar.user.dto.UpdateProfileRequest;
import com.growthradar.user.dto.UserProfileResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * User profile endpoints. All routes require a valid JWT in the Authorization header
 * (Bearer token). The JWT is parsed here directly since the auth enforcement filter
 * is deferred — no SecurityContext principal is available.
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;
    private final JwtUtil jwtUtil;

    public UserController(UserService userService, JwtUtil jwtUtil) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping("/me")
    public ApiResponse<UserProfileResponse> getProfile(
            @RequestHeader("Authorization") String authHeader) {
        UUID userId = extractUserId(authHeader);
        return ApiResponse.success(userService.getProfile(userId));
    }

    @PutMapping("/me")
    public ApiResponse<UserProfileResponse> updateProfile(
            @RequestHeader("Authorization") String authHeader,
            @Valid @RequestBody UpdateProfileRequest request) {
        UUID userId = extractUserId(authHeader);
        return ApiResponse.success(userService.updateProfile(userId, request));
    }

    @PutMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            @RequestHeader("Authorization") String authHeader,
            @Valid @RequestBody ChangePasswordRequest request) {
        UUID userId = extractUserId(authHeader);
        userService.changePassword(userId, request);
    }

    // --- private ---

    private UUID extractUserId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new GrowthRadarException(HttpStatus.UNAUTHORIZED,
                    "MISSING_TOKEN", "Authorization header required");
        }
        String token = authHeader.substring(7);
        UUID userId = jwtUtil.getUserIdFromToken(token);
        if (userId == null) {
            throw new GrowthRadarException(HttpStatus.UNAUTHORIZED,
                    "INVALID_TOKEN", "Token is invalid or expired");
        }
        return userId;
    }
}
