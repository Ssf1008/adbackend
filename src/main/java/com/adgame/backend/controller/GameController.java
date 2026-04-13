package com.adgame.backend.controller;

import com.adgame.backend.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/game")
public class GameController {
    @GetMapping("/list")
    public ApiResponse<List<Map<String, Object>>> list() {
        List<Map<String, Object>> games = List.of(
                Map.of("code", "memory_number", "name", "数字记忆", "category", "记忆训练", "desc", "观察数字并在倒计时后正确输入"),
                Map.of("code", "logic_shape", "name", "图形规律", "category", "逻辑推理", "desc", "根据图形变化规律选择答案"),
                Map.of("code", "calc_quick", "name", "快速计算", "category", "计算训练", "desc", "在限定时间内完成简单算术")
        );
        return ApiResponse.ok(games);
    }
}

