package com.adgame.backend.service;

import com.adgame.backend.dto.SubmitRecordRequest;
import com.adgame.backend.model.GameRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RecordService {
    private final JdbcTemplate jdbcTemplate;

    public RecordService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<GameRecord> recordRowMapper = (rs, rowNum) -> {
        GameRecord record = new GameRecord();
        record.setId(rs.getLong("id"));
        record.setUserId(rs.getLong("user_id"));
        record.setGameCode(rs.getString("game_code"));
        record.setGameName(rs.getString("game_name"));
        record.setScore(rs.getInt("score"));
        record.setDuration(rs.getInt("duration"));
        record.setCompletionRate(rs.getDouble("completion_rate"));
        record.setAccuracyRate(rs.getDouble("accuracy_rate"));
        record.setDifficultyLevel(rs.getInt("difficulty_level"));
        record.setRecordTime(String.valueOf(rs.getTimestamp("record_time")));
        return record;
    };

    public GameRecord submit(SubmitRecordRequest request) {
        jdbcTemplate.update("insert into game_record(user_id, game_code, game_name, score, duration, completion_rate, accuracy_rate, difficulty_level) values (?, ?, ?, ?, ?, ?, ?, ?)",
                request.getUserId(),
                request.getGameCode(),
                request.getGameName(),
                request.getScore(),
                request.getDuration(),
                request.getCompletionRate(),
                request.getAccuracyRate(),
                request.getDifficultyLevel());

        Long id = jdbcTemplate.queryForObject("select max(id) from game_record where user_id = ?", Long.class, request.getUserId());
        return jdbcTemplate.queryForObject("select * from game_record where id = ?", recordRowMapper, id);
    }

    public List<GameRecord> listAll() {
        return jdbcTemplate.query("select * from game_record order by record_time desc, id desc", recordRowMapper);
    }

    public List<GameRecord> listRecent(int limit) {
        return jdbcTemplate.query("select * from game_record order by record_time desc, id desc limit ?", recordRowMapper, limit);
    }

    public List<GameRecord> listByUser(Long userId) {
        return jdbcTemplate.query("select * from game_record where user_id = ? order by record_time desc, id desc", recordRowMapper, userId);
    }

    public Map<String, Object> statistics(Long userId) {
        List<GameRecord> userRecords = listByUser(userId);
        Map<String, Object> result = new HashMap<>();
        int totalDuration = userRecords.stream().mapToInt(GameRecord::getDuration).sum();
        double avgScore = userRecords.stream().mapToInt(GameRecord::getScore).average().orElse(0);
        double avgAccuracy = userRecords.stream().mapToDouble(GameRecord::getAccuracyRate).average().orElse(0);
        Map<String, Long> categoryCount = userRecords.stream()
                .collect(Collectors.groupingBy(GameRecord::getGameName, Collectors.counting()));
        result.put("trainCount", userRecords.size());
        result.put("totalDuration", totalDuration);
        result.put("avgScore", Math.round(avgScore * 10.0) / 10.0);
        result.put("avgAccuracy", Math.round(avgAccuracy * 10.0) / 10.0);
        result.put("gameCount", categoryCount);
        return result;
    }
}
