package com.finance.backend.service;

import com.finance.backend.dto.AccountRequest;
import com.finance.backend.vo.AccountVO;

import java.util.List;

public interface AccountService {

    List<AccountVO> list(Long userId);

    AccountVO getById(Long userId, Long id);

    AccountVO create(Long userId, AccountRequest request);

    void update(Long userId, Long id, AccountRequest request);

    String delete(Long userId, Long id);
}