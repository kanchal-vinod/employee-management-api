package io.github.kanchalvinod.ems.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.kanchalvinod.ems.dto.LoginRequest;
import io.github.kanchalvinod.ems.dto.LoginResponse;
import io.github.kanchalvinod.ems.entity.AppUser;
import io.github.kanchalvinod.ems.exception.InvalidCredentialsException;
import io.github.kanchalvinod.ems.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String username = request.username().trim().toLowerCase();

        AppUser user = appUserRepository.findByUsername(username)
                .orElseThrow(InvalidCredentialsException::new);

        if (!user.isEnabled()
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        String token = jwtService.generateToken(user);
        return new LoginResponse(token, "Bearer", jwtService.getExpirySeconds());
    }
}