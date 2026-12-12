package com.finance.backend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ai_record")
public class AiRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String requestText;

    private String parseResult;

    private Long billId;

    private Integer status;

    private LocalDateTime createdAt;
}
