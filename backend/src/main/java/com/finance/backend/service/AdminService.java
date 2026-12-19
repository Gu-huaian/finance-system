package com.finance.backend.service;

import com.finance.backend.dto.CategoryRequest;
import com.finance.backend.vo.AdminUserVO;
import com.finance.backend.vo.CategoryVO;
import com.finance.backend.vo.PageVO;

import java.util.List;
import java.util.Map;

public interface AdminService {
    Map<String, Object> overview(Long adminId);
    PageVO<AdminUserVO> users(Long adminId, int current, int size);
    void updateUserStatus(Long adminId, Long userId, boolean enabled);
    List<CategoryVO> listPresetCategories(Long adminId, Integer type);
    CategoryVO createPresetCategory(Long adminId, CategoryRequest request);
    void updatePresetCategory(Long adminId, Long id, CategoryRequest request);
    void deletePresetCategory(Long adminId, Long id);
}
