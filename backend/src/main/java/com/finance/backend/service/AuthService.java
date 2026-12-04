package com.finance.backend.service;

import com.finance.backend.dto.ChangePasswordRequest;
import com.finance.backend.dto.LoginRequest;
import com.finance.backend.dto.RegisterRequest;
import com.finance.backend.dto.UpdateProfileRequest;
import com.finance.backend.vo.AuthVO;
import com.finance.backend.vo.UserInfoVO;

public interface AuthService {

    AuthVO register(RegisterRequest request);

    AuthVO login(LoginRequest request);

    UserInfoVO getCurrentUser(Long userId);

    void updateProfile(Long userId, UpdateProfileRequest request);

    void changePassword(Long userId, ChangePasswordRequest request);
}
