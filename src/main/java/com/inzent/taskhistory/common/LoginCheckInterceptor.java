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
public class LoginCheckInterceptor implements HandlerInterceptor {

    public static final String LOGIN_MEMBER_ID = "loginMemberId"; // 세션: 회원 id만 저장 (I-12)
    public static final String LOGIN_MEMBER = "loginMember";       // 요청: 이번 요청에서 조회한 회원

    private final MemberRepository memberRepository;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        Member member = findLoginMember(request);

        if (member == null) {
            // API는 401 JSON, 화면은 로그인 화면으로 이동 (COM-08)
            if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
                throw new BusinessException(ErrorCode.UNAUTHENTICATED);
            }
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }

        if (isAdminOnly(handler) && !member.isAdmin()) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        request.setAttribute(LOGIN_MEMBER, member);
        return true;
    }

    // 세션의 회원 id로 매 요청 회원을 조회한다. 권한·팀 변경이 바로 반영된다 (I-12)
    private Member findLoginMember(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Long memberId = (Long) session.getAttribute(LOGIN_MEMBER_ID);
        if (memberId == null) {
            return null;
        }
        return memberRepository.findById(memberId).orElse(null);
    }

    private boolean isAdminOnly(Object handler) {
        return handler instanceof HandlerMethod method
                && (method.hasMethodAnnotation(AdminOnly.class)
                || method.getBeanType().isAnnotationPresent(AdminOnly.class));
    }
}