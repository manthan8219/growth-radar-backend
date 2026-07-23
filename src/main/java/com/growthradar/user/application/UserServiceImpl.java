package com.growthradar.user.application;

import com.growthradar.common.exception.ConflictException;
import com.growthradar.common.exception.GrowthRadarException;
import com.growthradar.security.JwtUtil;
import com.growthradar.user.domain.User;
import com.growthradar.user.dto.AuthResponse;
import com.growthradar.user.dto.ChangePasswordRequest;
import com.growthradar.user.dto.LoginRequest;
import com.growthradar.user.dto.RegisterRequest;
import com.growthradar.user.dto.UpdateProfileRequest;
import com.growthradar.user.dto.UserProfileResponse;
import com.growthradar.user.exception.UserNotFoundException;
import com.growthradar.user.mapper.UserMapper;
import com.growthradar.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email().toLowerCase())) {
            throw new ConflictException("USER_EMAIL_EXISTS",
                    "An account with this email already exists");
        }

        String passwordHash = passwordEncoder.encode(request.password());
        User user = User.create(request.name(), request.email(), passwordHash);
        user = userRepository.save(user);

        log.info("Registered new user id={} email={}", user.getId(), user.getEmail());
        return buildAuthResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        // Same message for "not found" and "wrong password" — prevent user enumeration
        User user = userRepository.findByEmail(request.email().toLowerCase())
                .orElseThrow(() -> invalidCredentials());

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }

        return buildAuthResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UUID userId) {
        User user = findOrThrow(userId);
        return userMapper.toProfileResponse(user);
    }

    @Override
    @Transactional
    public UserProfileResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = findOrThrow(userId);
        user.updateProfile(request.name(), request.company(), request.phone());
        user = userRepository.save(user);
        return userMapper.toProfileResponse(user);
    }

    @Override
    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = findOrThrow(userId);

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new GrowthRadarException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "INVALID_CURRENT_PASSWORD", "Current password is incorrect");
        }

        user.changePassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    // --- private helpers ---

    private User findOrThrow(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    private GrowthRadarException invalidCredentials() {
        return new GrowthRadarException(HttpStatus.UNAUTHORIZED,
                "INVALID_CREDENTIALS", "Invalid email or password");
    }

    private AuthResponse buildAuthResponse(User user) {
        String token = jwtUtil.generateToken(user.getId(), user.getEmail());
        return new AuthResponse(
                token,
                "Bearer",
                jwtUtil.getExpirationSeconds(),
                userMapper.toProfileResponse(user)
        );
    }
}
