package com.finance.backend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("budget")
public class Budget {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 关联分类ID，为空表示总预算 */
    private Long categoryId;

    /** 预算类型：1-总预算，2-分类预算 */
    private Integer budgetType;

    private BigDecimal amount;

    /** 预算生效月份 yyyy-MM */
    private String month;

    /** 提醒阈值(百分比)，默认80.00 */
    private BigDecimal warnThreshold;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}