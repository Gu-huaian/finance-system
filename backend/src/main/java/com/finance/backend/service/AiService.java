package com.finance.backend.service;

import com.finance.backend.dto.AiConfirmRequest;
import com.finance.backend.vo.PageVO;
import com.finance.backend.vo.AiRecordVO;

import java.util.Map;

public interface AiService {
    Map<String, Object> parse(Long userId, String text);
    PageVO<AiRecordVO> list(Long userId, int current, int size, String filter);
    AiRecordVO getById(Long userId, Long id);
    Map<String, Object> confirm(Long userId, Long id, AiConfirmRequest request);
}
