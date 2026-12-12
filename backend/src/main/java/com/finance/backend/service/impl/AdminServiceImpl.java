package com.finance.backend.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.finance.backend.common.BusinessException;
import com.finance.backend.common.ResultCode;
import com.finance.backend.dto.CategoryRequest;
import com.finance.backend.entity.AiRecord;
import com.finance.backend.entity.Bill;
import com.finance.backend.entity.Budget;
import com.finance.backend.entity.Category;
import com.finance.backend.entity.SysUser;
import com.finance.backend.mapper.AiRecordMapper;
import com.finance.backend.mapper.BillMapper;
import com.finance.backend.mapper.BudgetMapper;
import com.finance.backend.mapper.CategoryMapper;
import com.finance.backend.mapper.SysUserMapper;
import com.finance.backend.service.AdminService;
import com.finance.backend.vo.AdminUserVO;
import com.finance.backend.vo.CategoryVO;
import com.finance.backend.vo.PageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private static final long SYSTEM_USER_ID = 0L;

    private final SysUserMapper sysUserMapper;
    private final BillMapper billMapper;
    private final CategoryMapper categoryMapper;
    private final BudgetMapper budgetMapper;
    private final AiRecordMapper aiRecordMapper;

    @Override
    public Map<String, Object> overview(Long adminId) {
        requireAdmin(adminId);
        long users = sysUserMapper.selectCount(Wrappers.emptyWrapper());
        long enabledUsers = sysUserMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getStatus, 1));
        long bills = billMapper.selectCount(Wrappers.<Bill>lambdaQuery());
        long presets = categoryMapper.selectCount(Wrappers.<Category>lambdaQuery()
                .eq(Category::getUserId, SYSTEM_USER_ID).eq(Category::getStatus, 1));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("users", users);
        result.put("enabledUsers", enabledUsers);
        result.put("bills", bills);
        result.put("presets", presets);
        return result;
    }

    @Override
    public PageVO<AdminUserVO> users(Long adminId, int current, int size) {
        requireAdmin(adminId);
        Page<SysUser> result = sysUserMapper.selectPage(new Page<>(Math.max(1, current), Math.min(Math.max(size, 1), 50)),
                Wrappers.<SysUser>lambdaQuery().orderByDesc(SysUser::getCreatedAt).orderByDesc(SysUser::getId));
        List<AdminUserVO> records = result.getRecords().stream().map(user -> {
            AdminUserVO vo = new AdminUserVO();
            vo.setId(user.getId());
            vo.setUsername(user.getUsername());
            vo.setNickname(user.getNickname());
            vo.setRole(roleName(user.getRole()));
            vo.setEnabled(user.getStatus() != null && user.getStatus() == 1);
            vo.setCreateTime(user.getCreatedAt());
            return vo;
        }).toList();
        return new PageVO<>(result.getTotal(), records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUserStatus(Long adminId, Long userId, boolean enabled) {
        requireAdmin(adminId);
        if (adminId.equals(userId)) throw new BusinessException(ResultCode.BAD_REQUEST, "不能修改当前管理员账号状态");
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || user.getRole() != null && user.getRole() == 2) {
            throw new BusinessException(ResultCode.NOT_FOUND, "该用户无法修改");
        }
        SysUser update = new SysUser();
        update.setId(userId);
        update.setStatus(enabled ? 1 : 0);
        sysUserMapper.updateById(update);
    }

    @Override
    public List<CategoryVO> listPresetCategories(Long adminId, Integer type) {
        requireAdmin(adminId);
        if (type != null && type != 1 && type != 2) throw new BusinessException(ResultCode.BAD_REQUEST, "分类类型只能为1或2");
        return categoryMapper.selectList(Wrappers.<Category>lambdaQuery()
                        .eq(Category::getUserId, SYSTEM_USER_ID).eq(Category::getStatus, 1)
                        .eq(type != null, Category::getType, type)
                        .orderByAsc(Category::getType, Category::getSortOrder, Category::getId))
                .stream().map(this::toCategoryVO).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CategoryVO createPresetCategory(Long adminId, CategoryRequest request) {
        requireAdmin(adminId);
        String name = validateName(request == null ? null : request.getName());
        Integer type = request.getType();
        if (type == null || type != 1 && type != 2) throw new BusinessException(ResultCode.BAD_REQUEST, "分类类型只能为1或2");
        ensurePresetNameAvailable(name, type, null);
        Category category = new Category();
        category.setUserId(SYSTEM_USER_ID);
        category.setName(name);
        category.setType(type);
        category.setIcon(request.getIcon());
        category.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
        category.setStatus(1);
        categoryMapper.insert(category);
        return toCategoryVO(category);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePresetCategory(Long adminId, Long id, CategoryRequest request) {
        requireAdmin(adminId);
        Category category = requirePreset(id);
        if (request == null) throw new BusinessException(ResultCode.BAD_REQUEST, "请求体不能为空");
        Category update = new Category();
        update.setId(id);
        if (request.getName() != null) {
            String name = validateName(request.getName());
            ensurePresetNameAvailable(name, category.getType(), id);
            update.setName(name);
        }
        if (request.getIcon() != null) update.setIcon(request.getIcon());
        if (request.getSortOrder() != null) update.setSortOrder(request.getSortOrder());
        categoryMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePresetCategory(Long adminId, Long id) {
        requireAdmin(adminId);
        requirePreset(id);
        Long billCount = billMapper.selectCount(Wrappers.<Bill>lambdaQuery().eq(Bill::getCategoryId, id));
        Long budgetCount = budgetMapper.selectCount(Wrappers.<Budget>lambdaQuery().eq(Budget::getCategoryId, id));
        if (billCount != null && billCount > 0 || budgetCount != null && budgetCount > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该分类仍被账单或预算使用，无法删除");
        }
        categoryMapper.deleteById(id);
    }

    private void requireAdmin(Long adminId) {
        SysUser user = sysUserMapper.selectById(adminId);
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        if (user.getRole() == null || user.getRole() != 2) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权访问系统管理");
        }
    }

    private Category requirePreset(Long id) {
        Category category = categoryMapper.selectOne(Wrappers.<Category>lambdaQuery()
                .eq(Category::getId, id).eq(Category::getUserId, SYSTEM_USER_ID).eq(Category::getStatus, 1));
        if (category == null) throw new BusinessException(ResultCode.NOT_FOUND, "系统预设分类不存在");
        return category;
    }

    private String validateName(String name) {
        if (!StringUtils.hasText(name) || name.trim().length() > 20) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分类名称不能为空且不能超过20字符");
        }
        return name.trim();
    }

    private void ensurePresetNameAvailable(String name, Integer type, Long excludingId) {
        Long count = categoryMapper.selectCount(Wrappers.<Category>lambdaQuery()
                .eq(Category::getUserId, SYSTEM_USER_ID).eq(Category::getName, name)
                .eq(Category::getType, type).eq(Category::getStatus, 1)
                .ne(excludingId != null, Category::getId, excludingId));
        if (count != null && count > 0) throw new BusinessException(ResultCode.CONFLICT, "同类型下已存在同名分类");
    }

    private String roleName(Integer role) {
        return role != null && role == 2 ? "ADMIN" : "USER";
    }

    private CategoryVO toCategoryVO(Category category) {
        CategoryVO vo = new CategoryVO();
        vo.setId(category.getId());
        vo.setUserId(category.getUserId());
        vo.setName(category.getName());
        vo.setType(category.getType());
        vo.setIcon(category.getIcon());
        vo.setSortOrder(category.getSortOrder());
        return vo;
    }
}
