package com.example.kuit.auth;

import com.example.kuit.jwt.JwtUtil;
import com.example.kuit.model.Role;
import com.example.kuit.model.TokenType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    // TODO: 인증 로직을 인터셉터로 분리해보자.
    /**
     * 목적 : 컨트롤러마다 반복되는 인증 코드를 공통 관심사로 분리
     * 해야 할 일
     * 1) Authorization 헤더에서 "Bearer <토큰>" 추출
     * 2) JwtUtil.validate(...) 로 유효성 검사 (만료/위변조 등)
     * 3) 토큰 타입이 ACCESS 인지 확인 (REFRESH 요청은 제외 대상)
     * 4) username/role 을 request attribute 로 저장 (컨트롤러에서 사용)
     * 5) 실패 시 401로 단일화하여 차단
     * -> 참고 : /api/auth/** (login/reissue)는 인터셉터 제외. 별도로 처리할 것
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        //Authorization 헤더에서 Bearer 토큰 추출
        String authHeader = request.getHeader("Authorization");
        String token = jwtUtil.extractBearer(request);
        if (token == null || token.isBlank()) {
            return unauthorized(response, "토큰이 없습니다.");
        }

        //유효성 검사
        if (!jwtUtil.validate(token)) {
            return unauthorized(response, "유효하지 않은 토큰입니다.");
        }
        //타입확인
        if (jwtUtil.getTokenType(token) != TokenType.ACCESS) {
            return unauthorized(response, "Access 토큰이 아닙니다.");
        }

        //클레임 추출 후 request attribute로 저장
        String username = jwtUtil.getUsername(token);
        Role role = jwtUtil.getRole(token);
        request.setAttribute("username", username);
        request.setAttribute("role", role);


        return true;
    }

    private boolean unauthorized(HttpServletResponse res, String message) throws  IOException {
        res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"message\":\"" + message + "\"}");
        return false;
    }
}
