package com.inzent.taskhistory.controller.api;

import com.inzent.taskhistory.common.LoginCheckInterceptor;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.dto.request.InviteRequest;
import com.inzent.taskhistory.dto.request.OwnerChangeRequest;
import com.inzent.taskhistory.dto.request.SpaceNameRequest;
import com.inzent.taskhistory.dto.response.IdResponse;
import com.inzent.taskhistory.dto.response.SpaceListResponse;
import com.inzent.taskhistory.dto.response.SpaceMemberResponse;
import com.inzent.taskhistory.dto.response.SpaceResponse;
import com.inzent.taskhistory.service.SpaceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/spaces")
@RequiredArgsConstructor
public class SpaceApiController {

    private final SpaceService spaceService;

    // 내 스페이스 목록 (회원)
    @GetMapping // 200 OK
    public List<SpaceListResponse> list(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember) {
        return spaceService.list(loginMember);
    }

    // 스페이스 만들기 (회원)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED) // 204 NO_CONTENT
    public IdResponse create(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                             @Valid @RequestBody SpaceNameRequest request) {
        return new IdResponse(spaceService.create(loginMember, request.name()));
    }

    // 스페이스 정보 (멤버)
    @GetMapping("/{spaceId}") // 200 OK
    public SpaceResponse get(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                             @PathVariable Long spaceId) {
        return spaceService.get(spaceId, loginMember);
    }

    // 이름 변경 (주인)
    @PatchMapping("/{spaceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT) // 204 NO_CONTENT
    public void rename(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                       @PathVariable Long spaceId,
                       @Valid @RequestBody SpaceNameRequest request) {
        spaceService.rename(spaceId, loginMember, request.name());
    }

    // 스페이스 영구 삭제 (주인)
    @DeleteMapping("/{spaceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT) // 204 NO_CONTENT
    public void delete(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                       @PathVariable Long spaceId) {
        spaceService.delete(spaceId, loginMember);
    }

    // 멤버 목록 (멤버)
    @GetMapping("/{spaceId}/members") // 200 OK
    public List<SpaceMemberResponse> members(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                             @PathVariable Long spaceId) {
        return spaceService.members(spaceId, loginMember);
    }

    // 이메일로 초대 (주인)
    @PostMapping("/{spaceId}/members")
    @ResponseStatus(HttpStatus.CREATED) // 201 CREATED
    public SpaceMemberResponse invite(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                      @PathVariable Long spaceId,
                                      @Valid @RequestBody InviteRequest request) {
        return spaceService.invite(spaceId, loginMember, request.email());
    }

    // 스스로 나가기 (멤버). "/members/{memberId}"보다 먼저 맞도록 주소를 따로 둔다
    @DeleteMapping("/{spaceId}/members/me")
    @ResponseStatus(HttpStatus.NO_CONTENT) // 204 NO_CONTENT
    public void leave(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                      @PathVariable Long spaceId) {
        spaceService.leave(spaceId, loginMember);
    }

    // 내보내기 (주인)
    @DeleteMapping("/{spaceId}/members/{memberId:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT) // 204 NO_CONTENT
    public void kick(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                     @PathVariable Long spaceId,
                     @PathVariable Long memberId) {
        spaceService.kick(spaceId, memberId, loginMember);
    }

    // 주인 넘기기 (주인)
    @PatchMapping("/{spaceId}/owner")
    @ResponseStatus(HttpStatus.NO_CONTENT) // 204 NO_CONTENT
    public void changeOwner(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                            @PathVariable Long spaceId,
                            @Valid @RequestBody OwnerChangeRequest request) {
        spaceService.changeOwner(spaceId, loginMember, request.memberId());
    }
}
