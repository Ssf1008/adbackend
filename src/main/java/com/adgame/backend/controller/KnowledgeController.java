package com.adgame.backend.controller;

import com.adgame.backend.common.ApiResponse;
import com.adgame.backend.model.KnowledgeArticle;
import com.adgame.backend.service.KnowledgeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController {
    private final KnowledgeService knowledgeService;

    public KnowledgeController(KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    @GetMapping("/list")
    public ApiResponse<List<KnowledgeArticle>> list() {
        return ApiResponse.ok(knowledgeService.list());
    }

    @GetMapping("/detail/{id}")
    public ApiResponse<KnowledgeArticle> detail(@PathVariable Long id) {
        KnowledgeArticle article = knowledgeService.detail(id);
        if (article == null) {
            return ApiResponse.fail("文章不存在");
        }
        return ApiResponse.ok(article);
    }
}

