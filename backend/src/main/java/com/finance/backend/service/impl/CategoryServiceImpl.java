package com.finance.backend.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.finance.backend.common.BusinessException;
import com.finance.backend.common.ResultCode;
import com.finance.backend.dto.CategoryRequest;
import com.finance.backend.entity.Bill;
import com.finance.backend.entity.Budget;
import com.finance.backend.mapper.BudgetMapper;
import com.finance.backend.entity.Category;
import com.finance.backend.mapper.BillMapper;
import com.finance.backend.mapper.CategoryMapper;
import com.finance.backend.service.CategoryService;
import com.finance.backend.vo.CategoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private static final long SYSTEM_USER_ID = 0L;

    private final CategoryMapper categoryMapper;
    private final BillMapper billMapper;
    private final BudgetMapper budgetMapper;

    @Override
    public List<CategoryVO> list(Long userId, Integer type) {
        if (type != null && type != 1 && type != 2) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分类类型只能为1(收入)或2(支出)");
        }
        List<Category> categories = categoryMapper.selectList(
                Wrappers.<Category>lambdaQuery()
                        .and(w -> w.eq(Category::getUserId, userId).or().eq(Category::getUserId, SYSTEM_USER_ID))
                        .eq(type != null, Category::getType, type)
                        .eq(Category::getStatus, 1)
                        .orderByAsc(Category::getType, Category::getSortOrder, Category::getId));
        return categories.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public CategoryVO getById(Long userId, Long id) {
        Category category = requireVisibleCategory(userId, id);
        return toVO(category);
    }

    @Override
    public CategoryVO create(Long userId, CategoryRequest request) {
        if (request.getName() == null || request.getName().trim().isEmpty() || request.getName().trim().length() > 20) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分类名称不能为空且不能超过20字符");
        }
        if (request.getType() == null || request.getType() != 1 && request.getType() != 2) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分类类型只能为1(收入)或2(支出)");
        }
        Long count = categoryMapper.selectCount(
                Wrappers.<Category>lambdaQuery()
                        .eq(Category::getUserId, userId)
                        .eq(Category::getName, request.getName().trim())
                        .eq(Category::getType, request.getType())
                        .eq(Category::getStatus, 1));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "同类型下已存在同名分类");
        }
        Category category = new Category();
        category.setUserId(userId);
        category.setName(request.getName().trim());
        category.setType(request.getType());
        category.setIcon(request.getIcon());
        category.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
        category.setStatus(1);
        categoryMapper.insert(category);
        return toVO(category);
    }

    @Override
    public void update(Long userId, Long id, CategoryRequest request) {
        Category category = requireOwnCategory(userId, id);
        String newName = request.getName() == null ? category.getName() : request.getName().trim();
        Integer newType = request.getType() == null ? category.getType() : request.getType();
        if (!category.getType().equals(newType)) {
            requireUnused(id);
        }
        if (newType != 1 && newType != 2) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分类类型只能为1(收入)或2(支出)");
        }
        Long count = categoryMapper.selectCount(
                Wrappers.<Category>lambdaQuery()
                        .eq(Category::getUserId, userId)
                        .eq(Category::getName, newName)
                        .eq(Category::getType, newType)
                        .eq(Category::getStatus, 1)
                        .ne(Category::getId, id));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "同类型下已存在同名分类");
        }
        Category update = new Category();
        update.setId(id);
        update.setName(newName);
        update.setType(newType);
        update.setIcon(request.getIcon());
        update.setSortOrder(request.getSortOrder());
        categoryMapper.updateById(update);
    }

    @Override
    public void delete(Long userId, Long id) {
        Category category = requireOwnCategory(userId, id);
        requireUnused(id);
        categoryMapper.deleteById(category.getId());
    }

    private void requireUnused(Long id) {
        Long billCount = billMapper.selectCount(
                Wrappers.<Bill>lambdaQuery().eq(Bill::getCategoryId, id));
        if (billCount != null && billCount > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该分类下存在账单，无法删除或变更类型");
        }
        if (budgetMapper.selectCount(Wrappers.<Budget>lambdaQuery().eq(Budget::getCategoryId, id)) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该分类存在关联预算，请先删除预算");
        }
    }

    private Category requireVisibleCategory(Long userId, Long id) {
        Category category = categoryMapper.selectById(id);
        if (category == null || category.getStatus() == null || category.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分类不存在");
        }
        if (!category.getUserId().equals(userId) && !category.getUserId().equals(SYSTEM_USER_ID)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权访问该分类");
        }
        return category;
    }

    private Category requireOwnCategory(Long userId, Long id) {
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分类不存在");
        }
        if (SYSTEM_USER_ID == category.getUserId()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "系统预设分类不可修改或删除");
        }
        if (!category.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作该分类");
        }
        return category;
    }

    private CategoryVO toVO(Category category) {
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
