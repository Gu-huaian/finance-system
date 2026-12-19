package com.finance.backend.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.finance.backend.common.BusinessException;
import com.finance.backend.common.ResultCode;
import com.finance.backend.dto.AccountRequest;
import com.finance.backend.entity.Account;
import com.finance.backend.mapper.AccountMapper;
import com.finance.backend.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999.99");

    private final AccountMapper accountMapper;
    private static final int DELETED = 2;

    @Override
    public List<Account> list(Long userId) {
        return accountMapper.selectList(Wrappers.<Account>lambdaQuery()
                .eq(Account::getUserId, userId)
                .ne(Account::getStatus, DELETED)
                .orderByAsc(Account::getId));
    }

    @Override
    public Account getById(Long userId, Long id) {
        return requireAccount(userId, id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Account create(Long userId, AccountRequest request) {
        String name = normalizeName(request.getName());
        validateType(request.getType());
        BigDecimal initialBalance = request.getInitialBalance() == null ? BigDecimal.ZERO : request.getInitialBalance();
        validateAmount(initialBalance, true);

        Account account = new Account();
        account.setUserId(userId);
        account.setName(name);
        account.setType(request.getType());
        account.setInitialBalance(initialBalance);
        account.setBalance(initialBalance);
        account.setCurrency(StringUtils.hasText(request.getCurrency()) ? request.getCurrency().trim() : "CNY");
        account.setRemark(request.getRemark());
        account.setStatus(1);
        accountMapper.insert(account);
        return account;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long userId, Long id, AccountRequest request) {
        Account account = requireAccount(userId, id);
        Account update = new Account();
        update.setId(id);
        if (request.getStatus() != null) {
            if (request.getStatus() != 0 && request.getStatus() != 1) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "账户状态只能为启用或停用");
            }
            update.setStatus(request.getStatus());
        } else if (Boolean.TRUE.equals(request.getReactivate())) {
            update.setStatus(1);
        }
        if (request.getName() != null) update.setName(normalizeName(request.getName()));
        if (request.getType() != null) {
            validateType(request.getType());
            update.setType(request.getType());
        }
        if (request.getRemark() != null) update.setRemark(request.getRemark());
        if (request.getCurrency() != null && StringUtils.hasText(request.getCurrency())) {
            update.setCurrency(request.getCurrency().trim());
        }
        if (request.getInitialBalance() != null) {
            validateAmount(request.getInitialBalance(), true);
            update.setInitialBalance(request.getInitialBalance());
            BigDecimal balance = account.getBalance().subtract(account.getInitialBalance()).add(request.getInitialBalance());
            update.setBalance(BalanceRules.checked(balance));
        }
        accountMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer delete(Long userId, Long id) {
        Account account = requireAccount(userId, id);
        // 保留原账户供历史账单和转账冲正使用。
        Account removed = new Account();
        removed.setId(account.getId());
        removed.setStatus(DELETED);
        accountMapper.updateById(removed);
        return 1;
    }

    private Account requireAccount(Long userId, Long id) {
        Account account = accountMapper.selectOne(Wrappers.<Account>lambdaQuery()
                .eq(Account::getId, id)
                .eq(Account::getUserId, userId)
                .ne(Account::getStatus, DELETED)
                .last("FOR UPDATE"));
        if (account == null) throw new BusinessException(ResultCode.NOT_FOUND, "账户不存在");
        return account;
    }

    private String normalizeName(String name) {
        if (!StringUtils.hasText(name) || name.trim().length() > 20) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "账户名称不能为空且不能超过20字符");
        }
        return name.trim();
    }

    private void validateType(Integer type) {
        if (type == null || type < 1 || type > 5) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "账户类型必须为1至5");
        }
    }

    private void validateAmount(BigDecimal amount, boolean allowZero) {
        if (amount == null || amount.scale() > 2 || amount.compareTo(MAX_AMOUNT) > 0
                || (allowZero ? amount.signum() < 0 : amount.signum() <= 0)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "余额必须在0至9999999999.99之间且最多两位小数");
        }
    }
}
