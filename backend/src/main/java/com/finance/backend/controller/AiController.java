package com.finance.backend.controller;

import com.finance.backend.common.Result;
import com.finance.backend.common.UserContext;
import com.finance.backend.dto.AiConfirmRequest;
import com.finance.backend.dto.AiParseRequest;
import com.finance.backend.service.AiService;
import com.finance.backend.vo.AiRecordVO;
import com.finance.backend.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;

    @PostMapping("/parse")
    public Result<Map<String, Object>> parse(@Valid @RequestBody AiParseRequest request) {
        return Result.success(aiService.parse(UserContext.getUserId(), request.getText()));
    }

    @GetMapping("/records")
    public Result<PageVO<AiRecordVO>> list(@RequestParam(defaultValue = "1") int current,
                                            @RequestParam(defaultValue = "10") int size,
                                            @RequestParam(defaultValue = "all") String filter) {
        return Result.success(aiService.list(UserContext.getUserId(), current, size, filter));
    }

    @GetMapping("/records/{id}")
    public Result<AiRecordVO> getById(@PathVariable("id") Long id) {
        return Result.success(aiService.getById(UserContext.getUserId(), id));
    }

    @PostMapping("/records/{id}/confirm")
    public Result<Map<String, Object>> confirm(@PathVariable("id") Long id,
                                                @RequestBody(required = false) AiConfirmRequest request) {
        return Result.success(aiService.confirm(UserContext.getUserId(), id, request));
    }
}
