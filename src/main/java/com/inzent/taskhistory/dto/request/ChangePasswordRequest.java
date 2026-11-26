package com.inzent.taskhistory.dto.request;

import com.inzent.taskhistory.common.PasswordPolicy;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank
        String currentPassword,

        // 8~72자, 영문·숫자·특수문자 각각 하나 이상
        @NotBlank
        @Size(min = PasswordPolicy.MIN_LENGTH, max = PasswordPolicy.MAX_LENGTH, message = PasswordPolicy.LENGTH_MESSAGE)
        @Pattern(regexp = PasswordPolicy.LETTER_REGEX, message = PasswordPolicy.LETTER_MESSAGE)
        @Pattern(regexp = PasswordPolicy.DIGIT_REGEX, message = PasswordPolicy.DIGIT_MESSAGE)
        @Pattern(regexp = PasswordPolicy.SPECIAL_REGEX, message = PasswordPolicy.SPECIAL_MESSAGE)
        String newPassword
) {
}