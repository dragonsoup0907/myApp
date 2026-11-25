package com.inzent.taskhistory.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

// errors는 입력값 검증 실패(400)일 때만 응답에 포함한다
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(String code, String message, List<FieldError> errors) {

    public record FieldError(String field, String reason) {
    }

    public static ErrorResponse of(ErrorCode errorCode, List<FieldError> errors) {
        return new ErrorResponse(errorCode.name(), errorCode.getMessage(), errors);
    }
}