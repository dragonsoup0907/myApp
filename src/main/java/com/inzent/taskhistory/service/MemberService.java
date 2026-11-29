package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.EmailNormalizer;
import com.inzent.taskhistory.common.ErrorCode;
import com.inzent.taskhistory.domain.Member;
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

    // 회원가입
    @Transactional
    public Long signup(SignupRequest request) {
        // 이메일 처리
        String email = EmailNormalizer.normalize(request.email());

        // 이메일 중복 확인
        if (memberRepository.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }

        // 비밀번호 암호화
        Member member = new Member(passwordEncoder.encode(request.password()), request.name(), email);
        
        // 회원가입
        return memberRepository.save(member).getId();
    }

    // 개인정보 수정
    @Transactional
    public MemberResponse updateProfile(Long memberId, UpdateProfileRequest request) {
        Member member = findMember(memberId);
        
        String email = EmailNormalizer.normalize(request.email());

        // 이메일이 수정되었는지 확인
        if (email != null && !email.equals(member.getEmail())) {
            // 비밀번호 수정되었는지 확인
            if (request.currentPassword() == null
                    || !passwordEncoder.matches(request.currentPassword(), member.getPassword())) {
                throw new BusinessException(ErrorCode.INVALID_CURRENT_PASSWORD);
            }
            // 존재하는 이메인지 확인
            if (memberRepository.existsByEmail(email)) {
                throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
            }
        }
        
        // 개인정보 수정
        member.updateProfile(request.name(), email);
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

        // 비밀번호 변경
        member.changePassword(passwordEncoder.encode(request.newPassword()));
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
