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

        // refresh token 추가
        String refreshToken = jwtUtil.generateRefreshToken(username, user.role().name());

        // refresh token 객체 생성 헤헤 1시간 준다.
        RefreshToken refreshTokenObj = new RefreshToken(username, refreshToken, Instant.now().plusSeconds(jwtUtil.getRefreshTokenExpirationMs()));


        // 이미 해당 username으로 refresh token이 있다면 삭제
        if(refreshTokenRepository.findByUsername(username).isPresent()) {
            refreshTokenRepository.deleteByUsername(username);
        }

        // 새로운 refreshToken 저장
        refreshTokenRepository.save(refreshTokenObj);

        return LoginResponse.of(accessToken, refreshToken);
    }

    public ReissueResponse reissue(String username, Role role, String refreshToken) {
        // TODO: DB에 RefreshToken 존재 여부 확인 - refreshTokenRepository.findByUsername 메서드 활용
        if(refreshTokenRepository.findByUsername(username).isEmpty()) {
            // 존재하지 않음
            throw new IllegalArgumentException("해당 유저가 존재하지 않습니다.");
        }
        RefreshToken refreshTokenObj = refreshTokenRepository.findByUsername(username).get();

        // TODO: DB에 저장되어있는 토큰의 만료 여부 검사 - refresh
        if(refreshTokenObj.isExpired()){
            // 만료됨
            throw new IllegalArgumentException("토큰이 만료되었습니다.");
        }

        // TODO: DB에 저장되어있는 토큰과 요청으로 받은 토큰의 동일 여부 검사
        if(!refreshTokenObj.token().equals(refreshToken)) {
            // 같지 않음
            throw new IllegalArgumentException("토큰이 일치하지 않습니다.");
        }

        // TODO: AccessToken 재발급
        String accessToken = jwtUtil.generateAccessToken(username, role.name());

        return ReissueResponse.of(accessToken);
    }
}
