package com.finance.backend.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.finance.backend.common.BusinessException;
import com.finance.backend.common.ResultCode;
import com.finance.backend.dto.AiConfirmRequest;
import com.finance.backend.dto.BillRequest;
import com.finance.backend.entity.Account;
import com.finance.backend.entity.AiRecord;
import com.finance.backend.entity.Category;
import com.finance.backend.mapper.AccountMapper;
import com.finance.backend.mapper.AiRecordMapper;
import com.finance.backend.mapper.CategoryMapper;
import com.finance.backend.service.AiService;
import com.finance.backend.service.BillService;
import com.finance.backend.vo.AiRecordVO;
import com.finance.backend.vo.PageVO;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class AiServiceImpl implements AiService {

    private static final long SYSTEM_USER_ID = 0L;
    private static final Pattern MONTH_DAY = Pattern.compile("(?<!\\d)(\\d{1,2})月(\\d{1,2})[日号]");
    private static final Pattern GROUPED_AMOUNT = Pattern.compile("(?<![\\d.,])\\d{1,3}(?:,\\d{3})+(?![\\d,])");
    private static final Pattern DATE_PATTERN = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
    private static final Pattern AMOUNT_PATTERN = Pattern.compile("(?<!\\d)(\\d+(?:\\.\\d{1,2})?)(?!\\d)");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ISO_LOCAL_DATE;

    private final AiRecordMapper aiRecordMapper;
    private final AccountMapper accountMapper;
    private final CategoryMapper categoryMapper;
    private final BillService billService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> parse(Long userId, String text) {
        if (!StringUtils.hasText(text) || text.trim().length() > 300) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "记账描述不能为空且不能超过300字符");
        }
        String requestText = text.trim();
        Map<String, Object> parsed = parseText(userId, requestText);
        AiRecord record = new AiRecord();
        record.setUserId(userId);
        record.setRequestText(requestText);
        record.setStatus(parsed.get("amount") == null ? 2 : 1);
        if (parsed.get("amount") == null && !parsed.containsKey("hint")) {
            parsed = Map.of("hint", "请补充一笔明确的金额和收支方向");
        }
        record.setParseResult(writeJson(parsed));
        aiRecordMapper.insert(record);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("recordId", record.getId());
        result.put("parsed", parsed.get("amount") == null ? null : parsed);
        result.put("needConfirm", parsed.get("amount") != null);
        if (parsed.containsKey("hint")) result.put("hint", parsed.get("hint"));
        return result;
    }

    @Override
    public PageVO<AiRecordVO> list(Long userId, int current, int size, String filter) {
        var query = Wrappers.<AiRecord>lambdaQuery().eq(AiRecord::getUserId, userId);
        switch (filter) {
            case "posted" -> query.eq(AiRecord::getStatus, 3).isNotNull(AiRecord::getBillId);
            case "draft" -> query.eq(AiRecord::getStatus, 1).isNull(AiRecord::getBillId)
                    .like(AiRecord::getParseResult, "\"type\"");
            case "failed" -> query.eq(AiRecord::getStatus, 2);
            case "all" -> { }
            default -> throw new BusinessException(ResultCode.BAD_REQUEST, "无效的记录筛选条件");
        }
        query.orderByDesc(AiRecord::getCreatedAt).orderByDesc(AiRecord::getId);
        Page<AiRecord> result = aiRecordMapper.selectPage(
                new Page<>(Math.max(1, current), Math.min(Math.max(size, 1), 50)), query);
        return new PageVO<>(result.getTotal(), result.getRecords().stream().map(this::toVO).toList());
    }

    @Override
    public AiRecordVO getById(Long userId, Long id) {
        return toVO(requireRecord(userId, id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> confirm(Long userId, Long id, AiConfirmRequest request) {
        AiRecord record = requireRecord(userId, id);
        if (record.getStatus() == null || record.getStatus() != 1 || !StringUtils.hasText(record.getParseResult())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "此记录无法确认入账");
        }
        Map<String, Object> parsed = readJson(record.getParseResult());
        if (request != null && request.getConfirmedData() != null) parsed.putAll(request.getConfirmedData());
        BillRequest bill = new BillRequest();
        bill.setType(integerValue(parsed.get("type")));
        bill.setAccountId(longValue(parsed.get("accountId")));
        bill.setTransferAccountId(longValue(parsed.get("transferAccountId")));
        bill.setCategoryId(longValue(parsed.get("categoryId")));
        bill.setAmount(decimalValue(parsed.get("amount")));
        bill.setBillTime(stringValue(parsed.get("billTime")));
        bill.setRemark(stringValue(parsed.get("remark")));
        var saved = billService.create(userId, bill);
        Long billId = saved.getId();
        // 已入账记录展示用户最终确认的账单，原始描述仍保留在 requestText。
        var confirmed = new LinkedHashMap<String, Object>();
        confirmed.put("type", saved.getType());
        confirmed.put("amount", saved.getAmount());
        confirmed.put("accountId", saved.getAccountId());
        confirmed.put("accountName", saved.getAccountName());
        confirmed.put("categoryId", saved.getCategoryId());
        confirmed.put("categoryName", saved.getCategoryName());
        confirmed.put("billTime", saved.getBillTime().toLocalDate().toString());
        confirmed.put("remark", saved.getRemark());
        record.setParseResult(writeJson(confirmed));
        record.setBillId(billId);
        record.setStatus(3);
        aiRecordMapper.updateById(record);
        return Map.of("billId", billId);
    }

    private Map<String, Object> parseText(Long userId, String input) {
        String text = input;
        if (text.contains("转账")) {
            return Map.of("hint", "请在账单明细中选择转账，并指定转出和转入账户");
        }
        Matcher chineseDate = MONTH_DAY.matcher(text);
        if (chineseDate.find()) {
            try {
                LocalDate date = LocalDate.of(LocalDate.now().getYear(),
                        Integer.parseInt(chineseDate.group(1)), Integer.parseInt(chineseDate.group(2)));
                text = chineseDate.replaceFirst(date.toString());
            } catch (java.time.DateTimeException e) {
                return Map.of("hint", "日期无效，请核对后重新输入");
            }
        }
        String withoutDates = DATE_PATTERN.matcher(text).replaceAll(" ");
        withoutDates = GROUPED_AMOUNT.matcher(withoutDates).replaceAll(m -> m.group().replace(",", ""));
        Matcher matcher = AMOUNT_PATTERN.matcher(withoutDates);
        BigDecimal amount = null;
        if (matcher.find()) {
            try {
                amount = new BigDecimal(matcher.group(1));
                if (matcher.find()) amount = null;
            } catch (NumberFormatException ignored) {
                amount = null;
            }
        }

        boolean income = text.matches(".*(工资|薪水|奖金|兼职|到账|收入|收到|收款|退款|报销).*" );
        int type = income ? 1 : 2;
        List<Category> categories = categoryMapper.selectList(Wrappers.<Category>lambdaQuery()
                .and(query -> query.eq(Category::getUserId, userId).or().eq(Category::getUserId, SYSTEM_USER_ID))
                .eq(Category::getType, type).eq(Category::getStatus, 1)
                .orderByAsc(Category::getSortOrder, Category::getId));
        Category category = categories.stream().filter(item -> StringUtils.hasText(item.getName()) && input.contains(item.getName()))
                .findFirst().orElseGet(() -> inferCategory(categories, input, income));

        List<Account> accounts = accountMapper.selectList(Wrappers.<Account>lambdaQuery()
                .eq(Account::getUserId, userId).eq(Account::getStatus, 1).orderByAsc(Account::getId));
        List<Account> matches = accounts.stream().filter(account -> accountMatches(account, input)).toList();
        Account account = matches.size() == 1 ? matches.get(0) : accounts.size() == 1 && matches.isEmpty() ? accounts.get(0) : null;

        LocalDate billDate = LocalDate.now();
        Matcher dateMatcher = DATE_PATTERN.matcher(text);
        if (dateMatcher.find()) {
            try {
                billDate = LocalDate.parse(dateMatcher.group(), DATE);
            } catch (RuntimeException ignored) {
                return Map.of("hint", "日期无效，请核对后重新输入");
            }
        } else if (text.contains("前天")) {
            billDate = billDate.minusDays(2);
        } else if (text.contains("昨天")) {
            billDate = billDate.minusDays(1);
        }

        Map<String, Object> parsed = new LinkedHashMap<>();
        parsed.put("type", type);
        parsed.put("amount", amount);
        parsed.put("accountId", account == null ? null : account.getId());
        parsed.put("accountName", account == null ? null : account.getName());
        parsed.put("categoryId", category == null ? null : category.getId());
        parsed.put("categoryName", category == null ? null : category.getName());
        parsed.put("billTime", billDate.format(DATE));
        return parsed;
    }

    private Category inferCategory(List<Category> categories, String text, boolean income) {
        Map<String, List<String>> keywords = Map.of(
                "餐饮", List.of("饭", "餐", "午饭", "午餐", "早餐", "晚餐", "咖啡", "奶茶"),
                "交通", List.of("地铁", "公交", "打车", "交通", "车费"),
                "购物", List.of("衣服", "超市", "购物", "淘宝", "京东"),
                "居住", List.of("房租", "物业", "水电"),
                "娱乐", List.of("电影", "游戏", "娱乐"),
                "工资", List.of("工资", "薪水"),
                "奖金", List.of("奖金"),
                "兼职", List.of("兼职", "稿费"),
                "理财收益", List.of("分红", "利息", "理财")
        );
        for (Map.Entry<String, List<String>> entry : keywords.entrySet()) {
            if ((income && List.of("工资", "奖金", "兼职", "理财收益").contains(entry.getKey()))
                    || (!income && !List.of("工资", "奖金", "兼职", "理财收益").contains(entry.getKey()))) {
                if (entry.getValue().stream().anyMatch(text::contains)) {
                    Category category = categories.stream().filter(item -> item.getName().equals(entry.getKey())).findFirst().orElse(null);
                    if (category != null) return category;
                }
            }
        }
        return categories.stream().filter(item -> item.getName().equals(income ? "其他" : "其他"))
                .findFirst().orElse(categories.isEmpty() ? null : categories.get(categories.size() - 1));
    }

    private boolean accountMatches(Account account, String text) {
        if (StringUtils.hasText(account.getName()) && text.contains(account.getName())) return true;
        return switch (account.getType() == null ? 0 : account.getType()) {
            case 1 -> text.contains("现金");
            case 3 -> text.contains("支付宝");
            case 4 -> text.contains("微信");
            default -> false;
        };
    }

    private AiRecord requireRecord(Long userId, Long id) {
        AiRecord record = aiRecordMapper.selectOne(Wrappers.<AiRecord>lambdaQuery()
                .eq(AiRecord::getId, id).eq(AiRecord::getUserId, userId));
        if (record == null) throw new BusinessException(ResultCode.NOT_FOUND, "AI记录不存在");
        return record;
    }

    private AiRecordVO toVO(AiRecord record) {
        AiRecordVO vo = new AiRecordVO();
        vo.setId(record.getId());
        vo.setUserId(record.getUserId());
        vo.setRequestText(record.getRequestText());
        vo.setParseResult(record.getParseResult());
        vo.setBillId(record.getBillId());
        vo.setStatus(record.getStatus());
        vo.setCreateTime(record.getCreatedAt());
        return vo;
    }

    private String writeJson(Map<String, Object> data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.SERVER_ERROR, "AI解析结果保存失败");
        }
    }

    private Map<String, Object> readJson(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            throw new BusinessException(ResultCode.SERVER_ERROR, "AI解析记录格式错误");
        }
    }

    private Integer integerValue(Object value) {
        return value == null ? null : new BigDecimal(value.toString()).intValueExact();
    }

    private Long longValue(Object value) {
        return value == null ? null : new BigDecimal(value.toString()).longValueExact();
    }

    private BigDecimal decimalValue(Object value) {
        return value == null ? null : new BigDecimal(value.toString());
    }

    private String stringValue(Object value) {
        return value == null ? null : value.toString();
    }
}
