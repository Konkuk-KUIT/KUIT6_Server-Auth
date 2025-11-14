package com.example.kuit.config;

import com.example.kuit.auth.AdminInterceptor;
import com.example.kuit.auth.AuthInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;
    private final AdminInterceptor adminInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**") //뒤에 뭐가 오든 다 포함해버린다
                .excludePathPatterns("/api/auth/**"); // login/reissue 제외

        registry.addInterceptor(adminInterceptor)
                .addPathPatterns("/api/users/admin/**");
    }
}
