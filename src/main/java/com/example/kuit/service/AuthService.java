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
import java.util.Optional;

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

        String[] tokens = getTokens(username, user);

        return LoginResponse.of(tokens[0], tokens[1]);
    }

    public ReissueResponse reissue(String username, Role role, String refreshToken) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("유저가 존재하지 않습니다."));
        Optional<RefreshToken> refreshTokenInDb = refreshTokenRepository.findByUsername(username);

        if(refreshTokenInDb.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "리프레시 토큰이 없습니다.");
        }
        // DB에 저장되어있는 토큰의 만료 여부 검사 - refresh
        boolean isExpired = refreshTokenInDb.get().isExpired();
        if(isExpired) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "만료된 리프레시 토큰입니다.");
        }
        // DB에 저장되어있는 토큰과 요청으로 받은 토큰의 동일 여부 검사
        boolean isSameToken = (refreshTokenInDb.get().token().equals(refreshToken));
        if(!isSameToken) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "유효하지 않은 리프레시 토큰입니다.");
        }
        String[] tokens = getTokens(username, user);

        // AccessToken 재발급
        return ReissueResponse.of(tokens[0], tokens[1]);
    }

    private String[] getTokens(String username, User user) {
        String accessToken = jwtUtil.generateAccessToken(username, user.role().name());
        String refreshTokenString = jwtUtil.generateRefreshToken(username, user.role().name());
        RefreshToken reissuedRefreshToken = new RefreshToken(username, refreshTokenString, Instant.now().plusSeconds(60*60*24));

        refreshTokenRepository.deleteByUsername(username);
        refreshTokenRepository.save(reissuedRefreshToken);

        return new String[]{accessToken, refreshTokenString};
    }
}