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
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtUtil jwtUtil;

    @Transactional
    public LoginResponse login(String username, String password) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("유저가 존재하지 않습니다."));

        if (!user.password().equals(password)) {
            throw new IllegalArgumentException("비밀번호가 일치하지 않습니다.");
        }

        String accessToken = jwtUtil.generateAccessToken(username, user.role().name());
        String refreshToken = jwtUtil.generateRefreshToken(username, user.role().name());
        RefreshToken newRefreshToken = new RefreshToken(
                username,refreshToken,jwtUtil.getExpiration(refreshToken)
        );
        refreshTokenRepository.save(newRefreshToken);
        return LoginResponse.of(accessToken, refreshToken);
    }
    @Transactional
    public ReissueResponse reissue(String username, Role role, String refreshToken) {
        //  DB에 RefreshToken 존재 여부 확인 - refreshTokenRepository.findByUsername 메서드 활용
        System.out.println(refreshTokenRepository.findByUsername(username));
        RefreshToken optionalToken = refreshTokenRepository.findByUsername(username)
                .orElseThrow(()-> new RuntimeException("토큰 없다"));
        System.out.println(optionalToken);
        //  DB에 저장되어있는 토큰의 만료 여부 검사 - refresh
        if(optionalToken.isExpired()) {
            throw new IllegalArgumentException("응 만료됐어");
        }
        //  DB에 저장되어있는 토큰과 요청으로 받은 토큰의 동일 여부 검사
        if(!refreshToken.equals(optionalToken.token())){
            throw new IllegalArgumentException("토큰 오류오류");
        }
        String newAccessToken = jwtUtil.generateAccessToken(username, role.name());
        // AccessToken 재발급

        String newRefreshToken = jwtUtil.generateRefreshToken(username, role.name());
        refreshTokenRepository.deleteByUsername(username);
        RefreshToken newRefreshDBToken = new RefreshToken(
                username,refreshToken,jwtUtil.getExpiration(refreshToken)
        );
        refreshTokenRepository.save(newRefreshDBToken);
        return ReissueResponse.of(newAccessToken,newRefreshToken);
    }
}
