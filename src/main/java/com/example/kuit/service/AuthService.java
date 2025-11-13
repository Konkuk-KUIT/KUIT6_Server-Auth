package com.example.kuit.service;

import com.example.kuit.dto.response.LoginResponse;
import com.example.kuit.dto.response.ReissueResponse;
import com.example.kuit.jwt.JwtUtil;
import com.example.kuit.model.RefreshToken;
import com.example.kuit.model.Role;
import com.example.kuit.model.User;
import com.example.kuit.repository.RefreshTokenRepository;
import com.example.kuit.repository.UserRepository;
import io.jsonwebtoken.Jwts;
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
        String refreshTokenString = jwtUtil.generateRefreshToken(username, user.role().name());

        Instant refreshExp = jwtUtil.getExpiration(refreshTokenString);

        refreshTokenRepository.save(new RefreshToken(username,refreshTokenString,refreshExp));

        return LoginResponse.of(accessToken, refreshTokenString);
    }

    public ReissueResponse reissue(String username, Role role, String refreshToken) {

        // TODO: DB에 RefreshToken 존재 여부 확인 - refreshTokenRepository.findByUsername 메서드 활용
        RefreshToken storedRefreshToken = refreshTokenRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token not found."));
        // TODO: DB에 저장되어있는 토큰의 만료 여부 검사 - refresh
        if (storedRefreshToken.isExpired()) {
            refreshTokenRepository.deleteByUsername(username);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token expired.");
        }
        // TODO: DB에 저장되어있는 토큰과 요청으로 받은 토큰의 동일 여부 검사
        if(!storedRefreshToken.token().equals(refreshToken)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token not match.");
        }
        // TODO: AccessToken 재발급
        refreshTokenRepository.deleteByUsername(username);

        String newAccessToken = jwtUtil.generateAccessToken(username, role.name());
        String newRefreshToken = jwtUtil.generateRefreshToken(username, role.name());

        Instant refreshExp = jwtUtil.getExpiration(newRefreshToken);

        refreshTokenRepository.save(new RefreshToken(username, newRefreshToken, refreshExp));

        return ReissueResponse.of(newAccessToken, newRefreshToken);
    }
}
