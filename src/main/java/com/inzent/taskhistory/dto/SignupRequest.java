package com.inzent.taskhistory.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank @Size(max = 20)
        String employeeNo,

        // 8자 이상, 영문·숫자·특수문자 포함. 72자 제한은 bcrypt의 입력 한도
        @NotBlank
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,72}$",
                message = "비밀번호는 8자 이상이며 영문, 숫자, 특수문자를 포함해야 합니다.")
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