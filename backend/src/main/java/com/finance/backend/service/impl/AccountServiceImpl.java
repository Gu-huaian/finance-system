package com.finance.backend.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.finance.backend.common.BusinessException;
import com.finance.backend.common.ResultCode;
import com.finance.backend.dto.AccountRequest;
import com.finance.backend.entity.Account;
import com.finance.backend.entity.Bill;
import com.finance.backend.mapper.AccountMapper;
import com.finance.backend.mapper.BillMapper;
import com.finance.backend.service.AccountService;
import com.finance.backend.vo.AccountVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private static final BigDecimal DEFAULT_INITIAL_BALANCE = new BigDecimal("0.00");

    private final AccountMapper accountMapper;
    private final BillMapper billMapper;

    @Override
    public List<AccountVO> list(Long userId) {
        return accountMapper.selectList(
                        Wrappers.<Account>lambdaQuery()
                                .eq(Account::getUserId, userId)
                                .eq(Account::getStatus, 1)
                                .orderByAsc(Account::getType, Account::getId))
                .stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public AccountVO getById(Long userId, Long id) {
        return toVO(requireOwnAccount(userId, id));
    }

    @Override
    public AccountVO create(Long userId, AccountRequest request) {
        if (!StringUtils.hasText(request.getName())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "账户名称不能为空");
        }
        if (request.getType() == null || request.getType() < 1 || request.getType() > 5) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "账户类型必须为1-5");
        }
        BigDecimal initial = request.getInitialBalance() == null
                ? DEFAULT_INITIAL_BALANCE : request.getInitialBalance();
        if (initial.signum() < 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "初始余额不能为负数");
        }
        Long count = accountMapper.selectCount(
                Wrappers.<Account>lambdaQuery()
                        .eq(Account::getUserId, userId)
                        .eq(Account::getName, request.getName().trim())
                        .eq(Account::getStatus, 1));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "已存在同名账户");
        }

        Account account = new Account();
        account.setUserId(userId);
        account.setName(request.getName().trim());
        account.setType(request.getType());
        account.setInitialBalance(initial);
        account.setBalance(initial);
        account.setCurrency(StringUtils.hasText(request.getCurrency()) ? request.getCurrency().toUpperCase() : "CNY");
        account.setRemark(request.getRemark());
        account.setStatus(1);
        accountMapper.insert(account);
        return toVO(account);
    }

    @Override
    public void update(Long userId, Long id, AccountRequest request) {
        Account account = requireOwnAccount(userId, id);
        String newName = request.getName() == null ? account.getName() : request.getName().trim();
        Integer newType = request.getType() == null ? account.getType() : request.getType();
        if (newType < 1 || newType > 5) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "账户类型必须为1-5");
        }
        Long count = accountMapper.selectCount(
                Wrappers.<Account>lambdaQuery()
                        .eq(Account::getUserId, userId)
                        .eq(Account::getName, newName)
                        .eq(Account::getStatus, 1)
                        .ne(Account::getId, id));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "已存在同名账户");
        }

        Account update = new Account();
        update.setId(id);
        update.setName(newName);
        update.setType(newType);
        update.setRemark(request.getRemark());
        accountMapper.updateById(update);
    }

    @Override
    public String delete(Long userId, Long id) {
        Account account = requireOwnAccount(userId, id);
        boolean hasBill = billMapper.selectCount(
                Wrappers.<Bill>lambdaQuery()
                        .eq(Bill::getUserId, userId)
                        .and(w -> w.eq(Bill::getAccountId, id).or().eq(Bill::getTransferAccountId, id))) > 0;
        boolean hasBalance = account.getBalance().compareTo(BigDecimal.ZERO) != 0;
        if (hasBill || hasBalance) {
            Account update = new Account();
            update.setId(id);
            update.setStatus(0);
            accountMapper.updateById(update);
            return hasBill
                    ? "该账户已有账单记录，已改为停用状态"
                    : "该账户仍有余额，已改为停用状态";
        }
        accountMapper.deleteById(id);
        return "success";
    }

    private Account requireOwnAccount(Long userId, Long id) {
        Account account = accountMapper.selectById(id);
        if (account == null || account.getStatus() == null || account.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "账户不存在或已停用");
        }
        if (!account.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作该账户");
        }
        return account;
    }

    private AccountVO toVO(Account account) {
        AccountVO vo = new AccountVO();
        vo.setId(account.getId());
        vo.setName(account.getName());
        vo.setType(account.getType());
        vo.setInitialBalance(account.getInitialBalance());
        vo.setBalance(account.getBalance());
        vo.setCurrency(account.getCurrency());
        vo.setRemark(account.getRemark());
        vo.setStatus(account.getStatus());
        return vo;
    }
}