package com.inzent.taskhistory.common;

// 비밀번호 제한. 회원가입과 비밀번호 변경이 같은 규칙을 쓰도록 한 곳에 모았다
// 어노테이션(@Size, @Pattern)에는 상수만 넣을 수 있어서 static final로 둔다
public class PasswordPolicy {

    // 길이 제한. 72자는 BCrypt가 읽는 최대 길이 (넘는 부분은 무시돼서 막는다)
    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 72;
    public static final String LENGTH_MESSAGE = "비밀번호는 8자 이상 72자 이하여야 합니다.";

    // 영문 포함: 앞뒤에 아무 글자(.*)가 있고, 어딘가에 영문 한 글자
    public static final String LETTER_REGEX = ".*[A-Za-z].*";
    public static final String LETTER_MESSAGE = "비밀번호에 영문이 하나 이상 있어야 합니다.";

    // 숫자 포함
    public static final String DIGIT_REGEX = ".*[0-9].*";
    public static final String DIGIT_MESSAGE = "비밀번호에 숫자가 하나 이상 있어야 합니다.";

    // 특수문자 포함: 영문도 숫자도 아닌 글자
    public static final String SPECIAL_REGEX = ".*[^A-Za-z0-9].*";
    public static final String SPECIAL_MESSAGE = "비밀번호에 특수문자가 하나 이상 있어야 합니다.";
}
