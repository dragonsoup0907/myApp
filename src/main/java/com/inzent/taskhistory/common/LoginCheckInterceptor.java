package com.inzent.taskhistory.common;

import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.repository.MemberRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class LoginCheckInterceptor implements HandlerInterceptor { // 컨트롤러 실행전후 끼어들기

    public static final String LOGIN_MEMBER_ID = "loginMemberId"; 
    public static final String LOGIN_MEMBER = "loginMember";

    private final MemberRepository memberRepository;
    
    // 컨트롤러 실행 전
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        // 로그인한 회원정보 조회
        Member member = findLoginMember(request);
        
        // 로그인 안한 경우
        if (member == null) {
            // API 요청은 401 JSON
            if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
                throw new BusinessException(ErrorCode.UNAUTHENTICATED);
            }
            // 페이지 요청은 로그인 화면으로 이동
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }
        
        // 관리자 기능인데 관리자가 아닌 경우 예외처리
        if (isAdminOnly(handler) && !member.isAdmin()) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        
        // 회원정보 넘겨주기
        request.setAttribute(LOGIN_MEMBER, member);
        return true;
    }

    // 로그인한 회원 조회
    private Member findLoginMember(HttpServletRequest request) {
        // 세션 확인
        HttpSession session = request.getSession(false); // 세션이 없으면 NULL

        // 세션 없는 경우
        if (session == null) {
            return null;
        }

        // 세션에서 memberId 없는 경우
        Long memberId = (Long) session.getAttribute(LOGIN_MEMBER_ID);
        if (memberId == null) {
            return null;
        }
        
        // 세션의 memberId 활용해서 DB에서 사용자 정보 조회
        return memberRepository.findById(memberId).orElse(null);
    }
    
    // @AdminOnly 붙었나 확인
    private boolean isAdminOnly(Object handler) {
        // 컨트롤러 메서드가 아닌경우 false
        if (!(handler instanceof HandlerMethod)) {
            return false;
        }
        HandlerMethod method = (HandlerMethod) handler;

        // 메서드에 @AdminOnly가 붙었으면 true
        if (method.hasMethodAnnotation(AdminOnly.class)) {
            return true;
        }

        // 메서드가 들어 있는 컨트롤러 클래스에 @AdminOnly가 붙었는지
        Class<?> controllerClass = method.getBeanType();
        if (controllerClass.isAnnotationPresent(AdminOnly.class)) {
            return true;
        }

        return false;
    }
}