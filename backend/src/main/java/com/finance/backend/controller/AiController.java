package com.finance.backend.controller;

import com.finance.backend.common.Result;
import com.finance.backend.common.UserContext;
import com.finance.backend.dto.AiAnalyzeRequest;
import com.finance.backend.dto.AiClassifyRequest;
import com.finance.backend.dto.AiSummaryRequest;
import com.finance.backend.service.AiService;
import com.finance.backend.vo.AiAnalyzeVO;
import com.finance.backend.vo.AiClassifyVO;
import com.finance.backend.vo.AiSummaryVO;
import com.finance.backend.vo.PageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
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

    @PostMapping("/analyze")
    public Result<AiAnalyzeVO> analyze(@RequestBody AiAnalyzeRequest request) {
        return Result.success(aiService.analyze(UserContext.getUserId(), request.getMonth()));
    }

    @PostMapping("/classify")
    public Result<AiClassifyVO> classify(@RequestBody AiClassifyRequest request) {
        Long userId = request.getUserId() != null ? request.getUserId() : UserContext.getUserId();
        return Result.success(aiService.classify(userId, request.getText()));
    }

    @PostMapping("/summary")
    public Result<AiSummaryVO> summary(@RequestBody AiSummaryRequest request) {
        return Result.success(aiService.summary(UserContext.getUserId(), request.getMonth()));
    }

    @GetMapping("/classify/page")
    public Result<PageVO<Map<String, Object>>> pageClassifyLogs(
            @RequestParam(name = "pageNum", defaultValue = "1") long pageNum,
            @RequestParam(name = "pageSize", defaultValue = "10") long pageSize) {
        return Result.success(aiService.pageClassifyLogs(UserContext.getUserId(), pageNum, pageSize));
    }
}