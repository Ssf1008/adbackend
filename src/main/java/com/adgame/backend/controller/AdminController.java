package com.adgame.backend.controller;

import com.adgame.backend.common.ApiResponse;
import com.adgame.backend.dto.AdminLoginRequest;
import com.adgame.backend.dto.KnowledgeArticleRequest;
import com.adgame.backend.model.AiAnalysisResult;
import com.adgame.backend.model.GameRecord;
import com.adgame.backend.model.KnowledgeArticle;
import com.adgame.backend.model.User;
import com.adgame.backend.service.AdminAuthService;
import com.adgame.backend.service.KnowledgeService;
import com.adgame.backend.service.RecordService;
import com.adgame.backend.service.TrainingAnalysisService;
import com.adgame.backend.service.UserService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final UserService userService;
    private final RecordService recordService;
    private final KnowledgeService knowledgeService;
    private final AdminAuthService adminAuthService;
    private final TrainingAnalysisService trainingAnalysisService;

    public AdminController(UserService userService, RecordService recordService, KnowledgeService knowledgeService, AdminAuthService adminAuthService, TrainingAnalysisService trainingAnalysisService) {
        this.userService = userService;
        this.recordService = recordService;
        this.knowledgeService = knowledgeService;
        this.adminAuthService = adminAuthService;
        this.trainingAnalysisService = trainingAnalysisService;
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@RequestBody AdminLoginRequest request) {
        Map<String, Object> result = adminAuthService.login(request.getUsername(), request.getPassword());
        if (result == null) {
            return ApiResponse.fail("账号或密码错误");
        }
        return ApiResponse.ok("登录成功", result);
    }

    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview() {
        Map<String, Object> result = new HashMap<>();
        result.put("userCount", userService.listAll().size());
        result.put("recordCount", recordService.listAll().size());
        result.put("knowledgeCount", knowledgeService.list().size());
        result.put("analysisCount", trainingAnalysisService.listAll().size());
        result.put("latestRecords", recordService.listRecent(8));
        return ApiResponse.ok(result);
    }

    @GetMapping("/users")
    public ApiResponse<List<User>> users(@RequestParam(required = false) String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return ApiResponse.ok(userService.listAll());
        }
        return ApiResponse.ok(userService.search(keyword.trim()));
    }

    @GetMapping("/records")
    public ApiResponse<List<GameRecord>> records() {
        return ApiResponse.ok(recordService.listAll());
    }

    @GetMapping("/analyses")
    public ApiResponse<List<AiAnalysisResult>> analyses(@RequestParam(required = false) Long userId) {
        if (userId == null) {
            return ApiResponse.ok(trainingAnalysisService.listAll());
        }
        return ApiResponse.ok(trainingAnalysisService.listByUser(userId));
    }

    @GetMapping("/knowledge")
    public ApiResponse<List<KnowledgeArticle>> knowledge() {
        return ApiResponse.ok(knowledgeService.list());
    }

    @PostMapping("/knowledge")
    public ApiResponse<KnowledgeArticle> createKnowledge(@RequestBody KnowledgeArticleRequest request) {
        return ApiResponse.ok("新增成功", knowledgeService.create(request));
    }

    @PutMapping("/knowledge/{id}")
    public ApiResponse<KnowledgeArticle> updateKnowledge(@PathVariable Long id, @RequestBody KnowledgeArticleRequest request) {
        KnowledgeArticle article = knowledgeService.update(id, request);
        if (article == null) {
            return ApiResponse.fail("文章不存在");
        }
        return ApiResponse.ok("更新成功", article);
    }

    @DeleteMapping("/knowledge/{id}")
    public ApiResponse<Boolean> deleteKnowledge(@PathVariable Long id) {
        boolean deleted = knowledgeService.delete(id);
        if (!deleted) {
            return ApiResponse.fail("文章不存在");
        }
        return ApiResponse.ok("删除成功", true);
    }
}
