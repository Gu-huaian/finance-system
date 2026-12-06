package com.finance.backend.controller;

import com.finance.backend.common.Result;
import com.finance.backend.common.UserContext;
import com.finance.backend.service.StatService;
import com.finance.backend.vo.MonthlyStatVO;
import com.finance.backend.vo.YearlyStatVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stat")
@RequiredArgsConstructor
public class StatController {

    private final StatService statService;

    @GetMapping("/monthly")
    public Result<MonthlyStatVO> monthly(@RequestParam String month) {
        return Result.success(statService.monthlyStat(UserContext.getUserId(), month));
    }

    @GetMapping("/yearly")
    public Result<YearlyStatVO> yearly(@RequestParam int year) {
        return Result.success(statService.yearlyStat(UserContext.getUserId(), year));
    }
}