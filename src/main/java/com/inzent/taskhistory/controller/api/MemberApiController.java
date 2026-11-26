package com.inzent.taskhistory.controller.api;

import com.inzent.taskhistory.common.AdminOnly;
import com.inzent.taskhistory.common.LoginCheckInterceptor;
import com.inzent.taskhistory.common.PageResponse;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.dto.request.*;
import com.inzent.taskhistory.dto.response.*;
import com.inzent.taskhistory.service.MemberService;
import com.inzent.taskhistory.service.RequestService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberApiController {

    private final MemberService memberService;
    private final RequestService requestService;

    // 회원가입 (비회원)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IdResponse signup(@Valid @RequestBody SignupRequest request) {
        return new IdResponse(memberService.signup(request));
    }

    // 내 정보 조회 (회원). 인터셉터가 이번 요청에서 조회한 회원을 그대로 쓴다
    @GetMapping("/me")
    public MemberResponse me(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember) {
        return MemberResponse.from(loginMember);
    }

    // 개인정보 수정 (회원, 본인만: URL로 id를 받지 않는다)
    @PatchMapping("/me")
    public MemberResponse updateProfile(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                        @Valid @RequestBody UpdateProfileRequest request) {
        return memberService.updateProfile(loginMember.getId(), request);
    }

    // 비밀번호 변경 (회원)
    @PatchMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                               @Valid @RequestBody ChangePasswordRequest request) {
        memberService.changePassword(loginMember.getId(), request);
    }

    // 관리자 권한 요청 (회원)
    @PostMapping("/me/role-requests")
    @ResponseStatus(HttpStatus.CREATED)
    public RoleRequestResponse requestRole(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                           @Valid @RequestBody RoleRequestCreateRequest request) {
        return requestService.requestRole(loginMember.getId(), request);
    }

    // 팀 변경 요청 (회원)
    @PostMapping("/me/team-requests")
    @ResponseStatus(HttpStatus.CREATED)
    public RequestIdResponse requestTeamChange(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                               @Valid @RequestBody TeamRequestCreateRequest request) {
        return requestService.requestTeamChange(loginMember.getId(), request);
    }

    // 내 요청 내역 (회원)
    @GetMapping("/me/requests")
    public PageResponse<MyRequestResponse> myRequests(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                                      @RequestParam(defaultValue = "1") @Min(1) int page) {
        return requestService.myRequests(loginMember.getId(), PageRequest.of(page - 1, 10));
    }

    // 계정 잠금 해제 (관리자)
    @AdminOnly
    @PostMapping("/{employeeNo}/unlock")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlock(@PathVariable String employeeNo) {
        memberService.unlock(employeeNo);
    }
}