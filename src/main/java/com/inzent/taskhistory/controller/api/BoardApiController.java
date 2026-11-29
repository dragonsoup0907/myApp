package com.inzent.taskhistory.controller.api;

import com.inzent.taskhistory.common.LoginCheckInterceptor;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.dto.request.BoardSearchCondition;
import com.inzent.taskhistory.dto.response.BoardResponse;
import com.inzent.taskhistory.service.BoardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/spaces/{spaceId}/board")
@RequiredArgsConstructor
public class BoardApiController {

    private final BoardService boardService;

    // 보드 조회 (멤버). 상태 변경은 업무 수정 API(PATCH /api/tasks/{id})를 쓴다
    // 상태 변경용 API를 따로 만들지 않아야 진행도 계산·히스토리 규칙이 한 곳(Task.update)에만 있게 된다
    @GetMapping
    public BoardResponse board(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                               @PathVariable Long spaceId,
                               BoardSearchCondition condition) {
        return boardService.board(spaceId, loginMember, condition);
    }
}
