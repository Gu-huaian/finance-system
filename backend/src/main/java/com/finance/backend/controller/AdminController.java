package com.finance.backend.controller;

import com.finance.backend.common.Result;
import com.finance.backend.common.UserContext;
import com.finance.backend.dto.AdminUserStatusRequest;
import com.finance.backend.dto.CategoryRequest;
import com.finance.backend.service.AdminService;
import com.finance.backend.vo.AdminUserVO;
import com.finance.backend.vo.CategoryVO;
import com.finance.backend.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.success(adminService.overview(UserContext.getUserId()));
    }

    @GetMapping("/users")
    public Result<PageVO<AdminUserVO>> users(@RequestParam(defaultValue = "1") int current,
                                              @RequestParam(defaultValue = "10") int size) {
        return Result.success(adminService.users(UserContext.getUserId(), current, size));
    }

    @PutMapping("/users/{id}")
    public Result<Void> updateUser(@PathVariable("id") Long id, @RequestBody AdminUserStatusRequest request) {
        if (request == null || request.getEnabled() == null) {
            throw new com.finance.backend.common.BusinessException(400, "enabled不能为空");
        }
        adminService.updateUserStatus(UserContext.getUserId(), id, request.getEnabled());
        return Result.success();
    }

    @GetMapping("/categories")
    public Result<List<CategoryVO>> listPresetCategories(@RequestParam(required = false) Integer type) {
        return Result.success(adminService.listPresetCategories(UserContext.getUserId(), type));
    }

    @PostMapping("/categories")
    public Result<CategoryVO> createPresetCategory(@Valid @RequestBody CategoryRequest request) {
        return Result.success(adminService.createPresetCategory(UserContext.getUserId(), request));
    }

    @PutMapping("/categories/{id}")
    public Result<Void> updatePresetCategory(@PathVariable("id") Long id, @RequestBody CategoryRequest request) {
        adminService.updatePresetCategory(UserContext.getUserId(), id, request);
        return Result.success();
    }

    @DeleteMapping("/categories/{id}")
    public Result<Void> deletePresetCategory(@PathVariable("id") Long id) {
        adminService.deletePresetCategory(UserContext.getUserId(), id);
        return Result.success();
    }
}
