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

        String accessToken = jwtUtil.generateAccessToken(username, user.role().name());
        String refreshTokenStr = generateNewAccessToken(username, user.role().name());

        return LoginResponse.of(accessToken, refreshTokenStr);
    }

    public ReissueResponse reissue(String username, Role role, String refreshToken) {
        // TODO: DB에 RefreshToken 존재 여부 확인 - refreshTokenRepository.findByUsername 메서드 활용
        Optional<RefreshToken> dbRefreshToken = refreshTokenRepository.findByUsername(username);

        // TODO: DB에 저장되어있는 토큰의 만료 여부 검사 - refresh
        if(dbRefreshToken.isEmpty()) {
            throw new IllegalArgumentException("토큰이 만료되었습니다.");
        }

        // TODO: DB에 저장되어있는 토큰과 요청으로 받은 토큰의 동일 여부 검사
        if(!dbRefreshToken.get().token().equals(refreshToken)) {
            throw new IllegalArgumentException("refreshToken 값이 다릅니다.");
        }

        // TODO: RefreshToken 삭제 및 재발급
        // TODO: AccessToken 재발급
        return ReissueResponse.of(jwtUtil.generateAccessToken(username, String.valueOf(role)), generateNewAccessToken(username, String.valueOf(role)));
    }

    private String generateNewAccessToken(String username, String role) {
        refreshTokenRepository.deleteByUsername(username);
        String refreshTokenStr = jwtUtil.generateRefreshToken(username, role);
        RefreshToken refreshToken = new RefreshToken(username, refreshTokenStr, Instant.now());
        refreshTokenRepository.save(refreshToken);
        return refreshTokenStr;
    }
}
