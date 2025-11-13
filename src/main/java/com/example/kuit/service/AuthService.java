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

        //이전 RefreshToken 제거
        refreshTokenRepository.deleteByUsername(username);

        String accessToken = jwtUtil.generateAccessToken(username, user.role().name());
        String refreshToken = jwtUtil.generateRefreshToken(username, user.role().name());

        RefreshToken entity = RefreshToken.of(username, refreshToken);
        refreshTokenRepository.save(entity);

        return LoginResponse.of(accessToken,refreshToken);
    }

    public ReissueResponse reissue(String username, Role role, String refreshToken) {
        // TODO: DB에 RefreshToken 존재 여부 확인 - refreshTokenRepository.findByUsername 메서드 활용
        RefreshToken saved = refreshTokenRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.UNAUTHORIZED, "저장된 RefreshToken이 없습니다."));

        // TODO: DB에 저장되어있는 토큰의 만료 여부 검사 - refresh
        if (!jwtUtil.validate(saved.token())) {
            refreshTokenRepository.deleteByUsername(username);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "저장된 RefreshToken이 만료되었거나 유효하지 않습니다.");
        }
        if (saved.expiresAt() != null && saved.expiresAt().isBefore(Instant.now())) {
            refreshTokenRepository.deleteByUsername(username);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "저장된 RefreshToken의 만료 시간이 지났습니다.");
        }

        // TODO: DB에 저장되어있는 토큰과 요청으로 받은 토큰의 동일 여부 검사
        if (!saved.token().equals(refreshToken)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "요청 토큰이 저장된 토큰과 일치하지 않습니다.");
        }

        // TODO: AccessToken 재발급
        String newAccessToken = jwtUtil.generateAccessToken(username, role.name());

        //새 RefreshToken 함께 재발급
        String newRefreshToken = jwtUtil.generateRefreshToken(username,role.name());

        //기존 RefreshToken 삭제 후 새 토큰 저장
        refreshTokenRepository.deleteByUsername(username);
        refreshTokenRepository.save(RefreshToken.of(username, newRefreshToken));

        return ReissueResponse.of(newAccessToken, newRefreshToken);
    }
}
