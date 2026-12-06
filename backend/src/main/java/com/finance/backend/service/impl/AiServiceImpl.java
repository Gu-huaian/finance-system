package com.finance.backend.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.finance.backend.common.BusinessException;
import com.finance.backend.common.ResultCode;
import com.finance.backend.entity.AiRecord;
import com.finance.backend.mapper.AiRecordMapper;
import com.finance.backend.service.AiService;
import com.finance.backend.service.StatService;
import com.finance.backend.vo.AiAnalyzeVO;
import com.finance.backend.vo.AiClassifyVO;
import com.finance.backend.vo.AiSummaryVO;
import com.finance.backend.vo.MonthlyStatVO;
import com.finance.backend.vo.PageVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * AI 智能记账（Mock 模式）
 * <p>识别采用关键词字典 + 金额正则的规则解析；分析/总结基于月度真实统计数据生成。
 * 后续对接真实大模型时仅需替换本类内部实现，对外契约不变。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiServiceImpl implements AiService {

    private static final Pattern AMOUNT_PATTERN = Pattern.compile("(\\d+(?:\\.\\d+)?)");

    /** 消费关键词 → 分类名称（命中越多置信度越高） */
    private static final Map<String, String> KEYWORD_CATEGORY = new LinkedHashMap<>();

    static {
        // 支出类
        KEYWORD_CATEGORY.put("星巴克", "餐饮");
        KEYWORD_CATEGORY.put("咖啡", "餐饮");
        KEYWORD_CATEGORY.put("奶茶", "餐饮");
        KEYWORD_CATEGORY.put("外卖", "餐饮");
        KEYWORD_CATEGORY.put("餐厅", "餐饮");
        KEYWORD_CATEGORY.put("火锅", "餐饮");
        KEYWORD_CATEGORY.put("打车", "交通");
        KEYWORD_CATEGORY.put("滴滴", "交通");
        KEYWORD_CATEGORY.put("地铁", "交通");
        KEYWORD_CATEGORY.put("公交", "交通");
        KEYWORD_CATEGORY.put("加油", "交通");
        KEYWORD_CATEGORY.put("机票", "交通");
        KEYWORD_CATEGORY.put("淘宝", "购物");
        KEYWORD_CATEGORY.put("京东", "购物");
        KEYWORD_CATEGORY.put("拼多多", "购物");
        KEYWORD_CATEGORY.put("商城", "购物");
        KEYWORD_CATEGORY.put("超市", "购物");
        KEYWORD_CATEGORY.put("电影", "娱乐");
        KEYWORD_CATEGORY.put("游戏", "娱乐");
        KEYWORD_CATEGORY.put("KTV", "娱乐");
        KEYWORD_CATEGORY.put("旅游", "娱乐");
        KEYWORD_CATEGORY.put("酒店", "娱乐");
        KEYWORD_CATEGORY.put("房租", "居住");
        KEYWORD_CATEGORY.put("水电", "居住");
        KEYWORD_CATEGORY.put("物业", "居住");
        KEYWORD_CATEGORY.put("医院", "医疗");
        KEYWORD_CATEGORY.put("挂号", "医疗");
        KEYWORD_CATEGORY.put("药", "医疗");
        KEYWORD_CATEGORY.put("学费", "教育");
        KEYWORD_CATEGORY.put("培训", "教育");
        KEYWORD_CATEGORY.put("书籍", "教育");
        KEYWORD_CATEGORY.put("话费", "其他");
        KEYWORD_CATEGORY.put("流量", "其他");
        KEYWORD_CATEGORY.put("宽带", "其他");
        // 收入类
        KEYWORD_CATEGORY.put("工资", "工资");
        KEYWORD_CATEGORY.put("奖金", "奖金");
        KEYWORD_CATEGORY.put("报销", "其他");
        KEYWORD_CATEGORY.put("分红", "理财收益");
        KEYWORD_CATEGORY.put("利息", "理财收益");
    }

    private final AiRecordMapper aiRecordMapper;
    private final StatService statService;
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public AiAnalyzeVO analyze(Long userId, String month) {
        validateMonth(month);

        MonthlyStatVO stat = statService.monthlyStat(userId, month);

        AiAnalyzeVO vo = new AiAnalyzeVO();
        vo.setMonth(month);
        vo.setAnalysis(buildAnalysis(month, stat));
        vo.setUnreasonablePoints(buildUnreasonablePoints(stat));
        vo.setSuggestions(Arrays.asList(
                "为高频消费分类设置月度预算，超支前自动预警",
                "对单笔大额支出（如超过当月日均支出3倍）增加签字确认流程",
                "月末对照分类占比，将前三大分类的下月预算下调 10%~15%"
        ));
        return vo;
    }

    @Override
    public AiClassifyVO classify(Long userId, String text) {
        if (!StringUtils.hasText(text)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "账单描述不能为空");
        }

        AiClassifyVO vo = new AiClassifyVO();
        vo.setOriginalText(text);

        String lower = text.toLowerCase(Locale.ROOT);
        String category = "其他";
        int hits = 0;
        for (Map.Entry<String, String> entry : KEYWORD_CATEGORY.entrySet()) {
            if (lower.contains(entry.getKey().toLowerCase(Locale.ROOT))) {
                category = entry.getValue();
                hits++;
            }
        }
        vo.setCategoryName(category);

        Matcher matcher = AMOUNT_PATTERN.matcher(text);
        BigDecimal amount = matcher.find() ? new BigDecimal(matcher.group(1)) : BigDecimal.ZERO;
        vo.setAmount(amount);

        double confidence;
        confidence = hits > 0
                ? 0.80 + ThreadLocalRandom.current().nextDouble(0.15)
                : 0.50 + ThreadLocalRandom.current().nextDouble(0.08);
        vo.setConfidence(BigDecimal.valueOf(confidence).setScale(2, RoundingMode.HALF_UP));

        saveClassifyLog(userId, vo);
        return vo;
    }

    @Override
    public AiSummaryVO summary(Long userId, String month) {
        validateMonth(month);

        MonthlyStatVO stat = statService.monthlyStat(userId, month);

        AiSummaryVO vo = new AiSummaryVO();
        vo.setMonth(month);
        vo.setSummary(buildSummary(month, stat));
        return vo;
    }

    @Override
    public PageVO<Map<String, Object>> pageClassifyLogs(Long userId, long pageNum, long pageSize) {
        long total = aiRecordMapper.selectCount(
                Wrappers.<AiRecord>lambdaQuery().eq(AiRecord::getUserId, userId));
        long offset = Math.max(0, (pageNum - 1) * pageSize);
        List<AiRecord> records = aiRecordMapper.selectList(
                Wrappers.<AiRecord>lambdaQuery()
                        .eq(AiRecord::getUserId, userId)
                        .orderByDesc(AiRecord::getId)
                        .last("LIMIT " + offset + ", " + pageSize));
        List<Map<String, Object>> rows = records.stream().map(r -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", r.getId());
            row.put("requestText", r.getRequestText());
            row.put("billId", r.getBillId());
            row.put("status", r.getStatus());
            row.put("createdAt", r.getCreatedAt());
            row.put("parseResult", parseJson(r.getParseResult()));
            return row;
        }).collect(Collectors.toList());
        return new PageVO<>(total, rows);
    }

    // ==================== 私有方法 ====================

    /** 识别结果落库（解析结果以 JSON 存储，便于后续审计） */
    private void saveClassifyLog(Long userId, AiClassifyVO vo) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("categoryName", vo.getCategoryName());
        result.put("amount", vo.getAmount());
        result.put("confidence", vo.getConfidence());
        try {
            AiRecord record = new AiRecord();
            record.setUserId(userId);
            record.setRequestText(vo.getOriginalText());
            record.setParseResult(OBJECT_MAPPER.writeValueAsString(result));
            record.setStatus(1);
            record.setCreatedAt(LocalDateTime.now());
            aiRecordMapper.insert(record);
        } catch (JsonProcessingException e) {
            log.warn("[AI] 识别结果序列化失败: {}", e.getMessage());
        }
    }

    /** 构建消费分析文案（基于真实月度统计） */
    private String buildAnalysis(String month, MonthlyStatVO stat) {
        List<MonthlyStatVO.NameAmount> top = stat.getCategoryStats();
        StringBuilder sb = new StringBuilder();
        sb.append(month).append(" 消费结构分析：\n");
        sb.append("本月收入 ").append(stat.getTotalIncome()).append(" 元，支出 ")
                .append(stat.getTotalExpense()).append(" 元，结余 ")
                .append(stat.getBalance()).append(" 元。\n");
        if (top.isEmpty()) {
            sb.append("本月暂无支出记录，继续保持理性消费。");
            return sb.toString();
        }
        sb.append("支出按分类排序：");
        for (int i = 0; i < Math.min(3, top.size()); i++) {
            MonthlyStatVO.NameAmount item = top.get(i);
            sb.append(item.getName()).append(" ").append(item.getAmount()).append(" 元");
            if (i < Math.min(3, top.size()) - 1) {
                sb.append("、");
            }
        }
        sb.append("。\n");
        if (stat.getTotalExpense().signum() > 0) {
            MonthlyStatVO.NameAmount first = top.get(0);
            BigDecimal ratio = first.getAmount().multiply(new BigDecimal("100"))
                    .divide(stat.getTotalExpense(), 1, RoundingMode.HALF_UP);
            sb.append("其中 ").append(first.getName()).append(" 占比约 ").append(ratio)
                    .append("%，为最大支出项。");
        }
        return sb.toString();
    }

    /** 不合理消费点（基于统计自动识别） */
    private List<String> buildUnreasonablePoints(MonthlyStatVO stat) {
        if (stat.getCategoryStats() == null || stat.getCategoryStats().isEmpty()) {
            return Arrays.asList("本月暂无支出，无需优化");
        }
        List<String> points = new java.util.ArrayList<>();
        MonthlyStatVO.NameAmount first = stat.getCategoryStats().get(0);
        BigDecimal ratio = stat.getTotalExpense().signum() > 0
                ? first.getAmount().multiply(new BigDecimal("100"))
                        .divide(stat.getTotalExpense(), 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        points.add(first.getName() + " 支出占比约 " + ratio + "%，为消费榜首，建议关注");
        if (stat.getBalance().signum() < 0) {
            points.add("本月支出超出收入，处于透支状态，需控制消费节奏");
        }
        return points;
    }

    /** 构建月度总结文案（基于真实月度统计） */
    private String buildSummary(String month, MonthlyStatVO stat) {
        StringBuilder sb = new StringBuilder();
        sb.append(month).append(" 月度账单总结\n");
        sb.append("💰 本月收入 ").append(stat.getTotalIncome()).append(" 元，支出 ")
                .append(stat.getTotalExpense()).append(" 元，结余 ")
                .append(stat.getBalance()).append(" 元。\n");
        if (stat.getCategoryStats() != null && !stat.getCategoryStats().isEmpty()) {
            MonthlyStatVO.NameAmount first = stat.getCategoryStats().get(0);
            sb.append("🍜 主要支出为 ").append(first.getName()).append("（")
                    .append(first.getAmount()).append(" 元），注意控制该方向的消费频次哦～\n");
        }
        sb.append("💡 理财建议：坚持记账，下月预留 10% 应急资金，量入为出。");
        return sb.toString();
    }

    /** 月份格式校验：yyyy-MM */
    private void validateMonth(String month) {
        if (!StringUtils.hasText(month) || !month.matches("^\\d{4}-(0[1-9]|1[0-2])$")) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "月份格式必须为 yyyy-MM");
        }
    }

    /** 安全解析 JSON 字符串 */
    @SuppressWarnings("unchecked")
    private Map<String, Object> parseJson(String json) {
        if (!StringUtils.hasText(json)) {
            return Map.of();
        }
        try {
            return OBJECT_MAPPER.readValue(json, Map.class);
        } catch (JsonProcessingException e) {
            log.warn("[AI] 解析历史记录失败: {}", e.getMessage());
            return Map.of();
        }
    }
}