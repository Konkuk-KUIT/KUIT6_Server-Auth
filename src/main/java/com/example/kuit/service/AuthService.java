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
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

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
        refreshTokenRepository.deleteByUsername(username);
        String accessToken = jwtUtil.generateAccessToken(username, user.role().name());
        String refreshToken = jwtUtil.generateRefreshToken(username, user.role().name());
        refreshTokenRepository.save(new RefreshToken(username, refreshToken, Instant.now()));
        return LoginResponse.of(accessToken, refreshToken);
    }

    public ReissueResponse reissue(String username, Role role, String refreshToken) {

        RefreshToken storedToken = refreshTokenRepository.findByUsername(username)
                .orElseThrow(()-> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "RefreshToken이 존재하지 않습니다"));
        if (storedToken.isExpired()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "RefreshToken이 만료되었습니다");
        }
        if (!storedToken.token().equals(refreshToken)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "RefreshToken이 동일하지 않습니다");
        }

        String newRefreshToken = jwtUtil.generateRefreshToken(username, role.name());
        refreshTokenRepository.deleteByUsername(username);
        refreshTokenRepository.save(new RefreshToken(username, newRefreshToken, Instant.now()));
        return ReissueResponse.of(
                jwtUtil.generateAccessToken(username, role.name()),
                newRefreshToken
        );
    }

}
