package com.inzent.taskhistory.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// PATCH: 보낸 항목만 바꾼다. 보냈다면 빈 값은 안 된다. 이메일을 바꿀 때는 현재 비밀번호가 필요하다
public record UpdateProfileRequest(
        @Size(max = 50) @Pattern(regexp = ".*\\S.*", message = "공백일 수 없습니다.")
        String name,

        @Email @Size(max = 255) @Pattern(regexp = ".*\\S.*", message = "공백일 수 없습니다.")
        String email,

        String currentPassword
) {
}
