package com.finance.backend.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.finance.backend.common.BusinessException;
import com.finance.backend.common.ResultCode;
import com.finance.backend.config.JwtUtil;
import com.finance.backend.dto.ChangePasswordRequest;
import com.finance.backend.dto.LoginRequest;
import com.finance.backend.dto.RegisterRequest;
import com.finance.backend.dto.UpdateProfileRequest;
import com.finance.backend.entity.Account;
import com.finance.backend.entity.SysUser;
import com.finance.backend.mapper.AccountMapper;
import com.finance.backend.mapper.SysUserMapper;
import com.finance.backend.service.AuthService;
import com.finance.backend.vo.AuthVO;
import com.finance.backend.vo.UserInfoVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private final SysUserMapper sysUserMapper;
    private final AccountMapper accountMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AuthVO register(RegisterRequest request) {
        Long exists = sysUserMapper.selectCount(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, request.getUsername()));
        if (exists != null && exists > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "用户名已存在");
        }
        if (request.getEmail() != null && !request.getEmail().isEmpty() && !EMAIL_PATTERN.matcher(request.getEmail()).matches()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "邮箱格式不正确");
        }
        if (request.getPhone() != null && !request.getPhone().isEmpty() && !PHONE_PATTERN.matcher(request.getPhone()).matches()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "手机号格式不正确");
        }

        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(request.getNickname() == null || request.getNickname().isEmpty()
                ? request.getUsername() : request.getNickname());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setRole(1);
        user.setStatus(1);
        sysUserMapper.insert(user);

        Account account = new Account();
        account.setUserId(user.getId());
        account.setName("现金");
        account.setType(1);
        account.setInitialBalance(BigDecimal.ZERO);
        account.setBalance(BigDecimal.ZERO);
        account.setCurrency("CNY");
        account.setStatus(1);
        accountMapper.insert(account);

        AuthVO vo = new AuthVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setRole(roleName(user.getRole()));
        vo.setToken(jwtUtil.createToken(user.getId(), user.getUsername()));
        return vo;
    }

    @Override
    public AuthVO login(LoginRequest request) {
        SysUser user = sysUserMapper.selectOne(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, request.getUsername()));
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ResultCode.FORBIDDEN, "用户已被禁用");
        }
        AuthVO vo = new AuthVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setRole(roleName(user.getRole()));
        vo.setToken(jwtUtil.createToken(user.getId(), user.getUsername()));
        return vo;
    }

    @Override
    public UserInfoVO getCurrentUser(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        UserInfoVO vo = new UserInfoVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setEmail(user.getEmail());
        vo.setPhone(user.getPhone());
        vo.setAvatar(user.getAvatar());
        vo.setRole(roleName(user.getRole()));
        vo.setCreateTime(user.getCreatedAt());
        return vo;
    }

    @Override
    public void updateProfile(Long userId, UpdateProfileRequest request) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        if (request.getEmail() != null && !request.getEmail().isEmpty() && !EMAIL_PATTERN.matcher(request.getEmail()).matches()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "邮箱格式不正确");
        }
        if (request.getPhone() != null && !request.getPhone().isEmpty() && !PHONE_PATTERN.matcher(request.getPhone()).matches()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "手机号格式不正确");
        }
        SysUser update = new SysUser();
        update.setId(userId);
        update.setNickname(request.getNickname());
        update.setEmail(request.getEmail());
        update.setPhone(request.getPhone());
        update.setAvatar(request.getAvatar());
        sysUserMapper.updateById(update);
    }

    @Override
    public void changePassword(Long userId, ChangePasswordRequest request) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "原密码错误");
        }
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "新密码不能与原密码相同");
        }
        SysUser update = new SysUser();
        update.setId(userId);
        update.setPassword(passwordEncoder.encode(request.getNewPassword()));
        sysUserMapper.updateById(update);
    }

    private String roleName(Integer role) {
        return role != null && role == 2 ? "ADMIN" : "USER";
    }
}
