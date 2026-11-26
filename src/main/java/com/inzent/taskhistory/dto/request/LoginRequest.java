package com.inzent.taskhistory.dto.request;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank String employeeNo,
        @NotBlank String password
) {
}