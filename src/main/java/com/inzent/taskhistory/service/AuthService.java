package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.EmailNormalizer;
import com.inzent.taskhistory.common.ErrorCode;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.dto.request.LoginRequest;
import com.inzent.taskhistory.dto.response.LoginResponse;
import com.inzent.taskhistory.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    // 로그인
    @Transactional(noRollbackFor = BusinessException.class) // 로그인 실패해도 실패 횟수와 잠금 시각은 저장해야 하므로 BusinessException은 롤백하지 않음
    public LoginResponse login(LoginRequest request) {
        // 이메일로 회원 찾기 (대소문자 무시)
        Member member = memberRepository.findByEmail(EmailNormalizer.normalize(request.email())).orElse(null);

        // 없는 경우
        if (member == null) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }

        // 잠금 기간 확인
        LocalDateTime now = LocalDateTime.now();
        member.releaseExpiredLock(now);

        // 계정 잠긴 경우
        if (member.isLocked(now)) {
            throw new BusinessException(ErrorCode.ACCOUNT_LOCKED);
        }

        // 비밀번호 틀린 경우
        if (!passwordEncoder.matches(request.password(), member.getPassword())) {
            // 잠금처리
            member.loginFailed(now); // 실패+1
            // 이번 실패로 5회가 되면 바로 잠금 안내
            if (member.isLocked(now)) {
                throw new BusinessException(ErrorCode.ACCOUNT_LOCKED);
            }
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }

        // 실패 기록 지우기
        member.clearLoginFailure();
        return LoginResponse.from(member);
    }
}
