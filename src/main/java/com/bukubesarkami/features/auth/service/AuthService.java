package com.bukubesarkami.features.auth.service;

import com.bukubesarkami.common.exception.AppException;
import com.bukubesarkami.config.JwtProperties;
import com.bukubesarkami.config.JwtService;
import com.bukubesarkami.core.entity.RefreshToken;
import com.bukubesarkami.core.entity.User;
import com.bukubesarkami.core.repository.RefreshTokenRepository;
import com.bukubesarkami.core.repository.UserRepository;
import com.bukubesarkami.features.auth.dto.AuthDto;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthDto.UserInfo registerAdminPusat(AuthDto.RegisterRequest request) {
        validateUniqueUser(request.username(), request.email());

        User user = User.builder()
                .username(request.username().trim().toLowerCase())
                .email(request.email().trim().toLowerCase())
                .password(passwordEncoder.encode(request.password()))
                .fullName(request.fullName().trim())
                .role(User.Role.ADMIN_PUSAT)
                .active(true)
                .build();

        user = userRepository.save(user);
        return toUserInfo(user);
    }

    @Transactional
    public AuthDto.TokenResponse login(AuthDto.LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password())
        );

        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new AppException.NotFoundException("User tidak ditemukan."));

        if (!user.isActive()) {
            throw new AppException.BusinessException("Akun tidak aktif.");
        }

        // Revoke semua refresh token lama
        refreshTokenRepository.revokeAllByUserId(user.getId());

        String accessToken = jwtService.generateAccessToken(user);
        RefreshToken refreshToken = createRefreshToken(user);

        return buildTokenResponse(user, accessToken, refreshToken.getToken());
    }

    @Transactional
    public AuthDto.TokenResponse refreshToken(AuthDto.RefreshTokenRequest request) {
        RefreshToken stored = refreshTokenRepository.findByToken(request.refreshToken())
                .orElseThrow(() -> new AppException.InvalidTokenException("Refresh token tidak ditemukan."));

        if (!stored.isValid()) {
            throw new AppException.InvalidTokenException("Refresh token tidak valid atau sudah kadaluarsa.");
        }

        // Rotate refresh token (security best practice)
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        User user = stored.getUser();
        String newAccessToken = jwtService.generateAccessToken(user);
        RefreshToken newRefreshToken = createRefreshToken(user);

        return buildTokenResponse(user, newAccessToken, newRefreshToken.getToken());
    }

    @Transactional
    public void logout(UUID userId) {
        refreshTokenRepository.revokeAllByUserId(userId);
    }

    public AuthDto.UserInfo getProfile(User user) {
        return toUserInfo(user);
    }

    // ===== PRIVATE HELPERS =====

    private void validateUniqueUser(String username, String email) {
        if (userRepository.existsByUsername(username.trim().toLowerCase())) {
            throw new AppException.DuplicateException("Username sudah digunakan.");
        }
        if (userRepository.existsByEmail(email.trim().toLowerCase())) {
            throw new AppException.DuplicateException("Email sudah digunakan.");
        }
    }

    private RefreshToken createRefreshToken(User user) {
        RefreshToken token = RefreshToken.builder()
                .user(user)
                .token(UUID.randomUUID().toString())
                .expiresAt(OffsetDateTime.now().plusSeconds(jwtProperties.getRefreshExpirationMs() / 1000))
                .revoked(false)
                .build();
        return refreshTokenRepository.save(token);
    }

    private AuthDto.TokenResponse buildTokenResponse(User user, String accessToken, String refreshToken) {
        return new AuthDto.TokenResponse(
                accessToken,
                refreshToken,
                "Bearer",
                jwtProperties.getExpirationMs() / 1000,
                user.getId(),
                user.getUsername(),
                user.getRole().name(),
                OffsetDateTime.now()
        );
    }

    private AuthDto.UserInfo toUserInfo(User user) {
        return new AuthDto.UserInfo(
                user.getId(), user.getUsername(), user.getEmail(),
                user.getFullName(), user.getRole().name(),
                user.isActive(), user.getCreatedAt()
        );
    }
}