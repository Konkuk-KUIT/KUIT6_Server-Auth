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

        // JWT 발급. username과 role을 payload에 포함시킨다.
        String accessToken = jwtUtil.generateAccessToken(username, user.role().name());
        String refreshToken = jwtUtil.generateRefreshToken(username, user.role().name());

        // 발급한 Refresh Token의 만료시각을 추출
        Instant expiresAt = jwtUtil.getExpiration(refreshToken);

        // 기존에 발급된 Refresh Token이 있다면 삭제
        refreshTokenRepository.deleteByUsername(username);
        // 새로 발급된 Refresh Token을 DB에 저장.
        refreshTokenRepository.save(new RefreshToken(username, refreshToken, expiresAt));

        return LoginResponse.of(accessToken, refreshToken);
    }

    public ReissueResponse reissue(String username, Role role, String refreshToken) {
        // DB에 RefreshToken 존재 여부 확인 - refreshTokenRepository.findByUsername 메서드 활용
        Optional<RefreshToken> savedToken = refreshTokenRepository.findByUsername(username);
        if(savedToken.isEmpty())
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "저장된 Refresh Token 없음.");

        // DB에 저장되어있는 토큰의 만료 여부 검사 - refresh
        if(savedToken.get().isExpired()){
            refreshTokenRepository.deleteByUsername(username);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh Token 만료.");
        }
        // DB에 저장되어있는 토큰과 요청으로 받은 토큰의 동일 여부 검사
        if(!refreshToken.equals(savedToken.get().token())){
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "잘못된 Refresh Token.");
        }

        // AccessToken 재발급
        String newAccessToken = jwtUtil.generateAccessToken(username, role.name());

        return ReissueResponse.of(newAccessToken);
    }
}
