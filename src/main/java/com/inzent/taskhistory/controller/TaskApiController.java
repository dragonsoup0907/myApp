package com.inzent.taskhistory.controller;

import com.inzent.taskhistory.common.LoginCheckInterceptor;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.dto.IdResponse;
import com.inzent.taskhistory.dto.TaskCreateRequest;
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
}