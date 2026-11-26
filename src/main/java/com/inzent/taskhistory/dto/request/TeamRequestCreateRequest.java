package com.inzent.taskhistory.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TeamRequestCreateRequest(
        // 회원가입처럼 문자열로 받아서 없는 팀이면 INVALID_TEAM으로 응답한다
        @NotBlank
        String team,

        @NotBlank @Size(max = 500)
        String reason
) {
}