package com.inzent.taskhistory.controller.api;

import com.inzent.taskhistory.common.LoginCheckInterceptor;
import com.inzent.taskhistory.common.PageResponse;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.dto.request.*;
import com.inzent.taskhistory.dto.response.*;
import com.inzent.taskhistory.service.RequestService;
import com.inzent.taskhistory.service.TaskService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskApiController {

    private final TaskService taskService;
    private final RequestService requestService;

    // 업무 목록 조회 (회원)
    @GetMapping
    public PageResponse<TaskListResponse> list(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                               @RequestParam(defaultValue = "1") @Min(1) int page,
                                               TaskSearchCondition condition) {
        // 화면의 page는 1부터, Spring Data는 0부터라 1을 뺀다. 한 페이지 10개
        Pageable pageable = PageRequest.of(page - 1, 10);
        return taskService.list(loginMember, condition, pageable);
    }

    // 업무 상세 조회 (회원)
    @GetMapping("/{taskId}")
    public TaskDetailResponse detail(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                     @PathVariable Long taskId) {
        return taskService.getDetail(taskId, loginMember);
    }

    // 업무 등록 (회원)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IdResponse create(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                             @Valid @RequestBody TaskCreateRequest request) {
        return new IdResponse(taskService.create(loginMember.getId(), request));
    }

    // 업무 수정 (작성자, 관리자)
    @PatchMapping("/{taskId}")
    public TaskDetailResponse update(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                     @PathVariable Long taskId,
                                     @Valid @RequestBody TaskUpdateRequest request) {
        return taskService.update(taskId, loginMember, request);
    }

    // 업무 삭제 (작성자, 관리자)
    @DeleteMapping("/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                       @PathVariable Long taskId) {
        taskService.delete(taskId, loginMember);
    }

    // 히스토리 삭제 요청 (작성자)
    @PostMapping("/{taskId}/histories/{historyId}/delete-requests")
    @ResponseStatus(HttpStatus.CREATED)
    public RequestIdResponse requestHistoryDelete(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                                  @PathVariable Long taskId,
                                                  @PathVariable Long historyId,
                                                  @Valid @RequestBody HistoryDeleteRequestCreateRequest request) {
        return requestService.requestHistoryDelete(loginMember.getId(), taskId, historyId, request);
    }
}