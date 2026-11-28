package com.inzent.taskhistory.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// PATCH: 보낸 항목만 바꾼다. 내용을 빈 글자로 보내면 지운다
public record SubtaskUpdateRequest(
        @Size(max = 200) @Pattern(regexp = ".*\\S.*", message = "공백일 수 없습니다.")
        String title,

        Boolean done,
        Long assigneeId,
        String content
) {
}
