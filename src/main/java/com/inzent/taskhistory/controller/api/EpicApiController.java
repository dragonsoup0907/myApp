package com.inzent.taskhistory.controller.api;

import com.inzent.taskhistory.common.LoginCheckInterceptor;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.dto.request.EpicCreateRequest;
import com.inzent.taskhistory.dto.request.EpicUpdateRequest;
import com.inzent.taskhistory.dto.response.EpicResponse;
import com.inzent.taskhistory.service.EpicService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class EpicApiController {

    private final EpicService epicService;

    // 에픽 목록·검색 (멤버)
    @GetMapping("/spaces/{spaceId}/epics")
    public List<EpicResponse> list(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                   @PathVariable Long spaceId,
                                   @RequestParam(required = false) String keyword) {
        return epicService.list(spaceId, loginMember, keyword);
    }

    // 에픽 등록 (멤버)
    @PostMapping("/spaces/{spaceId}/epics")
    @ResponseStatus(HttpStatus.CREATED) // 201 Created
    public EpicResponse create(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                               @PathVariable Long spaceId,
                               @Valid @RequestBody EpicCreateRequest request) {
        return epicService.create(spaceId, loginMember, request);
    }

    // 에픽 수정 (멤버)
    @PatchMapping("/epics/{epicId}")
    @ResponseStatus(HttpStatus.NO_CONTENT) // 204 NO_CONTENT
    public void update(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                       @PathVariable Long epicId,
                       @Valid @RequestBody EpicUpdateRequest request) {
        epicService.update(epicId, loginMember, request);
    }

    // 에픽 삭제 (멤버, 업무가 없을 때만)
    @DeleteMapping("/epics/{epicId}")
    @ResponseStatus(HttpStatus.NO_CONTENT) // 204 NO_CONTENT
    public void delete(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                       @PathVariable Long epicId) {
        epicService.delete(epicId, loginMember);
    }
}
