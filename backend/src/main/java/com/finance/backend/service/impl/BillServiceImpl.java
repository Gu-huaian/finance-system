package com.finance.backend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BillServiceImpl implements BillService {

    private static final long SYSTEM_USER_ID = 0L;
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999.99");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
            .withResolverStyle(java.time.format.ResolverStyle.STRICT);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ISO_LOCAL_DATE;

    private final BillMapper billMapper;
    private final AccountMapper accountMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public PageVO<BillVO> list(Long userId, Map<String, String> filters, int current, int size) {
        int page = Math.max(current, 1);
        int pageSize = Math.min(Math.max(size, 1), 50);
        LambdaQueryWrapper<Bill> query = filteredQuery(userId, filters).orderByDesc(Bill::getBillTime).orderByDesc(Bill::getId);
        IPage<Bill> result = billMapper.selectPage(new Page<>(page, pageSize), query);
        return new PageVO<>(result.getTotal(), toVOs(result.getRecords()));
    }

    @Override
    public BillVO getById(Long userId, Long id) {
        return toVO(requireBill(userId, id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BillVO create(Long userId, BillRequest request) {
        Bill bill = normalizeRequest(userId, request, null);
        Map<Long, Account> accounts = lockAccounts(userId, bill.getAccountId(), bill.getTransferAccountId());
        validateAccountsAndBalance(bill, null, accounts);
        bill.setUserId(userId);
        bill.setStatus(1);
        billMapper.insert(bill);
        recalculateBalances(userId, accounts.keySet());
        return toVO(bill);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long userId, Long id, BillRequest request) {
        Bill previous = requireBill(userId, id);
        Bill bill = normalizeRequest(userId, request, previous);
        Map<Long, Account> accounts = lockAccounts(userId, previous.getAccountId(), previous.getTransferAccountId(),
                bill.getAccountId(), bill.getTransferAccountId());
        validateAccountsAndBalance(bill, previous, accounts);
        bill.setId(id);
        bill.setUserId(userId);
        bill.setStatus(previous.getStatus());
        bill.setCreatedAt(previous.getCreatedAt());
        billMapper.updateById(bill);
        recalculateBalances(userId, accounts.keySet());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long id) {
        Bill bill = requireBill(userId, id);
        Map<Long, Account> accounts = lockAccounts(userId, bill.getAccountId(), bill.getTransferAccountId());
        billMapper.deleteById(id);
        recalculateBalances(userId, accounts.keySet());
    }

    @Override
    public byte[] export(Long userId, Map<String, String> filters) {
        List<Bill> bills = billMapper.selectList(filteredQuery(userId, filters)
                .orderByDesc(Bill::getBillTime).orderByDesc(Bill::getId));
        List<BillVO> records = toVOs(bills);
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"时间", "类型", "分类", "账户", "金额", "备注"});
        Map<Integer, String> types = Map.of(1, "收入", 2, "支出", 3, "转账");
        for (BillVO bill : records) {
            String accountName = bill.getType() == 3
                    ? bill.getAccountName() + " → " + bill.getTransferAccountName()
                    : bill.getAccountName();
            rows.add(new String[]{bill.getBillTime().format(DATE_TIME), types.get(bill.getType()),
                    bill.getCategoryName(), accountName, bill.getAmount().toPlainString(), bill.getRemark()});
        }
        StringBuilder csv = new StringBuilder("\uFEFF");
        for (String[] row : rows) {
            for (int i = 0; i < row.length; i++) {
                if (i > 0) csv.append(',');
                csv.append(csvCell(row[i]));
            }
            csv.append("\r\n");
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private LambdaQueryWrapper<Bill> filteredQuery(Long userId, Map<String, String> filters) {
        Map<String, String> query = filters == null ? Map.of() : filters;
        LambdaQueryWrapper<Bill> wrapper = Wrappers.<Bill>lambdaQuery().eq(Bill::getUserId, userId);
        addLongFilter(wrapper, query.get("accountId"), "accountId");
        addLongFilter(wrapper, query.get("categoryId"), "categoryId");
        String type = query.get("type");
        if (StringUtils.hasText(type)) {
            int value = parseInteger(type, "账单类型");
            if (value < 1 || value > 3) throw new BusinessException(ResultCode.BAD_REQUEST, "账单类型只能为1、2或3");
            wrapper.eq(Bill::getType, value);
        }
        String accountId = query.get("accountId");
        if (StringUtils.hasText(accountId)) {
            long value = parseLong(accountId, "账户");
            wrapper.and(nested -> nested.eq(Bill::getAccountId, value).or().eq(Bill::getTransferAccountId, value));
        }
        String categoryId = query.get("categoryId");
        if (StringUtils.hasText(categoryId)) wrapper.eq(Bill::getCategoryId, parseLong(categoryId, "分类"));
        String startTime = query.get("startTime");
        if (StringUtils.hasText(startTime)) {
            try {
                wrapper.ge(Bill::getBillTime, LocalDate.parse(startTime, DATE).atStartOfDay());
            } catch (DateTimeParseException e) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "开始日期格式必须为yyyy-MM-dd");
            }
        }
        String endTime = query.get("endTime");
        if (StringUtils.hasText(endTime)) {
            try {
                wrapper.lt(Bill::getBillTime, LocalDate.parse(endTime, DATE).plusDays(1).atStartOfDay());
            } catch (DateTimeParseException e) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "结束日期格式必须为yyyy-MM-dd");
            }
        }
        if (StringUtils.hasText(query.get("keyword"))) wrapper.like(Bill::getRemark, query.get("keyword").trim());
        return wrapper;
    }

    private void addLongFilter(LambdaQueryWrapper<Bill> wrapper, String value, String label) {
        if (StringUtils.hasText(value)) parseLong(value, label);
    }

    private Bill normalizeRequest(Long userId, BillRequest request, Bill previous) {
        if (request == null) throw new BusinessException(ResultCode.BAD_REQUEST, "请求体不能为空");
        Integer type = request.getType() == null && previous != null ? previous.getType() : request.getType();
        Long accountId = request.getAccountId() == null && previous != null ? previous.getAccountId() : request.getAccountId();
        Long transferAccountId = request.getTransferAccountId() == null && previous != null
                ? previous.getTransferAccountId() : request.getTransferAccountId();
        Long categoryId = request.getCategoryId() == null && previous != null
                ? previous.getCategoryId() : request.getCategoryId();
        BigDecimal amount = request.getAmount() == null && previous != null ? previous.getAmount() : request.getAmount();
        String time = request.getBillTime() == null && previous != null ? null : request.getBillTime();
        String remark = request.getRemark() == null && previous != null ? previous.getRemark() : request.getRemark();

        if (type == null || type < 1 || type > 3) throw new BusinessException(ResultCode.BAD_REQUEST, "请选择有效的账单类型");
        if (accountId == null) throw new BusinessException(ResultCode.BAD_REQUEST, "请选择记账账户");
        if (amount == null || amount.signum() <= 0) throw new BusinessException(ResultCode.BAD_REQUEST, "金额必须大于0");
        if (amount.scale() > 2) throw new BusinessException(ResultCode.BAD_REQUEST, "金额必须大于0且最多两位小数");
        if (amount.compareTo(MAX_AMOUNT) > 0) throw new BusinessException(ResultCode.BAD_REQUEST, "金额超出允许范围");
        if (remark != null && remark.length() > 255) throw new BusinessException(ResultCode.BAD_REQUEST, "备注不能超过255字符");

        if (type == 3) {
            if (transferAccountId == null) throw new BusinessException(ResultCode.BAD_REQUEST, "请选择转入账户");
            if (Objects.equals(accountId, transferAccountId)) throw new BusinessException(ResultCode.BAD_REQUEST, "转入账户和转出账户不能相同");
            categoryId = null;
        } else {
            if (categoryId == null) throw new BusinessException(ResultCode.BAD_REQUEST, "请选择账单分类");
            Category category = categoryMapper.selectOne(Wrappers.<Category>lambdaQuery()
                    .eq(Category::getId, categoryId)
                    .eq(Category::getStatus, 1)
                    .eq(Category::getType, type)
                    .and(query -> query.eq(Category::getUserId, userId).or().eq(Category::getUserId, SYSTEM_USER_ID)));
            if (category == null) throw new BusinessException(ResultCode.BAD_REQUEST, "分类类型与账单类型不匹配");
            transferAccountId = null;
        }

        Bill bill = new Bill();
        bill.setType(type);
        bill.setAccountId(accountId);
        bill.setTransferAccountId(transferAccountId);
        bill.setCategoryId(categoryId);
        bill.setAmount(amount);
        bill.setBillTime(time == null && previous != null ? previous.getBillTime() : parseBillTime(time));
        bill.setRemark(remark);
        return bill;
    }

    private LocalDateTime parseBillTime(String value) {
        if (!StringUtils.hasText(value)) return LocalDateTime.now();
        try {
            if (value.length() == 10) return LocalDate.parse(value, DATE).atStartOfDay();
            return LocalDateTime.parse(value, DATE_TIME);
        } catch (DateTimeParseException e) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "时间格式必须为yyyy-MM-dd HH:mm:ss或yyyy-MM-dd");
        }
    }

    private Map<Long, Account> lockAccounts(Long userId, Long... ids) {
        Set<Long> uniqueIds = new TreeSet<>(Comparator.naturalOrder());
        for (Long id : ids) if (id != null) uniqueIds.add(id);
        Map<Long, Account> locked = new LinkedHashMap<>();
        for (Long id : uniqueIds) {
            Account account = accountMapper.selectOne(Wrappers.<Account>lambdaQuery()
                    .eq(Account::getId, id).eq(Account::getUserId, userId).last("FOR UPDATE"));
            if (account == null) throw new BusinessException(ResultCode.FORBIDDEN, "无权使用该账户");
            locked.put(id, account);
        }
        return locked;
    }

    private void validateAccountsAndBalance(Bill bill, Bill previous, Map<Long, Account> accounts) {
        Account source = accounts.get(bill.getAccountId());
        if (source == null) throw new BusinessException(ResultCode.FORBIDDEN, "无权使用该账户");
        boolean sourceWasUsed = previous != null && Objects.equals(previous.getAccountId(), source.getId());
        if (source.getStatus() == null || source.getStatus() != 1 && !sourceWasUsed) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择启用中的记账账户");
        }
        if (bill.getType() == 3) {
            Account target = accounts.get(bill.getTransferAccountId());
            boolean targetWasUsed = target != null && previous != null
                    && Objects.equals(previous.getTransferAccountId(), target.getId());
            if (target == null || target.getStatus() == null || target.getStatus() != 1 && !targetWasUsed) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "请选择启用中的转入账户");
            }
        }
        if (bill.getType() == 2 || bill.getType() == 3) {
            BigDecimal available = source.getBalance();
            if (previous != null) available = available.add(reversalDelta(previous, source.getId()));
            if (available.compareTo(bill.getAmount()) < 0) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "账户余额不足");
            }
        }
    }

    private BigDecimal reversalDelta(Bill bill, Long accountId) {
        BigDecimal amount = bill.getAmount();
        if (bill.getType() == 1 && Objects.equals(bill.getAccountId(), accountId)) return amount.negate();
        if (bill.getType() == 2 && Objects.equals(bill.getAccountId(), accountId)) return amount;
        if (bill.getType() == 3 && Objects.equals(bill.getAccountId(), accountId)) return amount;
        if (bill.getType() == 3 && Objects.equals(bill.getTransferAccountId(), accountId)) return amount.negate();
        return BigDecimal.ZERO;
    }

    private void recalculateBalances(Long userId, Collection<Long> accountIds) {
        if (accountIds.isEmpty()) return;
        List<Account> accounts = accountMapper.selectList(Wrappers.<Account>lambdaQuery()
                .eq(Account::getUserId, userId).in(Account::getId, accountIds));
        List<Bill> bills = billMapper.selectList(Wrappers.<Bill>lambdaQuery().eq(Bill::getUserId, userId));
        Map<Long, BigDecimal> balances = accounts.stream().collect(Collectors.toMap(Account::getId,
                account -> account.getInitialBalance() == null ? BigDecimal.ZERO : account.getInitialBalance()));
        for (Bill bill : bills) {
            BigDecimal amount = bill.getAmount();
            if (bill.getType() == 1 && balances.containsKey(bill.getAccountId())) {
                balances.compute(bill.getAccountId(), (id, balance) -> balance.add(amount));
            } else if (bill.getType() == 2 && balances.containsKey(bill.getAccountId())) {
                balances.compute(bill.getAccountId(), (id, balance) -> balance.subtract(amount));
            } else if (bill.getType() == 3) {
                if (balances.containsKey(bill.getAccountId())) {
                    balances.compute(bill.getAccountId(), (id, balance) -> balance.subtract(amount));
                }
                if (balances.containsKey(bill.getTransferAccountId())) {
                    balances.compute(bill.getTransferAccountId(), (id, balance) -> balance.add(amount));
                }
            }
        }
        for (Account account : accounts) {
            Account update = new Account();
            update.setId(account.getId());
            update.setBalance(BalanceRules.checked(balances.get(account.getId())));
            accountMapper.updateById(update);
        }
    }

    private Bill requireBill(Long userId, Long id) {
        Bill bill = billMapper.selectOne(Wrappers.<Bill>lambdaQuery()
                .eq(Bill::getId, id).eq(Bill::getUserId, userId));
        if (bill == null) throw new BusinessException(ResultCode.NOT_FOUND, "账单不存在");
        return bill;
    }

    private List<BillVO> toVOs(List<Bill> bills) {
        if (bills.isEmpty()) return List.of();
        Set<Long> accountIds = new TreeSet<>();
        Set<Long> categoryIds = new TreeSet<>();
        for (Bill bill : bills) {
            accountIds.add(bill.getAccountId());
            if (bill.getTransferAccountId() != null) accountIds.add(bill.getTransferAccountId());
            if (bill.getCategoryId() != null) categoryIds.add(bill.getCategoryId());
        }
        Map<Long, Account> accounts = accountMapper.selectBatchIds(accountIds).stream()
                .collect(Collectors.toMap(Account::getId, Function.identity()));
        Map<Long, Category> categories = categoryIds.isEmpty() ? Map.of()
                : categoryMapper.selectBatchIds(categoryIds).stream().collect(Collectors.toMap(Category::getId, Function.identity()));
        return bills.stream().map(bill -> toVO(bill, accounts, categories)).toList();
    }

    private BillVO toVO(Bill bill) {
        return toVOs(List.of(bill)).get(0);
    }

    private BillVO toVO(Bill bill, Map<Long, Account> accounts, Map<Long, Category> categories) {
        BillVO vo = new BillVO();
        vo.setId(bill.getId());
        vo.setUserId(bill.getUserId());
        vo.setAccountId(bill.getAccountId());
        vo.setAccountName(accounts.get(bill.getAccountId()) == null ? null : accounts.get(bill.getAccountId()).getName());
        vo.setTransferAccountId(bill.getTransferAccountId());
        vo.setTransferAccountName(bill.getTransferAccountId() == null || accounts.get(bill.getTransferAccountId()) == null
                ? null : accounts.get(bill.getTransferAccountId()).getName());
        vo.setCategoryId(bill.getCategoryId());
        vo.setCategoryName(bill.getCategoryId() == null || categories.get(bill.getCategoryId()) == null
                ? null : categories.get(bill.getCategoryId()).getName());
        vo.setType(bill.getType());
        vo.setAmount(bill.getAmount());
        vo.setBillTime(bill.getBillTime());
        vo.setRemark(bill.getRemark());
        vo.setCreateTime(bill.getCreatedAt());
        vo.setUpdateTime(bill.getUpdatedAt());
        return vo;
    }

    private int parseInteger(String value, String label) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new BusinessException(ResultCode.BAD_REQUEST, label + "参数格式错误");
        }
    }

    private long parseLong(String value, String label) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new BusinessException(ResultCode.BAD_REQUEST, label + "参数格式错误");
        }
    }

    private String csvCell(String value) {
        String text = value == null ? "" : value;
        if (text.matches("^[\\s]*[=+@-].*")) text = "'" + text;
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}
