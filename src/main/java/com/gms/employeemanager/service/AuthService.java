package com.gms.employeemanager.service;

import com.gms.employeemanager.dto.LoginRequestDto;
import com.gms.employeemanager.dto.LoginResponseDto;
import com.gms.employeemanager.dto.UserRegistrationDto;
import com.gms.employeemanager.entity.Role;
import com.gms.employeemanager.entity.User;
import com.gms.employeemanager.repository.UserRepository;
import com.gms.employeemanager.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AuthService {
    
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    
    /**
     * Authenticate user and generate JWT token
     */
    public LoginResponseDto login(LoginRequestDto loginRequest) throws AuthenticationException {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getUsername(),
                        loginRequest.getPassword()
                )
        );
        
        User user = userRepository.findByUsername(loginRequest.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        // Update last login time
        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);
        
        String token = tokenProvider.generateToken(authentication.getPrincipal());
        Long expirationTime = tokenProvider.getExpirationTime();
        
        log.info("User {} logged in successfully", loginRequest.getUsername());
        
        return new LoginResponseDto(
                token,
                expirationTime,
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName()
        );
    }
    
    /**
     * Register a new user
     */
    public User register(UserRegistrationDto registrationDto) {
        if (userRepository.existsByUsername(registrationDto.getUsername())) {
            throw new RuntimeException("Username is already taken");
        }
        
        if (userRepository.existsByEmail(registrationDto.getEmail())) {
            throw new RuntimeException("Email is already in use");
        }
        
        User user = User.builder()
                .username(registrationDto.getUsername())
                .email(registrationDto.getEmail())
                .password(passwordEncoder.encode(registrationDto.getPassword()))
                .firstName(registrationDto.getFirstName())
                .lastName(registrationDto.getLastName())
                .role(registrationDto.getRole() != null ? registrationDto.getRole() : Role.USER)
                .isActive(true)
                .build();
        
        User savedUser = userRepository.save(user);
        log.info("User {} registered successfully", registrationDto.getUsername());
        
        return savedUser;
    }
    
    /**
     * Validate JWT token
     */
    public Boolean validateToken(String token) {
        return tokenProvider.validateToken(token);
    }
    
    /**
     * Get username from token
     */
    public String getUsernameFromToken(String token) {
        return tokenProvider.getUsernameFromToken(token);
    }
}
