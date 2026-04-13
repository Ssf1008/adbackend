package com.adgame.backend.service;

import com.adgame.backend.dto.KnowledgeArticleRequest;
import com.adgame.backend.model.KnowledgeArticle;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class KnowledgeService {
    private final JdbcTemplate jdbcTemplate;

    public KnowledgeService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<KnowledgeArticle> articleRowMapper = (rs, rowNum) -> {
        KnowledgeArticle article = new KnowledgeArticle();
        article.setId(rs.getLong("id"));
        article.setTitle(rs.getString("title"));
        article.setSummary(rs.getString("summary"));
        article.setContent(rs.getString("content"));
        article.setCoverImage(rs.getString("cover_image"));
        article.setCreatedAt(String.valueOf(rs.getTimestamp("created_at")));
        return article;
    };

    public List<KnowledgeArticle> list() {
        return jdbcTemplate.query("select * from health_knowledge order by id desc", articleRowMapper);
    }

    public KnowledgeArticle detail(Long id) {
        List<KnowledgeArticle> list = jdbcTemplate.query("select * from health_knowledge where id = ?", articleRowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public KnowledgeArticle create(KnowledgeArticleRequest request) {
        jdbcTemplate.update("insert into health_knowledge(title, summary, content, cover_image) values (?, ?, ?, ?)",
                request.getTitle(),
                request.getSummary(),
                request.getContent(),
                request.getCoverImage());
        Long id = jdbcTemplate.queryForObject("select max(id) from health_knowledge", Long.class);
        return detail(id);
    }

    public KnowledgeArticle update(Long id, KnowledgeArticleRequest request) {
        KnowledgeArticle existing = detail(id);
        if (existing == null) {
            return null;
        }
        jdbcTemplate.update("update health_knowledge set title = ?, summary = ?, content = ?, cover_image = ? where id = ?",
                request.getTitle(),
                request.getSummary(),
                request.getContent(),
                request.getCoverImage(),
                id);
        return detail(id);
    }

    public boolean delete(Long id) {
        KnowledgeArticle existing = detail(id);
        if (existing == null) {
            return false;
        }
        jdbcTemplate.update("delete from health_knowledge where id = ?", id);
        return true;
    }
}
