package com.finance.backend.dto;

import lombok.Data;

@Data
public class AiSummaryRequest {

    /** 月份 yyyy-MM */
    private String month;
}