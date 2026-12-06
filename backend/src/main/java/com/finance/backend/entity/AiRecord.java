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

    /** 用户输入的原始文本 */
    private String requestText;

    /** AI解析结果(JSON字符串) */
    private String parseResult;

    /** 生成的账单ID，未生成则为NULL */
    private Long billId;

    /** 状态：1-成功，2-失败，3-已确认入账 */
    private Integer status;

    private LocalDateTime createdAt;
}