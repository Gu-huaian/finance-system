package com.finance.backend.dto;

import lombok.Data;

import java.util.Map;

@Data
public class AiConfirmRequest {

    private Map<String, Object> confirmedData;
}
