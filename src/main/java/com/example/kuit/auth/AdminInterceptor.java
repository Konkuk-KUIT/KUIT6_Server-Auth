package com.example.kuit.auth;

import com.example.kuit.model.Role;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AdminInterceptor implements HandlerInterceptor {

    // TODO: 관리자 권한 검증 로직을 인터셉터로 분리해보자.
    /**
     * 목적 : 컨트롤러마다 중복되는 Role 체크를 공통 관심사로 이동
     * 해야 할 일
     * 1) request.getAttribute("role") 로 역할(Role) 조회
     * 2) ROLE_ADMIN 인지 확인
     * 3) 아니라면 403(FORBIDDEN) 예외 발생
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // AuthInterceptor가 넣어준 인증 결과 사용
        Object roleAttr = request.getAttribute("role");

        // 인증 자체가 안 된 경우(토큰 없음/유효X 등) — 안전하게 401 처리
        if (roleAttr == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED); // 401
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"message\":\"인증이 필요합니다.\"}");
            return false;
        }

        // 관리자 권한만 통과
        Role role = (Role) roleAttr;
        if (role != Role.ROLE_ADMIN) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN); // 403
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"message\":\"관리자 권한이 필요합니다.\"}");
            return false;
        }



        return true;
    }
}
