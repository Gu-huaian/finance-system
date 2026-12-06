package com.finance.backend.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * AI 消费类型识别结果
 */
@Data
public class AiClassifyVO {

    /** 原始描述文本 */
    private String originalText;

    /** 识别出的分类名称 */
    private String categoryName;

    /** 识别出的金额（未识别到时为 0） */
    private BigDecimal amount;

    /** 置信度（0~1） */
    private BigDecimal confidence;
}