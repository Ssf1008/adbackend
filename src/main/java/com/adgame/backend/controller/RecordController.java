package com.adgame.backend.controller;

import com.adgame.backend.common.ApiResponse;
import com.adgame.backend.dto.SubmitRecordRequest;
import com.adgame.backend.model.GameRecord;
import com.adgame.backend.service.RecordService;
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

    public RecordController(RecordService recordService) {
        this.recordService = recordService;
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
}

