package com.finance.backend.service;

import com.finance.backend.vo.MonthlyStatVO;
import com.finance.backend.vo.YearlyStatVO;

public interface StatService {

    /** 月度统计：总支出/总收入/结余/分类汇总/近30天趋势 */
    MonthlyStatVO monthlyStat(Long userId, String month);

    /** 年度统计：12 个月收支趋势 + 年度分类支出 TOP10 */
    YearlyStatVO yearlyStat(Long userId, int year);
}