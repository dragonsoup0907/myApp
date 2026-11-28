package com.inzent.taskhistory.dto.request;

import com.inzent.taskhistory.domain.Importance;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record TaskCreateRequest(
        @NotBlank @Size(max = 200)
        String title,

        @NotBlank
        String content,

        @NotNull
        Importance importance,

        @NotNull
        LocalDate dueDate,   // yyyy-MM-dd

        @NotNull
        Long epicId,

        Long assigneeId,     // 없으면 작성자

        @Valid
        List<SubtaskItem> subtasks
) {

    // 함께 등록할 하위 작업. 담당자가 없으면 작성자
    public record SubtaskItem(
            @NotBlank @Size(max = 200)
            String title,

            Long assigneeId
    ) {
    }
}
