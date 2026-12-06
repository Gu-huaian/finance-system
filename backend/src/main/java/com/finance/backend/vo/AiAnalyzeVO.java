package com.finance.backend.vo;

import lombok.Data;

import java.util.List;

/**
 * AI 消费分析结果
 */
@Data
public class AiAnalyzeVO {

    /** 月份 yyyy-MM */
    private String month;

    /** 消费结构分析文字 */
    private String analysis;

    /** 不合理消费点 */
    private List<String> unreasonablePoints;

    /** 优化建议 */
    private List<String> suggestions;
}