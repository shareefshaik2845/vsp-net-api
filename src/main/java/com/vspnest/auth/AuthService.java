package com.vspnest.auth;

import com.vspnest.auth.dto.AuthResponse;
import com.vspnest.auth.dto.AuthResponse.PermissionInfo;
import com.vspnest.auth.dto.LoginRequest;
import com.vspnest.auth.dto.RefreshTokenRequest;
import com.vspnest.auth.dto.RegisterRequest;
import com.vspnest.common.TenantSeedService;
import com.vspnest.common.exception.BadRequestException;
import com.vspnest.rbac.RoleDefinition;
import com.vspnest.rbac.RoleDefinitionRepository;
import com.vspnest.rbac.RolePermission;
import com.vspnest.user.Role;
import com.vspnest.user.User;
import com.vspnest.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final RoleDefinitionRepository roleDefinitionRepository;
    private final TenantSeedService tenantSeedService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email already registered");
        }

        Role role = request.getRole() != null ? request.getRole() : Role.CUSTOMER;

        if (role == Role.SUPER_ADMIN) {
            throw new BadRequestException("Use /auth/setup to create a Super Admin");
        }

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .phone(request.getPhone())
                .role(role)
                .superAdminId(request.getSuperAdminId())
                .isActive(true)
                .build();

        user = userRepository.save(user);

        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse setup(RegisterRequest request) {
        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .phone(request.getPhone())
                .role(Role.SUPER_ADMIN)
                .isActive(true)
                .build();

        user = userRepository.save(user);

        tenantSeedService.seedForNewSuperAdmin(user.getId());

        return buildAuthResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(), request.getPassword()));

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadRequestException("User not found"));

        if (!user.isActive()) {
            throw new BadRequestException("Account is deactivated");
        }

        return buildAuthResponse(user);
    }

    public AuthResponse refresh(RefreshTokenRequest request) {
        if (!jwtTokenProvider.validateToken(request.getRefreshToken())) {
            throw new BadRequestException("Invalid or expired refresh token");
        }

        Long userId = jwtTokenProvider.getUserIdFromToken(request.getRefreshToken());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadRequestException("User not found"));

        if (!user.isActive()) {
            throw new BadRequestException("Account is deactivated");
        }

        return buildAuthResponse(user);
    }

    public void forgotPassword(String email) {
        // TODO: Send password reset email via email service
        // For now, silently succeed to avoid leaking user existence
    }

    public AuthResponse.UserInfo getCurrentUser(User user) {
        return mapToUserInfo(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        Long tenantId = user.getTenantId();
        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getId(), user.getEmail(), user.getRole().name(), tenantId);
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId());

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .user(mapToUserInfo(user))
                .build();
    }

    private AuthResponse.UserInfo mapToUserInfo(User user) {
        List<PermissionInfo> permissions = loadPermissions(user.getRole().name(), user.getTenantId());
        return AuthResponse.UserInfo.builder()
                .id(String.valueOf(user.getId()))
                .name(user.getName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole().name())
                .roleDisplayName(user.getRoleDisplayName())
                .profileImageUrl(user.getProfileImageUrl())
                .active(user.isActive())
                .tenantId(user.getTenantId())
                .permissions(permissions)
                .build();
    }

    private List<PermissionInfo> loadPermissions(String roleName, Long tenantId) {
        return roleDefinitionRepository.findById(roleName)
                .filter(rd -> rd.getSuperAdminId() == null || rd.getSuperAdminId().equals(tenantId) || rd.getIsSystem())
                .map(RoleDefinition::getPermissions)
                .orElse(Collections.emptyList())
                .stream()
                .map(this::toPermissionInfo)
                .collect(Collectors.toList());
    }

    private PermissionInfo toPermissionInfo(RolePermission rp) {
        List<String> actionList = rp.getActions() == null || rp.getActions().isBlank()
                ? new ArrayList<>()
                : Arrays.stream(rp.getActions().split(","))
                    .map(String::trim)
                    .filter(a -> !a.isEmpty())
                    .collect(Collectors.toList());
        return PermissionInfo.builder()
                .resource(rp.getResource())
                .actions(actionList)
                .build();
    }
}