package com.inzent.taskhistory.dto.request;

import com.inzent.taskhistory.domain.Importance;
import com.inzent.taskhistory.domain.TaskStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

// PATCH: 보낸 항목만 바꾼다. 보냈다면 빈 값은 안 된다
public record TaskUpdateRequest(
        @Size(max = 200) @Pattern(regexp = ".*\\S.*", message = "공백일 수 없습니다.")
        String title,

        @Pattern(regexp = "(?s).*\\S.*", message = "공백일 수 없습니다.")
        String content,

        Importance importance,
        LocalDate dueDate,

        @Min(0) @Max(100)
        Integer progress,

        TaskStatus status,

        @Size(max = 500)
        String reason
) {
}