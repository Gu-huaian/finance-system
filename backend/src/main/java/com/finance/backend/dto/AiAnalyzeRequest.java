package com.finance.backend.dto;

import lombok.Data;

@Data
public class AiAnalyzeRequest {

    /** 月份 yyyy-MM */
    private String month;
}