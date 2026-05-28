package com.projectpilot.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserProfileUpdateRequest {
    @Size(max = 50, message = "昵称长度不能超过50")
    private String nickname;

    private String name;

    @Email(message = "邮箱格式不正确")
    private String email;

    private String current_password;

    @Size(min = 6, max = 50, message = "密码长度需在6-50之间")
    private String password;

    private String password_confirmation;
}
