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
    NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 주소를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식입니다."),

    // 회원
    INVALID_CURRENT_PASSWORD(HttpStatus.BAD_REQUEST, "현재 비밀번호가 일치하지 않습니다."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 일치하지 않습니다."),
    MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND, "가입하지 않은 이메일입니다."),
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 사용 중인 이메일입니다."),
    ACCOUNT_LOCKED(HttpStatus.LOCKED, "로그인 5회 실패로 계정이 잠겼습니다. 15분 후 자동으로 해제됩니다."),

    // 스페이스
    SPACE_NOT_FOUND(HttpStatus.NOT_FOUND, "스페이스를 찾을 수 없습니다."),
    ALREADY_SPACE_MEMBER(HttpStatus.CONFLICT, "이미 스페이스 멤버입니다."),
    NOT_SPACE_MEMBER(HttpStatus.BAD_REQUEST, "스페이스 멤버만 고를 수 있습니다."),
    OWNER_CANNOT_LEAVE(HttpStatus.CONFLICT, "주인은 나가거나 내보낼 수 없습니다. 먼저 다른 멤버에게 주인을 넘기세요."),

    // 에픽
    EPIC_NOT_FOUND(HttpStatus.NOT_FOUND, "에픽을 찾을 수 없습니다."),
    DUPLICATE_EPIC_NAME(HttpStatus.CONFLICT, "같은 이름의 에픽이 있습니다."),
    EPIC_NOT_EMPTY(HttpStatus.CONFLICT, "업무를 다른 에픽으로 옮긴 뒤 삭제하세요."),

    // 업무
    INVALID_DUE_DATE(HttpStatus.BAD_REQUEST, "마감일은 오늘 이후 날짜만 입력할 수 있습니다."),
    REASON_REQUIRED(HttpStatus.BAD_REQUEST, "마감일을 바꿀 때는 변경 사유가 필요합니다."),
    TASK_NOT_FOUND(HttpStatus.NOT_FOUND, "업무를 찾을 수 없습니다."),
    TASK_CONFLICT(HttpStatus.CONFLICT, "다른 사람이 먼저 수정했습니다. 새로고침 후 다시 시도하세요."),
    SUBTASK_NOT_FOUND(HttpStatus.NOT_FOUND, "하위 작업을 찾을 수 없습니다.");

    private final HttpStatus status;
    private final String message;
}
