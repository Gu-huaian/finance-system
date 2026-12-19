package com.finance.backend.controller;

import com.finance.backend.common.Result;
import com.finance.backend.common.UserContext;
import com.finance.backend.dto.BillRequest;
import com.finance.backend.service.BillService;
import com.finance.backend.vo.BillVO;
import com.finance.backend.vo.PageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/bills")
@RequiredArgsConstructor
public class BillController {

    private final BillService billService;

    @GetMapping
    public Result<PageVO<BillVO>> list(@RequestParam Map<String, String> filters,
                                       @RequestParam(defaultValue = "1") int current,
                                       @RequestParam(defaultValue = "10") int size) {
        return Result.success(billService.list(UserContext.getUserId(), filters, current, size));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam Map<String, String> filters) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"bills.csv\"")
                .body(billService.export(UserContext.getUserId(), filters));
    }

    @GetMapping("/{id}")
    public Result<BillVO> getById(@PathVariable("id") Long id) {
        return Result.success(billService.getById(UserContext.getUserId(), id));
    }

    @PostMapping
    public Result<BillVO> create(@RequestBody BillRequest request) {
        return Result.success(billService.create(UserContext.getUserId(), request));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable("id") Long id, @RequestBody BillRequest request) {
        billService.update(UserContext.getUserId(), id, request);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id) {
        billService.delete(UserContext.getUserId(), id);
        return Result.success();
    }
}
