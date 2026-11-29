package com.inzent.taskhistory.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

// 요청값 검증 실패(400)일 때만 응답에 검증 실패한 입력필드와 실패이유 포함한다
@JsonInclude(JsonInclude.Include.NON_NULL) // 값이 null인 경우 JSON에 넣지 않기
public record ErrorResponse(String code, String message, List<FieldError> errors) {

    // 각 필드마다 실패이유 저장
    public record FieldError(String field, String reason) {
    }

    // ErrorCode, List<FieldError> errors를 ErrorResponse로 변환
    public static ErrorResponse of(ErrorCode errorCode, List<FieldError> errors) {
        return new ErrorResponse(errorCode.name(), errorCode.getMessage(), errors);
    }
}