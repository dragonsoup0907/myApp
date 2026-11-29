package com.inzent.taskhistory.config;

import jakarta.servlet.Filter;
import org.springframework.web.filter.CharacterEncodingFilter;
import org.springframework.web.servlet.support.AbstractAnnotationConfigDispatcherServletInitializer;

// web.xml 없이 자바 코드로 서블릿을 설정한다. Tomcat이 시작할 때 이 클래스를 찾아 실행한다
public class WebAppInitializer extends AbstractAnnotationConfigDispatcherServletInitializer { // WebApplicationInitializer 구현
    
    // 웹과 상관없는 공통 설정
    @Override
    protected Class<?>[] getRootConfigClasses() {
        return new Class<?>[] { RootConfig.class, JpaConfig.class };
    }
    
    // 웹 설정
    @Override
    protected Class<?>[] getServletConfigClasses() {
        return new Class<?>[] { WebConfig.class };
    }
    
    // DispatcherServlet이 어떤 주소를 받을지 설정
    @Override
    protected String[] getServletMappings() {
        return new String[] { "/" }; // 전부 
    }
    
    // UTF-8 필터 등록. true는 요청·응답 모두 UTF-8로 강제 (한글 깨짐 방지)
    @Override
    protected Filter[] getServletFilters() {
        return new Filter[] { new CharacterEncodingFilter("UTF-8", true) };
    }
}