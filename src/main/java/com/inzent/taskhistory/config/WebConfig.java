package com.inzent.taskhistory.config;

import com.inzent.taskhistory.common.LoginCheckInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
@EnableWebMvc // Spring MVC
@ComponentScan(basePackages = {"com.inzent.taskhistory.controller", "com.inzent.taskhistory.common"}) // Bean을 찾을 곳 (DispatcherServlet,LoginCheckInterceptor,GlobalExceptionHandler)
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {
    private final LoginCheckInterceptor loginCheckInterceptor;
    
    // JSP 위치 설정
    @Override
    public void configureViewResolvers(ViewResolverRegistry registry) {
        registry.jsp("/WEB-INF/views/", ".jsp");
    }
    
    // JS 위치 설정
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/static/**").addResourceLocations("/static/")
                .setCacheControl(CacheControl.noCache());
    }
    
    // 로그인 인터셉터 설정
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginCheckInterceptor)
                .addPathPatterns("/**") // 모든곳에 적용
                .excludePathPatterns(   // 예외 처리
                        "/login", "/signup",
                        "/api/auth/login", "/api/members",
                        "/static/**");
    }
}