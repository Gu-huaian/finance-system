package com.finance.backend.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileRequest {

    @Size(max = 50, message = "昵称长度不能超过50字符")
    private String nickname;

    private String email;

    private String phone;

    private String avatar;
}
