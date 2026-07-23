package com.growthradar.user.application;

import com.growthradar.user.dto.AuthResponse;
import com.growthradar.user.dto.ChangePasswordRequest;
import com.growthradar.user.dto.LoginRequest;
import com.growthradar.user.dto.RegisterRequest;
import com.growthradar.user.dto.UpdateProfileRequest;
import com.growthradar.user.dto.UserProfileResponse;

import java.util.UUID;

public interface UserService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    UserProfileResponse getProfile(UUID userId);

    UserProfileResponse updateProfile(UUID userId, UpdateProfileRequest request);

    void changePassword(UUID userId, ChangePasswordRequest request);
}
