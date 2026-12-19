package com.finance.backend.service.impl;

import com.finance.backend.common.BusinessException;
import com.finance.backend.common.ResultCode;

import java.math.BigDecimal;

final class BalanceRules {
    private static final BigDecimal MAX = new BigDecimal("9999999999.99");

    private BalanceRules() {}

    static BigDecimal checked(BigDecimal balance) {
        if (balance.signum() < 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "操作后账户余额不足，请先处理相关账单");
        }
        if (balance.compareTo(MAX) > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "操作后账户余额超过上限 " + MAX);
        }
        return balance;
    }
}
