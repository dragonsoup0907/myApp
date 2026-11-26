package com.inzent.taskhistory.controller;

import com.inzent.taskhistory.common.LoginCheckInterceptor;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.dto.IdResponse;
import com.inzent.taskhistory.dto.TaskCreateRequest;
import com.inzent.taskhistory.dto.TaskDetailResponse;
import com.inzent.taskhistory.dto.TaskUpdateRequest;
import com.inzent.taskhistory.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskApiController {

    private final TaskService taskService;

    // 업무 등록 (회원)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IdResponse create(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                             @Valid @RequestBody TaskCreateRequest request) {
        return new IdResponse(taskService.create(loginMember.getId(), request));
    }

    // API-12 업무 상세 조회 (회원)
    @GetMapping("/{taskId}")
    public TaskDetailResponse detail(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                     @PathVariable Long taskId) {
        return taskService.getDetail(taskId, loginMember);
    }

    // API-14 업무 수정 (작성자, 관리자)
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
}