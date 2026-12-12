package com.finance.backend.controller;

import com.finance.backend.common.Result;
import com.finance.backend.common.UserContext;
import com.finance.backend.dto.AccountRequest;
import com.finance.backend.entity.Account;
import com.finance.backend.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @GetMapping
    public Result<List<Account>> list() {
        return Result.success(accountService.list(UserContext.getUserId()));
    }

    @GetMapping("/{id}")
    public Result<Account> getById(@PathVariable("id") Long id) {
        return Result.success(accountService.getById(UserContext.getUserId(), id));
    }

    @PostMapping
    public Result<Account> create(@RequestBody AccountRequest request) {
        return Result.success(accountService.create(UserContext.getUserId(), request));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable("id") Long id, @RequestBody AccountRequest request) {
        accountService.update(UserContext.getUserId(), id, request);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Map<String, Integer>> delete(@PathVariable("id") Long id) {
        Integer status = accountService.delete(UserContext.getUserId(), id);
        return Result.success(status == 0 ? "账户已有余额或账单记录，已改为停用状态" : "success", Map.of("status", status));
    }
}
