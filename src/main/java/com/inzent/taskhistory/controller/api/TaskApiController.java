package com.inzent.taskhistory.controller.api;

import com.inzent.taskhistory.common.LoginCheckInterceptor;
import com.inzent.taskhistory.common.PageResponse;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.dto.request.TaskCreateRequest;
import com.inzent.taskhistory.dto.request.TaskSearchCondition;
import com.inzent.taskhistory.dto.request.TaskUpdateRequest;
import com.inzent.taskhistory.dto.response.IdResponse;
import com.inzent.taskhistory.dto.response.MyTaskResponse;
import com.inzent.taskhistory.dto.response.TaskDetailResponse;
import com.inzent.taskhistory.dto.response.TaskListResponse;
import com.inzent.taskhistory.service.TaskService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TaskApiController {

    private final TaskService taskService;

    // 업무 목록 조회 (멤버)
    @GetMapping("/spaces/{spaceId}/tasks") // 200 OK
    public PageResponse<TaskListResponse> list(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                               @PathVariable Long spaceId,
                                               @RequestParam(defaultValue = "1") @Min(1) int page,
                                               TaskSearchCondition condition) {
        // 화면의 page는 1부터, Spring Data는 0부터라 1을 뺀다. 한 페이지 10개
        Pageable pageable = PageRequest.of(page - 1, 10);
        return taskService.list(spaceId, loginMember, condition, pageable);
    }

    // 업무 등록 (멤버)
    @PostMapping("/spaces/{spaceId}/tasks")
    @ResponseStatus(HttpStatus.CREATED) // 201 CREATED
    public IdResponse create(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                             @PathVariable Long spaceId,
                             @Valid @RequestBody TaskCreateRequest request) {
        return new IdResponse(taskService.create(spaceId, loginMember, request));
    }

    // 내 업무 (회원)
    @GetMapping("/tasks/mine") // 200 OK
    public PageResponse<MyTaskResponse> mine(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                             @RequestParam(defaultValue = "1") @Min(1) int page,
                                             @RequestParam(defaultValue = "false") boolean includeDone) {
        return taskService.mine(loginMember, includeDone, PageRequest.of(page - 1, 10));
    }

    // 업무 상세 조회 (멤버)
    // {taskId:\d+}: 숫자만 받는다. /tasks/mine 이 이 주소로 잘못 들어오지 않게
    @GetMapping("/tasks/{taskId:\\d+}") // 200 OK
    public TaskDetailResponse detail(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                     @PathVariable Long taskId) {
        return taskService.getDetail(taskId, loginMember);
    }

    // 업무 수정 (멤버)
    @PatchMapping("/tasks/{taskId:\\d+}") // 200 OK
    public TaskDetailResponse update(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                     @PathVariable Long taskId,
                                     @Valid @RequestBody TaskUpdateRequest request) {
        return taskService.update(taskId, loginMember, request);
    }

    // 업무 삭제 (멤버, 영구 삭제)
    @DeleteMapping("/tasks/{taskId:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT) // 204 NO_CONTENT
    public void delete(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                       @PathVariable Long taskId) {
        taskService.delete(taskId, loginMember);
    }
}
