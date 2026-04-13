package com.adgame.backend.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminAuthService {
    private final JdbcTemplate jdbcTemplate;

    public AdminAuthService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Object> login(String username, String password) {
        List<Map<String, Object>> admins = jdbcTemplate.queryForList(
                "select id, username, display_name from admin_user where username = ? and password = ? limit 1",
                username,
                password
        );
        if (admins.isEmpty()) {
            return null;
        }
        Map<String, Object> admin = admins.get(0);
        Map<String, Object> result = new HashMap<>();
        result.put("token", "admin-token-" + admin.get("id"));
        result.put("admin", admin);
        return result;
    }
}

