package com.inzent.taskhistory.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor // final 필드 생성자
public enum ErrorCode { // 에러 목록

    // 공통
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다."),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "권한이 없습니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류가 발생했습니다."),

    // 회원
    INVALID_TEAM(HttpStatus.BAD_REQUEST, "존재하지 않는 팀입니다."),
    SAME_TEAM(HttpStatus.BAD_REQUEST, "현재 팀과 같은 팀입니다."),
    INVALID_CURRENT_PASSWORD(HttpStatus.BAD_REQUEST, "현재 비밀번호가 일치하지 않습니다."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "사원번호 또는 비밀번호가 일치하지 않습니다."),
    MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다."),
    DUPLICATE_EMPLOYEE_NO(HttpStatus.CONFLICT, "이미 가입된 사원번호입니다."),
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 사용 중인 이메일입니다."),
    ACCOUNT_LOCKED(HttpStatus.LOCKED, "15분 후 자동으로 해제됩니다. 급한 경우 관리자에게 문의하세요."),

    // 업무
    INVALID_DUE_DATE(HttpStatus.BAD_REQUEST, "마감일은 오늘 이후 날짜만 입력할 수 있습니다."),
    REASON_REQUIRED(HttpStatus.BAD_REQUEST, "진행도를 낮추거나 마감일을 바꿀 때는 변경 사유가 필요합니다."),
    INVALID_PROGRESS_STATUS(HttpStatus.BAD_REQUEST, "진행도가 100 미만이면 완료 상태로 바꿀 수 없습니다."),
    TASK_NOT_FOUND(HttpStatus.NOT_FOUND, "업무를 찾을 수 없습니다."),
    HISTORY_NOT_FOUND(HttpStatus.NOT_FOUND, "히스토리를 찾을 수 없습니다."),
    TASK_NOT_DELETABLE(HttpStatus.CONFLICT, "대기중 상태인 업무만 삭제할 수 있습니다."),

    // 요청
    REQUEST_NOT_FOUND(HttpStatus.NOT_FOUND, "요청을 찾을 수 없습니다."),
    REQUEST_ALREADY_PENDING(HttpStatus.CONFLICT, "처리 대기 중인 요청이 있습니다."),
    REQUEST_ALREADY_DECIDED(HttpStatus.CONFLICT, "이미 처리된 요청입니다."),
    LAST_ADMIN(HttpStatus.CONFLICT, "마지막 관리자의 권한은 해제할 수 없습니다."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 주소를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식입니다.");

    private final HttpStatus status;
    private final String message;
}