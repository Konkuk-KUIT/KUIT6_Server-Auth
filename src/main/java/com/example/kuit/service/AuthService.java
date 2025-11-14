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
import org.springframework.transaction.annotation.Transactional;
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

        String accessToken = jwtUtil.generateAccessToken(username, user.role().name());
        String refreshToken = jwtUtil.generateRefreshToken(username, user.role().name());
        Instant refreshExp = jwtUtil.getExpiration(refreshToken);
        refreshTokenRepository.deleteByUsername(username);
        refreshTokenRepository.save(new RefreshToken(username, refreshToken, refreshExp));
        return LoginResponse.of(accessToken,refreshToken);
    }

    public ReissueResponse reissue(String username, Role role, String refreshToken) {
        // TODO: DB에 RefreshToken 존재 여부 확인 - refreshTokenRepository.findByUsername 메서드 활용
        RefreshToken storedToken = refreshTokenRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,"DB에 해당 유저의 Refresh Token이 존재하지 않습니다. 로그인이 필요합니다."));
        // TODO: DB에 저장되어있는 토큰의 만료 여부 검사 - refresh
        if(storedToken.isExpired()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh Token이 만료되었습니다.");
        }
        // TODO: DB에 저장되어있는 토큰과 요청으로 받은 토큰의 동일 여부 검사
        RefreshToken userRefreshToken = new RefreshToken(username, refreshToken, jwtUtil.getExpiration(refreshToken));
        if (!userRefreshToken.equals(refreshToken)) {
            // 중요: DB의 토큰과 일치하지 않는 경우, 토큰 탈취 시도일 수 있으므로 DB의 토큰을 삭제하고 강제 로그아웃 시킵니다.

            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Refresh Token이 DB와 일치하지 않습니다. (보안 경고)");
        }
        // TODO: AccessToken 재발급
        refreshTokenRepository.deleteByUsername(username);
        String newAccessToken = jwtUtil.generateAccessToken(username, role.name());
        String newRefreshToken = jwtUtil.generateRefreshToken(username, role.name());
        refreshTokenRepository.save(new RefreshToken(username, newRefreshToken, jwtUtil.getExpiration(refreshToken)));

        return ReissueResponse.of(newAccessToken,newRefreshToken);
    }
}
