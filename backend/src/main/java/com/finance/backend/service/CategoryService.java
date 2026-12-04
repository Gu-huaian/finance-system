package com.finance.backend.service;

import com.finance.backend.dto.CategoryRequest;
import com.finance.backend.vo.CategoryVO;

import java.util.List;

public interface CategoryService {

    List<CategoryVO> list(Long userId, Integer type);

    CategoryVO getById(Long userId, Long id);

    CategoryVO create(Long userId, CategoryRequest request);

    void update(Long userId, Long id, CategoryRequest request);

    void delete(Long userId, Long id);
}
