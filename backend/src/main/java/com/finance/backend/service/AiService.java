package com.finance.backend.service;

import com.finance.backend.vo.AiAnalyzeVO;
import com.finance.backend.vo.AiClassifyVO;
import com.finance.backend.vo.AiSummaryVO;
import com.finance.backend.vo.PageVO;

import java.util.Map;

public interface AiService {

    /** AI 消费分析（月度统计 + 合理消费建议） */
    AiAnalyzeVO analyze(Long userId, String month);

    /** AI 自动识别消费类型（关键词规则 + 金额提取），并落库识别历史 */
    AiClassifyVO classify(Long userId, String text);

    /** AI 生成月度账单总结 */
    AiSummaryVO summary(Long userId, String month);

    /** 分类识别历史分页 */
    PageVO<Map<String, Object>> pageClassifyLogs(Long userId, long pageNum, long pageSize);
}