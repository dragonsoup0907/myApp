package com.inzent.taskhistory.dto.request;

import com.inzent.taskhistory.domain.Importance;
import com.inzent.taskhistory.domain.TaskStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

// PATCH: 보낸 항목만 바꾼다. 보냈다면 빈 값은 안 된다. version은 화면이 받은 업무 버전
public record TaskUpdateRequest(
        @Size(max = 200) @Pattern(regexp = ".*\\S.*", message = "공백일 수 없습니다.")
        String title,

        @Pattern(regexp = "(?s).*\\S.*", message = "공백일 수 없습니다.")
        String content,

        Importance importance,
        LocalDate dueDate,
        TaskStatus status,
        Long epicId,
        Long assigneeId,

        @Size(max = 500)
        String reason,

        @NotNull
        Integer version
) {
}
