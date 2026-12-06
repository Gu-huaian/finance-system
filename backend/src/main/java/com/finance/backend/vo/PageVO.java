package com.finance.backend.vo;

import lombok.Data;

import java.util.List;

@Data
public class PageVO<T> {

    private Long total;
    private List<T> records;

    public PageVO(Long total, List<T> records) {
        this.total = total;
        this.records = records;
    }
}