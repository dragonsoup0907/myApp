package com.inzent.taskhistory.common;

import lombok.Getter;

// 예상된 에러 처리
@Getter
public class BusinessException extends RuntimeException { // unchecked exception 상속

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage()); // e.getMessage()가 사용가능해져서 예외 자체가 메시지를 갖게 됨
        this.errorCode = errorCode;
    }
}