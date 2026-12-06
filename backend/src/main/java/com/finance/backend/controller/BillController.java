package com.finance.backend.controller;

import com.finance.backend.common.Result;
import com.finance.backend.common.UserContext;
import com.finance.backend.dto.BillRequest;
import com.finance.backend.service.BillService;
import com.finance.backend.vo.BillVO;
import com.finance.backend.vo.PageVO;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.OutputStreamWriter;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/bills")
@RequiredArgsConstructor
public class BillController {

    private final BillService billService;

    @GetMapping
    public Result<PageVO<BillVO>> page(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) Long accountId,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) String keyword) {
        return Result.success(billService.page(UserContext.getUserId(), current, size, type,
                accountId, categoryId, startTime, endTime, keyword));
    }

    @GetMapping("/{id}")
    public Result<BillVO> getById(@PathVariable("id") Long id) {
        return Result.success(billService.getById(UserContext.getUserId(), id));
    }

    @PostMapping
    public Result<BillVO> create(@Valid @RequestBody BillRequest request) {
        return Result.success(billService.create(UserContext.getUserId(), request));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable("id") Long id, @Valid @RequestBody BillRequest request) {
        billService.update(UserContext.getUserId(), id, request);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id) {
        billService.delete(UserContext.getUserId(), id);
        return Result.success();
    }

    @GetMapping("/export")
    public void export(HttpServletResponse response,
                       @RequestParam(required = false) Integer type,
                       @RequestParam(required = false) Long accountId,
                       @RequestParam(required = false) Long categoryId,
                       @RequestParam(required = false) String startTime,
                       @RequestParam(required = false) String endTime,
                       @RequestParam(required = false) String keyword) throws Exception {
        String filename = URLEncoder.encode("bills_" + System.currentTimeMillis() + ".csv",
                StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename*=UTF-8''" + filename);
        billService.export(UserContext.getUserId(), type, accountId, categoryId,
                startTime, endTime, keyword, new OutputStreamWriter(response.getOutputStream(), StandardCharsets.UTF_8));
    }
}