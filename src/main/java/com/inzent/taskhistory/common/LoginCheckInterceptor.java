package com.inzent.taskhistory.common;

import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.repository.MemberRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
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
            // API 요청은 401 JSON (화면 JS가 받아서 로그인 화면으로 보낸다)
            if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
                throw new BusinessException(ErrorCode.UNAUTHENTICATED);
            }
            // 페이지 요청은 로그인 화면으로 이동
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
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
        
        // 세션에는 id만 두고 매번 DB에서 조회한다. 이름·이메일을 바꾸면 바로 반영되고 세션이 가벼워진다
        return memberRepository.findById(memberId).orElse(null);
    }
}
