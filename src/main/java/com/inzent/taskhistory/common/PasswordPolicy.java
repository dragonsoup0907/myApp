package com.inzent.taskhistory.common;

// 비밀번호 제한
public final class PasswordPolicy {

    // 길이 제한
    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 72;
    public static final String LENGTH_MESSAGE = "비밀번호는 8자 이상 72자 이하여야 합니다.";

    // 영문 포함
    public static final String LETTER_REGEX = ".*[A-Za-z].*";
    public static final String LETTER_MESSAGE = "비밀번호에 영문이 하나 이상 있어야 합니다.";

    // 숫자 포함
    public static final String DIGIT_REGEX = ".*[0-9].*";
    public static final String DIGIT_MESSAGE = "비밀번호에 숫자가 하나 이상 있어야 합니다.";

    // 특수문자 포함
    public static final String SPECIAL_REGEX = ".*[^A-Za-z0-9].*";
    public static final String SPECIAL_MESSAGE = "비밀번호에 특수문자가 하나 이상 있어야 합니다.";

    private PasswordPolicy() {}
}
