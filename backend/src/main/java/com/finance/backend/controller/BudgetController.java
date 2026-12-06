package com.finance.backend.controller;

import com.finance.backend.common.Result;
import com.finance.backend.common.UserContext;
import com.finance.backend.dto.BudgetRequest;
import com.finance.backend.service.BudgetService;
import com.finance.backend.vo.BudgetCurrentVO;
import com.finance.backend.vo.BudgetVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/budget")
@RequiredArgsConstructor
public class BudgetController {

    private final BudgetService budgetService;

    @PostMapping("/set")
    public Result<Long> set(@Valid @RequestBody BudgetRequest request) {
        return Result.success(budgetService.setBudget(UserContext.getUserId(), request));
    }

    @GetMapping("/current")
    public Result<BudgetCurrentVO> current(@RequestParam(required = false) String month) {
        return Result.success(budgetService.getCurrent(UserContext.getUserId(), month));
    }

    @GetMapping("/list")
    public Result<List<BudgetVO>> list(@RequestParam(required = false) String month) {
        return Result.success(budgetService.listBudgets(UserContext.getUserId(), month));
    }
}