package com.inzent.taskhistory.dto.request;

import jakarta.validation.constraints.NotNull;

public record OwnerChangeRequest(
        @NotNull
        Long memberId
) {
}
