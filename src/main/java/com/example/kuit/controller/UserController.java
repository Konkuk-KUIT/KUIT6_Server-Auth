package com.example.kuit.controller;

import com.example.kuit.dto.response.AdminResponse;
import com.example.kuit.dto.response.ProfileResponse;
import com.example.kuit.jwt.JwtUtil;
import com.example.kuit.model.Role;
import com.example.kuit.model.TokenType;
import com.example.kuit.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController {

    private final JwtUtil jwtUtil;
    private final UserService userService;

    // GET /api/users/me  - 나의 프로필 조회 API (인가 불필요)
    /**
     * 요청 형식
        Authorization 헤더: Bearer <Access Token>
     */
    @GetMapping("/me")
    public ResponseEntity<ProfileResponse> me(HttpServletRequest request) {
        String token = extractBearer(request);

        if (!jwtUtil.validate(token)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "유효하지 않은 토큰입니다.");
        }

        if (jwtUtil.getTokenType(token) != TokenType.ACCESS) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Access Token 이 필요합니다.");
        }

        // JWT 토큰 속 사용자 id를 기반으로, 실제 사용자 프로필 정보를 DB에서 찾아서 DTO로 만든다.
        ProfileResponse profile = userService.getProfile(jwtUtil.getUsername(token));

        return ResponseEntity.ok(profile);
    }

    // GET /api/users/admin - 관리자 확인 API (인가 필요)
    /**
     * 요청 형식
        Authorization 헤더: Bearer <Access Token>
     */
    @GetMapping("/admin")
        // HTTP 요청 객체를 받아서, AdminResponse라는 응답을 ResponseEntity 형태로 돌려준다, (상태 코드 + 응답 본문 함께)
    public ResponseEntity<AdminResponse> admin(HttpServletRequest request) {
        // Authorization 헤더에서 Bearer 토큰(JWT) 꺼냄.
        String token = extractBearer(request);

        // 토큰 유효성 검사
        if(!jwtUtil.validate(token)){
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "유효하지 않은 토큰입니다.");
        }
        // 토큰 타입 검사 : 종류가 ACCESS인지 확인..
        if(jwtUtil.getTokenType(token) != TokenType.ACCESS){
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Access Token 이 필요합니다.");
        }

        // 토큰의 payload에서 사용자의 권한(Role) 정보를 꺼낸다
        Role role = jwtUtil.getRole(token);

        // 관리자 권한 검사 - 토큰으로부터 추출한 Role 이 Role.ROLE_ADMIN 과 동일한지 검증
        if (role != Role.ROLE_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "관리자 권한 없음.");
        }

        return ResponseEntity.ok(AdminResponse.ok());

    }

    // 헤더로부터 토큰 추출
    private String extractBearer(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (!StringUtils.hasText(header) || !header.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authorization 헤더 전송 형식이 잘못되었습니다.");
        }
        return header.substring(7);
    }
}
