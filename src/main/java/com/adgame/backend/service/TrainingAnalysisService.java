package com.adgame.backend.service;

import com.adgame.backend.model.AiAnalysisResult;
import com.adgame.backend.model.GameRecord;
import com.adgame.backend.model.User;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class TrainingAnalysisService {
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;

    @Value("${siliconflow.api-key:}")
    private String apiKey;

    @Value("${siliconflow.base-url:https://api.siliconflow.cn/v1}")
    private String baseUrl;

    @Value("${siliconflow.model:Qwen/Qwen2.5-7B-Instruct}")
    private String model;

    public TrainingAnalysisService(RestTemplate restTemplate, ObjectMapper objectMapper, JdbcTemplate jdbcTemplate) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<AiAnalysisResult> analysisRowMapper = (rs, rowNum) -> {
        AiAnalysisResult result = new AiAnalysisResult();
        result.setId(rs.getLong("id"));
        result.setUserId(rs.getLong("user_id"));
        result.setNickname(rs.getString("nickname"));
        result.setOverallScore((Integer) rs.getObject("overall_score"));
        result.setSummary(rs.getString("summary"));
        result.setStrengths(parseStringList(rs.getString("strengths_json")));
        result.setRisks(parseStringList(rs.getString("risks_json")));
        result.setSuggestions(parseStringList(rs.getString("suggestions_json")));
        result.setModelName(rs.getString("model_name"));
        result.setSourceRecordCount((Integer) rs.getObject("source_record_count"));
        result.setCreatedAt(String.valueOf(rs.getTimestamp("created_at")));
        return result;
    };

    public AiAnalysisResult analyzeAndSave(User user, Map<String, Object> stats, List<GameRecord> records) {
        Map<String, Object> analysis = analyze(user, stats, records);
        return saveResult(user, records.size(), analysis);
    }

    public List<AiAnalysisResult> listAll() {
        return jdbcTemplate.query(
                "select a.*, u.nickname from ai_analysis_result a left join app_user u on a.user_id = u.id order by a.created_at desc, a.id desc",
                analysisRowMapper
        );
    }

    public List<AiAnalysisResult> listByUser(Long userId) {
        return jdbcTemplate.query(
                "select a.*, u.nickname from ai_analysis_result a left join app_user u on a.user_id = u.id where a.user_id = ? order by a.created_at desc, a.id desc",
                analysisRowMapper,
                userId
        );
    }

    public Map<String, Object> analyze(User user, Map<String, Object> stats, List<GameRecord> records) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new RuntimeException("未配置硅基流动 API Key，请先在 application.properties 中填写 siliconflow.api-key");
        }

        try {
            String prompt = buildPrompt(user, stats, records);

            Map<String, Object> systemMessage = new HashMap<>();
            systemMessage.put("role", "system");
            systemMessage.put("content", "你是一名面向中老年认知训练场景的专业分析助手。请根据训练记录，给出简洁、温和、可执行的评估结论。输出必须是 JSON，对象字段固定为 overallScore、summary、strengths、risks、suggestions。overallScore 为 0-100 数字；summary 为字符串；strengths、risks、suggestions 都是字符串数组。不要输出 markdown，不要输出额外解释。");

            Map<String, Object> userMessage = new HashMap<>();
            userMessage.put("role", "user");
            userMessage.put("content", prompt);

            Map<String, Object> payload = new HashMap<>();
            payload.put("model", model);
            payload.put("temperature", 0.3);
            payload.put("response_format", Map.of("type", "json_object"));
            payload.put("messages", List.of(systemMessage, userMessage));

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);
            String response = restTemplate.postForObject(baseUrl + "/chat/completions", entity, String.class);
            JsonNode root = objectMapper.readTree(response);
            String content = root.path("choices").path(0).path("message").path("content").asText();
            JsonNode resultNode = objectMapper.readTree(content);

            Map<String, Object> result = objectMapper.convertValue(resultNode, new TypeReference<Map<String, Object>>() {});
            result.put("model", model);
            return result;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("调用硅基流动分析失败");
        }
    }

    private String buildPrompt(User user, Map<String, Object> stats, List<GameRecord> records) throws Exception {
        Map<String, Object> userData = new HashMap<>();
        userData.put("id", user.getId());
        userData.put("nickname", user.getNickname() == null ? "" : user.getNickname());
        userData.put("age", user.getAge());
        userData.put("gender", user.getGender());

        List<Map<String, Object>> recentRecords = new ArrayList<>();
        for (GameRecord record : records.stream().limit(8).toList()) {
            Map<String, Object> item = new HashMap<>();
            item.put("gameName", record.getGameName());
            item.put("score", record.getScore());
            item.put("duration", record.getDuration());
            item.put("completionRate", record.getCompletionRate());
            item.put("accuracyRate", record.getAccuracyRate());
            item.put("difficultyLevel", record.getDifficultyLevel());
            item.put("recordTime", record.getRecordTime());
            recentRecords.add(item);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("user", userData);
        data.put("statistics", stats);
        data.put("recentRecords", recentRecords);
        return objectMapper.writeValueAsString(data);
    }

    private AiAnalysisResult saveResult(User user, int sourceRecordCount, Map<String, Object> analysis) {
        Integer overallScore = toInteger(analysis.get("overallScore"));
        String summary = toStringValue(analysis.get("summary"));
        List<String> strengths = toStringList(analysis.get("strengths"));
        List<String> risks = toStringList(analysis.get("risks"));
        List<String> suggestions = toStringList(analysis.get("suggestions"));
        String modelName = toStringValue(analysis.get("model"));

        jdbcTemplate.update(
                "insert into ai_analysis_result(user_id, overall_score, summary, strengths_json, risks_json, suggestions_json, model_name, source_record_count) values (?, ?, ?, ?, ?, ?, ?, ?)",
                user.getId(),
                overallScore,
                summary,
                writeJson(strengths),
                writeJson(risks),
                writeJson(suggestions),
                modelName,
                sourceRecordCount
        );

        Long id = jdbcTemplate.queryForObject("select max(id) from ai_analysis_result where user_id = ?", Long.class, user.getId());
        return jdbcTemplate.queryForObject(
                "select a.*, u.nickname from ai_analysis_result a left join app_user u on a.user_id = u.id where a.id = ?",
                analysisRowMapper,
                id
        );
    }

    private Integer toInteger(Object value) {
        if (value == null) {
            return 0;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        return Integer.parseInt(String.valueOf(value));
    }

    private String toStringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private List<String> toStringList(Object value) {
        if (value == null) {
            return List.of();
        }
        if (value instanceof List<?> list) {
            List<String> result = new ArrayList<>();
            for (Object item : list) {
                result.add(String.valueOf(item));
            }
            return result;
        }
        return List.of(String.valueOf(value));
    }

    private String writeJson(List<String> values) {
        try {
            return objectMapper.writeValueAsString(values);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<String> parseStringList(String json) {
        try {
            if (json == null || json.isBlank()) {
                return List.of();
            }
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
