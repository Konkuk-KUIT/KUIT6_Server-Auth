package com.example.kuit.service;

import com.example.kuit.dto.response.LoginResponse;
import com.example.kuit.dto.response.ReissueResponse;
import com.example.kuit.jwt.JwtUtil;
import com.example.kuit.model.RefreshToken;
import com.example.kuit.model.Role;
import com.example.kuit.model.User;
import com.example.kuit.repository.RefreshTokenRepository;
import com.example.kuit.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtUtil jwtUtil;

    public LoginResponse login(String username, String password) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("유저가 존재하지 않습니다."));

        if (!user.password().equals(password)) {
            throw new IllegalArgumentException("비밀번호가 일치하지 않습니다.");
        }

        String accessToken = jwtUtil.generateAccessToken(username, user.role().name());
        String refreshToken = jwtUtil.generateRefreshToken(username, user.role().name());
        refreshTokenRepository.deleteByUsername(username);
        refreshTokenRepository.save(new RefreshToken(
                username,
                refreshToken,
                Instant.now().plusMillis(jwtUtil.getRefreshTokenExpirationMs())
        ));
        return LoginResponse.of(accessToken, refreshToken);
    }

    public ReissueResponse reissue(String username, Role role, String refreshToken) {
        RefreshToken savedToken = refreshTokenRepository.findByUsername(username).orElseThrow();
        if(savedToken.expiresAt().isBefore(Instant.now())){
            throw new IllegalArgumentException("만료된 refresh 토큰입니다.");
        }
        if(!savedToken.token().equals(refreshToken)){
            throw new IllegalArgumentException("refresh 토큰이 일치하지 않습니다.");
        }
        String accessToken = jwtUtil.generateAccessToken(username, role.name());
        return ReissueResponse.of(accessToken);
    }
}
