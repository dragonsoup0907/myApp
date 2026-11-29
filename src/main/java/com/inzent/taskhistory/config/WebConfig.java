package com.inzent.taskhistory.config;

import com.inzent.taskhistory.common.LoginCheckInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
@EnableWebMvc // Spring MVC
@ComponentScan(basePackages = {"com.inzent.taskhistory.controller", "com.inzent.taskhistory.common"}) // 적용대상
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {
    private final LoginCheckInterceptor loginCheckInterceptor;
    
    // JSP 위치
    @Override
    public void configureViewResolvers(ViewResolverRegistry registry) {
        registry.jsp("/WEB-INF/views/", ".jsp");
    }
    
    // JS 위치. 배포 뒤 예전 JS가 남지 않도록 매번 바뀌었는지 확인하고 쓴다 (안 바뀌었으면 304)
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/static/**").addResourceLocations("/static/")
                .setCacheControl(CacheControl.noCache());
    }
    
    // 로그인 확인 설정
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginCheckInterceptor)
                .addPathPatterns("/**") // 모든곳에 적용
                .excludePathPatterns(   // 예외 처리
                        "/login", "/signup",                              // 로그인, 회원가입 화면
                        "/api/auth/login", "/api/members",                // 비회원 API (로그인, 회원가입). /api/members/me 는 주소가 달라서 로그인 필요
                        "/static/**");                                    // JS
    }
}