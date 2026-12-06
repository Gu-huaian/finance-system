package com.finance.backend.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.finance.backend.common.BusinessException;
import com.finance.backend.common.ResultCode;
import com.finance.backend.dto.BillRequest;
import com.finance.backend.entity.Account;
import com.finance.backend.entity.Bill;
import com.finance.backend.entity.Category;
import com.finance.backend.mapper.AccountMapper;
import com.finance.backend.mapper.BillMapper;
import com.finance.backend.mapper.CategoryMapper;
import com.finance.backend.service.BillService;
import com.finance.backend.vo.BillVO;
import com.finance.backend.vo.PageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.Writer;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BillServiceImpl implements BillService {

    private static final int TYPE_INCOME = 1;
    private static final int TYPE_EXPENSE = 2;
    private static final int TYPE_TRANSFER = 3;

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final BillMapper billMapper;
    private final AccountMapper accountMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public PageVO<BillVO> page(Long userId, Integer current, Integer size, Integer type,
                               Long accountId, Long categoryId, String startTime,
                               String endTime, String keyword) {
        if (type != null && type != TYPE_INCOME && type != TYPE_EXPENSE && type != TYPE_TRANSFER) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "账单类型只能为1(收入)、2(支出)或3(转账)");
        }
        int pageNum = current == null || current < 1 ? 1 : current;
        int pageSize = size == null || size < 1 ? 10 : Math.min(size, 50);

        LocalDateTime start = startTime == null || startTime.isBlank() ? null : parseStart(startTime);
        LocalDateTime end = endTime == null || endTime.isBlank() ? null : parseEnd(endTime);
        if (start != null && end != null && start.isAfter(end)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "开始时间不能晚于结束时间");
        }

        var wrapper = Wrappers.<Bill>lambdaQuery()
                .eq(Bill::getUserId, userId)
                .eq(type != null, Bill::getType, type)
                .eq(accountId != null, Bill::getAccountId, accountId)
                .eq(categoryId != null, Bill::getCategoryId, categoryId)
                .ge(start != null, Bill::getBillTime, start)
                .le(end != null, Bill::getBillTime, end)
                .like(StringUtils.hasText(keyword), Bill::getRemark, keyword)
                .orderByDesc(Bill::getBillTime, Bill::getId);

        Long total = billMapper.selectCount(wrapper);
        List<Bill> bills = billMapper.selectList(wrapper.last("LIMIT " + (pageNum - 1) * pageSize + ", " + pageSize));
        List<BillVO> records = buildVOs(userId, bills);
        return new PageVO<>(total, records);
    }

    @Override
    public BillVO getById(Long userId, Long id) {
        return toVO(userId, requireOwnBill(userId, id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BillVO create(Long userId, BillRequest request) {
        Bill bill = new Bill();
        bill.setUserId(userId);
        fillBillFields(bill, request);
        validateRequest(userId, bill);

        billMapper.insert(bill);

        applyBalance(userId, bill, 1);
        return toVO(userId, bill);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long userId, Long id, BillRequest request) {
        Bill old = requireOwnBill(userId, id);
        if (request.getType() != null && request.getType() != TYPE_INCOME
                && request.getType() != TYPE_EXPENSE && request.getType() != TYPE_TRANSFER) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "账单类型只能为1(收入)、2(支出)或3(转账)");
        }
        if (request.getAmount() != null && request.getAmount().signum() <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "金额必须大于0");
        }

        // 构造合并后的新账单
        Bill merged = new Bill();
        merged.setType(request.getType() == null ? old.getType() : request.getType());
        merged.setAccountId(request.getAccountId() == null ? old.getAccountId() : request.getAccountId());
        merged.setTransferAccountId(request.getTransferAccountId() == null ? old.getTransferAccountId() : request.getTransferAccountId());
        merged.setCategoryId(request.getCategoryId() == null ? old.getCategoryId() : request.getCategoryId());
        merged.setAmount(request.getAmount() == null ? old.getAmount() : request.getAmount());
        merged.setBillTime(request.getBillTime() == null ? old.getBillTime() : parseDateTime(request.getBillTime()));
        merged.setRemark(request.getRemark() == null ? old.getRemark() : request.getRemark());
        merged.setUserId(userId);
        validateRequest(userId, merged);

        // 旧账单冲正，新账单生效
        applyBalance(userId, old, -1);
        applyBalance(userId, merged, 1);

        Bill update = new Bill();
        update.setId(id);
        update.setType(merged.getType());
        update.setAccountId(merged.getAccountId());
        update.setTransferAccountId(merged.getTransferAccountId());
        update.setCategoryId(merged.getCategoryId());
        update.setAmount(merged.getAmount());
        update.setBillTime(merged.getBillTime());
        update.setRemark(merged.getRemark());
        billMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long id) {
        Bill bill = requireOwnBill(userId, id);
        applyBalance(userId, bill, -1);
        billMapper.deleteById(id);
    }

    @Override
    public void export(Long userId, Integer type, Long accountId, Long categoryId,
                       String startTime, String endTime, String keyword, Writer writer) {
        LocalDateTime start = startTime == null || startTime.isBlank() ? null : parseStart(startTime);
        LocalDateTime end = endTime == null || endTime.isBlank() ? null : parseEnd(endTime);
        var wrapper = Wrappers.<Bill>lambdaQuery()
                .eq(Bill::getUserId, userId)
                .eq(type != null, Bill::getType, type)
                .eq(accountId != null, Bill::getAccountId, accountId)
                .eq(categoryId != null, Bill::getCategoryId, categoryId)
                .ge(start != null, Bill::getBillTime, start)
                .le(end != null, Bill::getBillTime, end)
                .like(StringUtils.hasText(keyword), Bill::getRemark, keyword)
                .orderByDesc(Bill::getBillTime, Bill::getId);
        List<BillVO> vos = buildVOs(userId, billMapper.selectList(wrapper));

        try {
            StringBuilder sb = new StringBuilder("\uFEFF");
            sb.append("流水号,类型,账户,转入账户,分类,金额,记账时间,备注\n");
            for (BillVO vo : vos) {
                sb.append(vo.getId()).append(',')
                  .append(typeText(vo.getType())).append(',')
                  .append(csv(vo.getAccountName())).append(',')
                  .append(csv(vo.getTransferAccountName())).append(',')
                  .append(csv(vo.getCategoryName())).append(',')
                  .append(vo.getAmount()).append(',')
                  .append(vo.getBillTime() == null ? "" : vo.getBillTime().format(DATE_TIME)).append(',')
                  .append(csv(vo.getRemark())).append('\n');
            }
            writer.write(sb.toString());
            writer.flush();
        } catch (Exception e) {
            throw new BusinessException(ResultCode.SERVER_ERROR, "导出失败");
        }
    }

    // ==================== 私有方法 ====================

    private void validateRequest(Long userId, Bill request) {
        Integer type = request.getType();
        if (type == null || (type != TYPE_INCOME && type != TYPE_EXPENSE && type != TYPE_TRANSFER)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "账单类型只能为1(收入)、2(支出)或3(转账)");
        }
        if (request.getAmount() == null || request.getAmount().signum() <= 0
                || request.getAmount().scale() > 2) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "金额必须大于0且最多两位小数");
        }
        Account account = requireAccount(userId, request.getAccountId());

        if (type == TYPE_TRANSFER) {
            if (request.getTransferAccountId() == null) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "转账必须指定转入账户");
            }
            if (request.getTransferAccountId().equals(request.getAccountId())) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "转账账户不能与转出账户相同");
            }
            requireAccount(userId, request.getTransferAccountId());
        } else {
            if (request.getCategoryId() == null) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "收入/支出必须指定分类");
            }
            requireCategory(userId, request.getCategoryId(), type);
        }
    }

    private void fillBillFields(Bill bill, BillRequest request) {
        bill.setType(request.getType());
        bill.setAccountId(request.getAccountId());
        bill.setTransferAccountId(request.getTransferAccountId());
        bill.setCategoryId(request.getCategoryId());
        bill.setAmount(request.getAmount());
        bill.setBillTime(request.getBillTime() == null || request.getBillTime().isBlank()
                ? LocalDateTime.now() : parseDateTime(request.getBillTime()));
        bill.setRemark(request.getRemark());
        bill.setStatus(1);
    }

    /**
     * 余额联动：delta=1 生效，delta=-1 冲正。
     * 收入：账户余额 +amount；支出：账户余额 -amount；转账：转出 -amount，转入 +amount。
     */
    private void applyBalance(Long userId, Bill bill, int delta) {
        BigDecimal amount = bill.getAmount();
        Integer type = bill.getType();
        if (type == TYPE_TRANSFER) {
            Account from = requireAccount(userId, bill.getAccountId());
            Account to = requireAccount(userId, bill.getTransferAccountId());
            // 转出账户减 amount，转入账户加 amount；delta=-1 时反向冲正
            changeBalance(from, amount.multiply(new BigDecimal(delta)).negate());
            changeBalance(to, amount.multiply(new BigDecimal(delta)));
        } else if (type == TYPE_INCOME) {
            Account account = requireAccount(userId, bill.getAccountId());
            changeBalance(account, amount.multiply(new BigDecimal(delta)));
        } else if (type == TYPE_EXPENSE) {
            Account account = requireAccount(userId, bill.getAccountId());
            changeBalance(account, amount.multiply(new BigDecimal(delta)).negate());
        }
    }

    private void changeBalance(Account account, BigDecimal delta) {
        BigDecimal balance = account.getBalance() == null ? BigDecimal.ZERO : account.getBalance();
        Account update = new Account();
        update.setId(account.getId());
        update.setBalance(balance.add(delta).setScale(2, java.math.RoundingMode.HALF_UP));
        accountMapper.updateById(update);
    }

    private Account requireAccount(Long userId, Long accountId) {
        Account account = accountMapper.selectById(accountId);
        if (account == null || account.getStatus() == null || account.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "账户不存在或已停用");
        }
        if (!account.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权使用该账户");
        }
        return account;
    }

    private Category requireCategory(Long userId, Long categoryId, Integer type) {
        Category category = categoryMapper.selectById(categoryId);
        if (category == null || category.getStatus() == null || category.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分类不存在或已停用");
        }
        if (!category.getType().equals(type)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分类类型与账单类型不匹配");
        }
        if (!category.getUserId().equals(userId) && category.getUserId() != 0L) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权使用该分类");
        }
        return category;
    }

    private Bill requireOwnBill(Long userId, Long id) {
        Bill bill = billMapper.selectById(id);
        if (bill == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "账单不存在或已删除");
        }
        if (!bill.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作该账单");
        }
        return bill;
    }

    private List<BillVO> buildVOs(Long userId, List<Bill> bills) {
        Map<Long, String> accountNames = new HashMap<>();
        Map<Long, String> categoryNames = new HashMap<>();
        Set<Long> accountIds = bills.stream()
                .flatMap(b -> java.util.stream.Stream.of(b.getAccountId(), b.getTransferAccountId()))
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> categoryIds = bills.stream().map(Bill::getCategoryId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        if (!accountIds.isEmpty()) {
            accountMapper.selectList(Wrappers.<Account>lambdaQuery().in(Account::getId, accountIds))
                    .forEach(a -> accountNames.put(a.getId(), a.getName()));
        }
        if (!categoryIds.isEmpty()) {
            categoryMapper.selectList(Wrappers.<Category>lambdaQuery().in(Category::getId, categoryIds))
                    .forEach(c -> categoryNames.put(c.getId(), c.getName()));
        }
        return bills.stream().map(b -> {
            BillVO vo = toVO(userId, b);
            vo.setAccountName(accountNames.get(b.getAccountId()));
            vo.setTransferAccountName(b.getTransferAccountId() == null ? null : accountNames.get(b.getTransferAccountId()));
            vo.setCategoryName(b.getCategoryId() == null ? null : categoryNames.get(b.getCategoryId()));
            return vo;
        }).collect(Collectors.toList());
    }

    private BillVO toVO(Long userId, Bill bill) {
        BillVO vo = new BillVO();
        vo.setId(bill.getId());
        vo.setUserId(bill.getUserId());
        vo.setAccountId(bill.getAccountId());
        vo.setTransferAccountId(bill.getTransferAccountId());
        vo.setCategoryId(bill.getCategoryId());
        vo.setType(bill.getType());
        vo.setAmount(bill.getAmount());
        vo.setBillTime(bill.getBillTime());
        vo.setRemark(bill.getRemark());
        vo.setCreateTime(bill.getCreatedAt());
        vo.setUpdateTime(bill.getUpdatedAt());
        return vo;
    }

    private LocalDateTime parseDateTime(String value) {
        try {
            return LocalDateTime.parse(value, DATE_TIME);
        } catch (Exception e) {
            try {
                return LocalDate.parse(value, DATE).atStartOfDay();
            } catch (Exception ex) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "时间格式必须为 yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd");
            }
        }
    }

    private LocalDateTime parseStart(String value) {
        return parseDateTime(value);
    }

    private LocalDateTime parseEnd(String value) {
        LocalDateTime end = parseDateTime(value);
        if (value.length() == 10) {
            return end.plusDays(1).minusNanos(1);
        }
        return end;
    }

    private String typeText(Integer type) {
        if (type == null) {
            return "";
        }
        return switch (type) {
            case TYPE_INCOME -> "收入";
            case TYPE_EXPENSE -> "支出";
            case TYPE_TRANSFER -> "转账";
            default -> "";
        };
    }

    private String csv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}