package com.inzent.taskhistory.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EpicCreateRequest(
        @NotBlank @Size(max = 100)
        String name,

        @Size(max = 1000)
        String description
) {
}
