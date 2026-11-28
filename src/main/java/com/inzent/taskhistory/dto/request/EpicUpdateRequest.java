package com.inzent.taskhistory.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// PATCH: 보낸 항목만 바꾼다. 설명을 빈 글자로 보내면 지운다
public record EpicUpdateRequest(
        @Size(max = 100) @Pattern(regexp = ".*\\S.*", message = "공백일 수 없습니다.")
        String name,

        @Size(max = 1000)
        String description
) {
}
