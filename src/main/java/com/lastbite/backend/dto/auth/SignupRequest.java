package com.lastbite.backend.dto.auth;

import com.lastbite.backend.entity.enums.MemberRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.AssertTrue;

import java.nio.charset.StandardCharsets;

public record SignupRequest(

        @NotBlank(message = "이메일을 입력해주세요.")
        @Email(message = "올바른 이메일 형식이 아닙니다.")
        @Size(max = 255)
        String email,

        @NotBlank(message = "비밀번호를 입력해주세요.")
        @Size(min = 8, max = 72,
                message = "비밀번호는 8~72자여야 합니다.")
        String password,

        @NotBlank(message = "이름을 입력해주세요.")
        @Size(max = 50)
        String name,

        @NotBlank(message = "전화번호를 입력해주세요.")
        @Pattern(
                regexp = "^01[016789]-?[0-9]{3,4}-?[0-9]{4}$",
                message = "올바른 휴대전화 번호를 입력해주세요."
        )
        String phone,

        @NotNull(message = "회원 유형을 선택해주세요.")
        MemberRole role

) {

    @AssertTrue(message = "비밀번호는 UTF-8 기준 72바이트 이하여야 합니다.")
    public boolean isPasswordByteLengthValid() {
        return password == null ||
                password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}