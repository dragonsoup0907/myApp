package com.inzent.taskhistory.common;

// 비밀번호 규칙: 8자 이상, 영문·숫자·특수문자 포함. 72자 제한은 bcrypt의 입력 한도 (MEM-01)
public final class PasswordPolicy {

    public static final String REGEX = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,72}$";
    public static final String MESSAGE = "비밀번호는 8자 이상이며 영문, 숫자, 특수문자를 포함해야 합니다.";

    private PasswordPolicy() {
    }
}