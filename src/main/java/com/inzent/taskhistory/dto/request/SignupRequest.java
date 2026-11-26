package com.inzent.taskhistory.dto.request;

import com.inzent.taskhistory.common.PasswordPolicy;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank @Size(max = 20)
        String employeeNo,

        // 8~72자, 영문·숫자·특수문자 각각 하나 이상. 72자 제한은 bcrypt의 입력 한도
        @NotBlank
        @Size(min = PasswordPolicy.MIN_LENGTH, max = PasswordPolicy.MAX_LENGTH, message = PasswordPolicy.LENGTH_MESSAGE)
        @Pattern(regexp = PasswordPolicy.LETTER_REGEX, message = PasswordPolicy.LETTER_MESSAGE)
        @Pattern(regexp = PasswordPolicy.DIGIT_REGEX, message = PasswordPolicy.DIGIT_MESSAGE)
        @Pattern(regexp = PasswordPolicy.SPECIAL_REGEX, message = PasswordPolicy.SPECIAL_MESSAGE)
        String password,

        @NotBlank @Size(max = 50)
        String name,

        @NotBlank @Email @Size(max = 255)
        String email,

        // enum이 아닌 문자열로 받는다. 없는 팀이면 INVALID_TEAM으로 응답하기 위해서다 (API 명세)
        @NotBlank
        String team
) {
}