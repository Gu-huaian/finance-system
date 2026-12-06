package com.finance.backend.service;

import com.finance.backend.dto.BillRequest;
import com.finance.backend.vo.BillVO;
import com.finance.backend.vo.PageVO;

import java.io.Writer;

public interface BillService {

    PageVO<BillVO> page(Long userId, Integer current, Integer size, Integer type,
                        Long accountId, Long categoryId, String startTime,
                        String endTime, String keyword);

    BillVO getById(Long userId, Long id);

    BillVO create(Long userId, BillRequest request);

    void update(Long userId, Long id, BillRequest request);

    void delete(Long userId, Long id);

    void export(Long userId, Integer type, Long accountId, Long categoryId,
                String startTime, String endTime, String keyword, Writer writer);
}