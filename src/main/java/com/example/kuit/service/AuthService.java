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

        refreshTokenRepository.deleteByUsername(username);
        String accessToken = jwtUtil.generateAccessToken(username, user.role().name());
        String refreshToken = jwtUtil.generateRefreshToken(username, user.role().name());
        refreshTokenRepository.save(new RefreshToken(username, refreshToken, jwtUtil.getExpiration(refreshToken)));

        return LoginResponse.of(accessToken, refreshToken);
    }

    public ReissueResponse reissue(String username, Role role, String refreshToken) {
        // TODO: DB에 RefreshToken 존재 여부 확인 - refreshTokenRepository.findByUsername 메서드 활용
        Optional<RefreshToken> restoredToken = refreshTokenRepository.findByUsername(username);
        if (restoredToken.isEmpty()) {
            throw new IllegalArgumentException("서버에 Refresh 토큰이 존재하지 않습니다.");
        }
        // TODO: DB에 저장되어있는 토큰의 만료 여부 검사 - refresh
        if(restoredToken.get().isExpired()){
            throw new IllegalArgumentException("Refresh 토큰이 만료되었습니다.");
        }
        // TODO: DB에 저장되어있는 토큰과 요청으로 받은 토큰의 동일 여부 검사
        if(!restoredToken.get().token().equals(refreshToken)){
            throw new IllegalArgumentException("Refresh 토큰이 일치하지 않습니다.");
        }
        // TODO: AccessToken 재발급
        String accessToken = jwtUtil.generateAccessToken(username, role.name());

        refreshTokenRepository.deleteByUsername(username);
        String newRefreshToken = jwtUtil.generateRefreshToken(username, role.name());
        refreshTokenRepository.save(new RefreshToken(username, newRefreshToken, jwtUtil.getExpiration(newRefreshToken)));

        return ReissueResponse.of(accessToken, newRefreshToken);
    }
}
