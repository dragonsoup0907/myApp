package com.inzent.taskhistory.controller.api;

import com.inzent.taskhistory.common.LoginCheckInterceptor;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.dto.request.SubtaskCreateRequest;
import com.inzent.taskhistory.dto.request.SubtaskUpdateRequest;
import com.inzent.taskhistory.dto.response.SubtaskDetailResponse;
import com.inzent.taskhistory.dto.response.TaskDetailResponse;
import com.inzent.taskhistory.service.SubtaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

// 하위 작업 API. 수정·추가·삭제는 업무 상세 전체를 돌려줘서 화면이 진행도·상태·히스토리를 한 번에 다시 그린다
// (하위 작업 하나가 바뀌어도 업무의 진행도·상태가 같이 바뀌기 때문)
@RestController
@RequestMapping("/api/tasks/{taskId}/subtasks")
@RequiredArgsConstructor
public class SubtaskApiController {

    private final SubtaskService subtaskService;

    // 하위 작업 추가 (멤버)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED) // 201 CREATED
    public TaskDetailResponse add(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                  @PathVariable Long taskId,
                                  @Valid @RequestBody SubtaskCreateRequest request) {
        return subtaskService.add(taskId, loginMember, request);
    }

    // 하위 작업 상세 (멤버)
    @GetMapping("/{subtaskId}") // 200 OK
    public SubtaskDetailResponse detail(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                        @PathVariable Long taskId,
                                        @PathVariable Long subtaskId) {
        return subtaskService.getDetail(taskId, subtaskId, loginMember);
    }

    // 하위 작업 수정: 제목, 내용, 완료 여부, 담당자 (멤버)
    @PatchMapping("/{subtaskId}")  // 200 OK
    public TaskDetailResponse update(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                     @PathVariable Long taskId,
                                     @PathVariable Long subtaskId,
                                     @Valid @RequestBody SubtaskUpdateRequest request) {
        return subtaskService.update(taskId, subtaskId, loginMember, request);
    }

    // 하위 작업 삭제 (멤버)
    @DeleteMapping("/{subtaskId}") // 200 OK
    public TaskDetailResponse delete(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                     @PathVariable Long taskId,
                                     @PathVariable Long subtaskId) {
        return subtaskService.delete(taskId, subtaskId, loginMember);
    }
}
