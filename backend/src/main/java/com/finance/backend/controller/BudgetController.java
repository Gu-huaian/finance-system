package com.finance.backend.controller;

import com.finance.backend.common.Result;
import com.finance.backend.common.UserContext;
import com.finance.backend.dto.BudgetRequest;
import com.finance.backend.entity.Budget;
import com.finance.backend.service.BudgetService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/budgets")
@RequiredArgsConstructor
public class BudgetController {

    private final BudgetService budgetService;

    @GetMapping
    public Result<List<Budget>> list(@RequestParam(required = false) String month) {
        return Result.success(budgetService.list(UserContext.getUserId(), month));
    }

    @GetMapping("/progress")
    public Result<List<Map<String, Object>>> progress(@RequestParam(required = false) String month) {
        return Result.success(budgetService.progress(UserContext.getUserId(), month));
    }

    @GetMapping("/{id}")
    public Result<Budget> getById(@PathVariable("id") Long id) {
        return Result.success(budgetService.getById(UserContext.getUserId(), id));
    }

    @PostMapping
    public Result<Budget> create(@RequestBody BudgetRequest request) {
        return Result.success(budgetService.create(UserContext.getUserId(), request));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable("id") Long id, @RequestBody BudgetRequest request) {
        budgetService.update(UserContext.getUserId(), id, request);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id) {
        budgetService.delete(UserContext.getUserId(), id);
        return Result.success();
    }
}
