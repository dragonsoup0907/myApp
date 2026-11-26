package com.inzent.taskhistory.dto.request;

import com.inzent.taskhistory.domain.Importance;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TaskCreateRequest(
        @NotBlank @Size(max = 200)
        String title,

        @NotBlank
        String content,

        @NotNull
        Importance importance,

        @NotNull
        LocalDate dueDate   // yyyy-MM-dd
) {
}