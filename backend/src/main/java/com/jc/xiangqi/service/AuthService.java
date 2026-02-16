package com.jc.xiangqi.service;

import com.jc.xiangqi.dto.*;
import com.jc.xiangqi.entity.User;
import com.jc.xiangqi.mapper.UserMapper;
import com.jc.xiangqi.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Enforce unique username
        if (userMapper.findByUsername(request.getUsername()) != null) {
            throw new RuntimeException("Username already taken");
        }
        // Enforce unique email
        if (userMapper.findByEmail(request.getEmail()) != null) {
            throw new RuntimeException("Email already registered");
        }

        // Create new user
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole("USER");
        userMapper.insert(user);

        // Generate token
        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername(), user.getEmail(), user.getRole());

        return AuthResponse.builder()
                .message("User registered successfully")
                .user(toUserDto(user))
                .token(token)
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        User user = userMapper.findByUsername(request.getUsername());

        if (user == null) {
            throw new RuntimeException("Invalid username or password");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid username or password");
        }

        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername(), user.getEmail(), user.getRole());

        return AuthResponse.builder()
                .message("Login successful")
                .user(toUserDto(user))
                .token(token)
                .build();
    }

    public UserDto getProfile(Long userId) {
        User user = userMapper.findById(userId);
        if (user == null) {
            throw new RuntimeException("User not found");
        }
        return toUserDto(user);
    }

    private UserDto toUserDto(User user) {
        return UserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .role(user.getRole() != null ? user.getRole() : "USER")
                .avatar(user.getAvatar())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
