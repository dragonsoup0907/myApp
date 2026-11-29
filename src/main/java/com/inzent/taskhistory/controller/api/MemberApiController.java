package com.inzent.taskhistory.controller.api;

import com.inzent.taskhistory.common.LoginCheckInterceptor;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.dto.request.ChangePasswordRequest;
import com.inzent.taskhistory.dto.request.SignupRequest;
import com.inzent.taskhistory.dto.request.UpdateProfileRequest;
import com.inzent.taskhistory.dto.response.IdResponse;
import com.inzent.taskhistory.dto.response.MemberResponse;
import com.inzent.taskhistory.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberApiController {

    private final MemberService memberService;

    // 회원가입 (비회원)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED) // 204 NO_CONTENT
    public IdResponse signup(@Valid @RequestBody SignupRequest request) {
        return new IdResponse(memberService.signup(request));
    }

    // 내 정보 조회 (회원)
    @GetMapping("/me") // 200 OK
    public MemberResponse me(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember) {
        return MemberResponse.from(loginMember);
    }

    // 개인정보 수정 (회원, 본인만)
    @PatchMapping("/me") // 200 OK
    public MemberResponse updateProfile(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                        @Valid @RequestBody UpdateProfileRequest request) {
        return memberService.updateProfile(loginMember.getId(), request);
    }

    // 비밀번호 변경 (회원)
    @PatchMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT) // 204 NO_CONTENT
    public void changePassword(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                               @Valid @RequestBody ChangePasswordRequest request) {
        memberService.changePassword(loginMember.getId(), request);
    }
}
