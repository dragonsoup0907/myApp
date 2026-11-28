package com.inzent.taskhistory.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// 스페이스 만들기, 이름 변경
public record SpaceNameRequest(
        @NotBlank @Size(max = 100)
        String name
) {
}
