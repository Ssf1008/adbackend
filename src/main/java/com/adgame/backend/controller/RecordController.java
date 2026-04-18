package com.adgame.backend.controller;

import com.adgame.backend.common.ApiResponse;
import com.adgame.backend.dto.SubmitRecordRequest;
import com.adgame.backend.model.AiAnalysisResult;
import com.adgame.backend.model.GameRecord;
import com.adgame.backend.model.User;
import com.adgame.backend.service.RecordService;
import com.adgame.backend.service.TrainingAnalysisService;
import com.adgame.backend.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/record")
public class RecordController {
    private final RecordService recordService;
    private final UserService userService;
    private final TrainingAnalysisService trainingAnalysisService;

    public RecordController(RecordService recordService, UserService userService, TrainingAnalysisService trainingAnalysisService) {
        this.recordService = recordService;
        this.userService = userService;
        this.trainingAnalysisService = trainingAnalysisService;
    }

    @PostMapping("/submit")
    public ApiResponse<GameRecord> submit(@RequestBody SubmitRecordRequest request) {
        return ApiResponse.ok("提交成功", recordService.submit(request));
    }

    @GetMapping("/list")
    public ApiResponse<List<GameRecord>> list(@RequestParam Long userId) {
        return ApiResponse.ok(recordService.listByUser(userId));
    }

    @GetMapping("/statistics")
    public ApiResponse<Map<String, Object>> statistics(@RequestParam Long userId) {
        return ApiResponse.ok(recordService.statistics(userId));
    }

    @GetMapping("/analysis")
    public ApiResponse<AiAnalysisResult> analysis(@RequestParam Long userId) {
        try {
            User user = userService.getById(userId);
            if (user == null) {
                return ApiResponse.fail("用户不存在");
            }
            List<GameRecord> records = recordService.listByUser(userId);
            if (records.isEmpty()) {
                return ApiResponse.fail("暂无训练记录，无法生成分析");
            }
            Map<String, Object> stats = recordService.statistics(userId);
            return ApiResponse.ok("分析成功", trainingAnalysisService.analyzeAndSave(user, stats, records));
        } catch (RuntimeException e) {
            return ApiResponse.fail(e.getMessage() == null || e.getMessage().isBlank() ? "AI 分析失败" : e.getMessage());
        }
    }
}
