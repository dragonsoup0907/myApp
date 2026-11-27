package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.ErrorCode;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.domain.Team;
import com.inzent.taskhistory.dto.request.ChangePasswordRequest;
import com.inzent.taskhistory.dto.request.SignupRequest;
import com.inzent.taskhistory.dto.request.UpdateProfileRequest;
import com.inzent.taskhistory.dto.response.MemberResponse;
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

    // 회원가입: 중복 확인 → 팀 확인 → bcrypt 해시 후 저장
    @Transactional
    public Long signup(SignupRequest request) {
        // 사원번호 중복
        if (memberRepository.existsByEmployeeNo(request.employeeNo())) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMPLOYEE_NO);
        }
        // 이메일 중복
        if (memberRepository.existsByEmail(request.email())) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
        
        // team Dto > team entity
        Team team = Team.from(request.team());
        
        // 비밀번호 암호화해서 저장
        Member member = new Member(request.employeeNo(), passwordEncoder.encode(request.password()),
                request.name(), request.email(), team);
        return memberRepository.save(member).getId();
    }

    // 개인정보 수정
    @Transactional
    public MemberResponse updateProfile(Long memberId, UpdateProfileRequest request) {
        Member member = findMember(memberId);
        // 이메일을 바꿀 때만 중복 확인 
        if (request.email() != null && !request.email().equals(member.getEmail())
                && memberRepository.existsByEmail(request.email())) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
        member.updateProfile(request.name(), request.email());
        return MemberResponse.from(member);
    }

    // 비밀번호 변경
    @Transactional
    public void changePassword(Long memberId, ChangePasswordRequest request) {
        Member member = findMember(memberId);
        // 현재 비밀번호 맞는지 확인
        if (!passwordEncoder.matches(request.currentPassword(), member.getPassword())) {
            throw new BusinessException(ErrorCode.INVALID_CURRENT_PASSWORD);
        }
        member.changePassword(passwordEncoder.encode(request.newPassword()));
    }

    // 계정 잠금 해제 (관리자).
    @Transactional
    public void unlock(String employeeNo) {
        Member member = memberRepository.findByEmployeeNo(employeeNo).orElse(null);
        // 없는 사용자인 경우
        if (member == null) {
            throw new BusinessException(ErrorCode.MEMBER_NOT_FOUND);
        }
        // 로그인 시도 횟수 초기화
        member.clearLoginFailure();
    }
    
    // 회원 조회
    private Member findMember(Long memberId) {
        Member member = memberRepository.findById(memberId).orElse(null);
        if (member == null) {
            throw new BusinessException(ErrorCode.MEMBER_NOT_FOUND);
        }
        return member;
    }
}