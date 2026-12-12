package com.finance.backend.service;

import com.finance.backend.dto.AccountRequest;
import com.finance.backend.entity.Account;

import java.util.List;

public interface AccountService {
    List<Account> list(Long userId);
    Account getById(Long userId, Long id);
    Account create(Long userId, AccountRequest request);
    void update(Long userId, Long id, AccountRequest request);
    Integer delete(Long userId, Long id);
}
