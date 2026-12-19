package com.finance.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("bill")
public class Bill {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long accountId;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long transferAccountId;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long categoryId;

    private Integer type;

    private BigDecimal amount;

    private LocalDateTime billTime;

    private String remark;

    @TableLogic(value = "1", delval = "0")
    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}