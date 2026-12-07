package com.aman.userservice.service;

import com.aman.userservice.dto.LoginRequestDto;
import com.aman.userservice.dto.SignupRequestDto;
import com.aman.userservice.dto.UserDto;
import com.aman.userservice.entity.User;
import com.aman.userservice.exception.BadRequestException;
import com.aman.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final ModelMapper modelMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public UserDto signup(SignupRequestDto signupRequestDto) {
        String email = signupRequestDto.getEmail().trim().toLowerCase();
        log.info("Signing up user with email {}", email);

        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("User already exists with email: " + email);
        }

        User user = modelMapper.map(signupRequestDto, User.class);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(signupRequestDto.getPassword()));
        user = userRepository.save(user);

        return modelMapper.map(user, UserDto.class);
    }

    @Transactional(readOnly = true)
    public String getToken(LoginRequestDto loginRequestDto) {
        String email = loginRequestDto.getEmail().trim().toLowerCase();
        log.info("Login attempt for email {}", email);

        // Same message for unknown email and wrong password, so callers can't probe which emails exist
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("Invalid email or password"));

        if (!passwordEncoder.matches(loginRequestDto.getPassword(), user.getPassword())) {
            throw new BadRequestException("Invalid email or password");
        }

        return jwtService.generateAccessToken(user);
    }
}
