package com.finance.backend.vo;

import lombok.Data;

@Data
public class AuthVO {

    private Long id;
    private String username;
    private String nickname;
    private String avatar;
    private String token;
    private String role;
}
