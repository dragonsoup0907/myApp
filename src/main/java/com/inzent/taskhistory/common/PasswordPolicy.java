package com.inzent.taskhistory.common;

// 회원가입, 비밀번호 수정 둘다 사용하기에 따로 뺌
// 비밀번호 규칙: 8~72자, 영문·숫자·특수문자를 각각 하나 이상 포함. 72자 제한은 bcrypt의 입력 한도
public final class PasswordPolicy {

    // 길이
    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 72;
    public static final String LENGTH_MESSAGE = "비밀번호는 8자 이상 72자 이하여야 합니다.";

    // 영문 포함: 앞뒤에 아무 글자(.*)가 있고, 가운데 영문 한 글자
    public static final String LETTER_REGEX = ".*[A-Za-z].*";
    public static final String LETTER_MESSAGE = "비밀번호에 영문이 하나 이상 있어야 합니다.";

    // 숫자 포함
    public static final String DIGIT_REGEX = ".*[0-9].*";
    public static final String DIGIT_MESSAGE = "비밀번호에 숫자가 하나 이상 있어야 합니다.";

    // 특수문자 포함: [^...]는 "괄호 안의 것이 아닌 글자", 즉 영문도 숫자도 아닌 글자
    public static final String SPECIAL_REGEX = ".*[^A-Za-z0-9].*";
    public static final String SPECIAL_MESSAGE = "비밀번호에 특수문자가 하나 이상 있어야 합니다.";

    private PasswordPolicy() {}
}
