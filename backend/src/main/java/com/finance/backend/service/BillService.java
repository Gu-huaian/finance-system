package com.finance.backend.service;

import com.finance.backend.dto.BillRequest;
import com.finance.backend.entity.Bill;
import com.finance.backend.vo.BillVO;
import com.finance.backend.vo.PageVO;

import java.util.Map;

public interface BillService {
    PageVO<BillVO> list(Long userId, Map<String, String> filters, int current, int size);
    BillVO getById(Long userId, Long id);
    BillVO create(Long userId, BillRequest request);
    void update(Long userId, Long id, BillRequest request);
    void delete(Long userId, Long id);
    byte[] export(Long userId, Map<String, String> filters);
}
