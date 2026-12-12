package com.finance.backend.controller;

import com.finance.backend.common.Result;
import com.finance.backend.common.UserContext;
import com.finance.backend.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping("/summary")
    public Result<Map<String, Object>> summary(@RequestParam(required = false) String month) {
        return Result.success(statisticsService.summary(UserContext.getUserId(), month));
    }

    @GetMapping("/trend")
    public Result<Map<String, Object>> trend(@RequestParam(defaultValue = "6") int months) {
        return Result.success(statisticsService.trend(UserContext.getUserId(), months));
    }

    @GetMapping("/category")
    public Result<List<Map<String, Object>>> categories(@RequestParam(required = false) String month,
                                                         @RequestParam(defaultValue = "2") int type) {
        return Result.success(statisticsService.categories(UserContext.getUserId(), month, type));
    }
}
