package com.inzent.taskhistory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RoleRequestCreateRequest(
        @NotBlank @Size(max = 500)
        String reason
) {
}