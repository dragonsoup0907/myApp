package com.inzent.taskhistory.dto;

import com.inzent.taskhistory.domain.RequestType;

public record RoleRequestResponse(Long requestId, RequestType type) {
}