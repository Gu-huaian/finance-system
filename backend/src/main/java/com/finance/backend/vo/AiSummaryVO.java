package com.finance.backend.vo;

import lombok.Data;

/**
 * AI 月度账单总结结果
 */
@Data
public class AiSummaryVO {

    /** 月份 yyyy-MM */
    private String month;

    /** 月度总结文案（含 emoji，适合分享） */
    private String summary;
}