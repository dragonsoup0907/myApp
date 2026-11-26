package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.ErrorCode;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.domain.Team;
import com.inzent.taskhistory.dto.SignupRequest;
import com.inzent.taskhistory.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    // API-02 회원가입: 중복 확인 → 팀 확인 → bcrypt 해시 후 저장 (MEM-01, COM-05)
    @Transactional
    public Long signup(SignupRequest request) {
        if (memberRepository.existsByEmployeeNo(request.employeeNo())) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMPLOYEE_NO);
        }
        if (memberRepository.existsByEmail(request.email())) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
        Team team = Team.from(request.team());

        Member member = new Member(request.employeeNo(), passwordEncoder.encode(request.password()),
                request.name(), request.email(), team);
        return memberRepository.save(member).getId();
    }
}