package com.inzent.taskhistory.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SubtaskCreateRequest(
        @NotBlank @Size(max = 200)
        String title,

        Long assigneeId,     // 없으면 추가하는 사람

        String content       // 선택
) {
}
