package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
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
    // 실패해도 실패 횟수와 잠금 시각은 저장해야 하므로 BusinessException은 롤백하지 않는다
    @Transactional(noRollbackFor = BusinessException.class)
    public LoginResponse login(LoginRequest request) {
        // 사원번호가 없어도 비밀번호가 틀린 것과 같은 401 (계정 존재 여부 노출 방지)
        Member member = memberRepository.findByEmployeeNo(request.employeeNo())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));

        LocalDateTime now = LocalDateTime.now();
        member.releaseExpiredLock(now);
        if (member.isLocked(now)) {
            throw new BusinessException(ErrorCode.ACCOUNT_LOCKED);
        }

        if (!passwordEncoder.matches(request.password(), member.getPassword())) {
            member.loginFailed(now);
            // 이번 실패로 5회가 되면 바로 잠금 안내
            throw new BusinessException(member.isLocked(now) ? ErrorCode.ACCOUNT_LOCKED : ErrorCode.INVALID_CREDENTIALS);
        }

        member.clearLoginFailure();
        return LoginResponse.from(member);
    }
}