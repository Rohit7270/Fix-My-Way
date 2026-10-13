package com.fixmyway.service;

import com.fixmyway.dto.request.LoginRequest;
import com.fixmyway.dto.request.RegisterRequest;
import com.fixmyway.dto.response.AuthResponse;
import com.fixmyway.dto.response.UserResponse;
import com.fixmyway.entity.Role;
import com.fixmyway.entity.User;
import com.fixmyway.mapper.UserMapper;
import com.fixmyway.repository.UserRepository;
import com.fixmyway.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserDetailsService userDetailsService;

    @InjectMocks
    private AuthService authService;

    private User sampleUser;
    private UserResponse sampleUserResponse;
    private UserDetails sampleUserDetails;

    @BeforeEach
    void setUp() {
        sampleUser = new User();
        sampleUser.setId(1L);
        sampleUser.setName("Alice Smith");
        sampleUser.setEmail("alice@example.com");
        sampleUser.setPassword("encoded_secret");
        sampleUser.setRole(Role.CITIZEN);

        sampleUserResponse = UserResponse.builder()
                .id(1L)
                .name("Alice Smith")
                .email("alice@example.com")
                .role(Role.CITIZEN)
                .build();

        sampleUserDetails = org.springframework.security.core.userdetails.User
                .withUsername("alice@example.com")
                .password("encoded_secret")
                .roles("CITIZEN")
                .build();
    }

    @Test
    @DisplayName("Register user successfully returns JWT token and user info")
    void testRegisterSuccess() {
        RegisterRequest request = RegisterRequest.builder()
                .name("Alice Smith")
                .email("alice@example.com")
                .password("raw_password")
                .role(Role.CITIZEN)
                .build();

        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(userMapper.toEntity(request)).thenReturn(sampleUser);
        when(passwordEncoder.encode("raw_password")).thenReturn("encoded_secret");
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);
        when(userDetailsService.loadUserByUsername("alice@example.com")).thenReturn(sampleUserDetails);
        when(jwtService.generateToken(sampleUserDetails)).thenReturn("mock.jwt.token");
        when(userMapper.toResponse(sampleUser)).thenReturn(sampleUserResponse);

        AuthResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals("mock.jwt.token", response.getToken());
        assertEquals("alice@example.com", response.getUser().getEmail());
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("Register user fails when email already exists")
    void testRegisterDuplicateEmailThrowsException() {
        RegisterRequest request = RegisterRequest.builder()
                .email("alice@example.com")
                .password("raw_password")
                .build();

        when(userRepository.existsByEmail("alice@example.com")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Login user successfully returns JWT token")
    void testLoginSuccess() {
        LoginRequest request = LoginRequest.builder()
                .email("alice@example.com")
                .password("raw_password")
                .build();

        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(sampleUser));
        when(userDetailsService.loadUserByUsername("alice@example.com")).thenReturn(sampleUserDetails);
        when(jwtService.generateToken(sampleUserDetails)).thenReturn("mock.jwt.token");
        when(userMapper.toResponse(sampleUser)).thenReturn(sampleUserResponse);

        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("mock.jwt.token", response.getToken());
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }
}
