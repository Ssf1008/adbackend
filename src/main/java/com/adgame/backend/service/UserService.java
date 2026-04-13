package com.adgame.backend.service;

import com.adgame.backend.dto.UpdateProfileRequest;
import com.adgame.backend.model.User;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Service
public class UserService {
    private final JdbcTemplate jdbcTemplate;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${wechat.appid}")
    private String appId;

    @Value("${wechat.secret}")
    private String appSecret;

    public UserService(JdbcTemplate jdbcTemplate, RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    private final RowMapper<User> userRowMapper = (rs, rowNum) -> {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setOpenid(rs.getString("openid"));
        user.setNickname(rs.getString("nickname"));
        user.setAvatar(rs.getString("avatar"));
        user.setGender(rs.getInt("gender"));
        user.setAge((Integer) rs.getObject("age"));
        user.setPhone(rs.getString("phone"));
        user.setMedicalHistory(rs.getString("medical_history"));
        user.setFamilyHistory(rs.getString("family_history"));
        return user;
    };

    public User wxLogin(String code, String nickname, String avatarUrl) {
        String openid = resolveOpenid(code);
        List<User> users = jdbcTemplate.query("select * from app_user where openid = ?", userRowMapper, openid);
        if (!users.isEmpty()) {
            User user = users.get(0);
            jdbcTemplate.update("update app_user set nickname = ?, avatar = ?, updated_at = now() where id = ?",
                    emptyToDefault(nickname, user.getNickname()),
                    emptyToDefault(avatarUrl, user.getAvatar()),
                    user.getId());
            return getById(user.getId());
        }

        jdbcTemplate.update("insert into app_user(openid, nickname, avatar, gender) values (?, ?, ?, ?)",
                openid,
                emptyToDefault(nickname, "微信用户"),
                emptyToDefault(avatarUrl, ""),
                0);

        Long userId = jdbcTemplate.queryForObject("select id from app_user where openid = ?", Long.class, openid);
        return getById(userId);
    }

    public List<User> listAll() {
        return jdbcTemplate.query("select * from app_user order by created_at desc, id desc", userRowMapper);
    }

    public List<User> search(String keyword) {
        String likeKeyword = "%" + keyword + "%";
        return jdbcTemplate.query(
                "select * from app_user where nickname like ? or phone like ? or openid like ? order by created_at desc, id desc",
                userRowMapper,
                likeKeyword,
                likeKeyword,
                likeKeyword
        );
    }

    public User getById(Long userId) {
        List<User> users = jdbcTemplate.query("select * from app_user where id = ?", userRowMapper, userId);
        return users.isEmpty() ? null : users.get(0);
    }

    public User updateProfile(UpdateProfileRequest request) {
        User user = getById(request.getUserId());
        if (user == null) {
            return null;
        }
        jdbcTemplate.update("update app_user set nickname = ?, gender = ?, age = ?, phone = ?, medical_history = ?, family_history = ?, updated_at = now() where id = ?",
                request.getNickname(),
                request.getGender(),
                request.getAge(),
                request.getPhone(),
                request.getMedicalHistory(),
                request.getFamilyHistory(),
                request.getUserId());
        return getById(request.getUserId());
    }

    private String resolveOpenid(String code) {
        if (code == null || code.isBlank()) {
            throw new RuntimeException("微信登录失败：未获取到 code");
        }

        boolean usingRealWechatConfig = appId != null && appSecret != null && !appId.startsWith("your-") && !appSecret.startsWith("your-");
        if (!usingRealWechatConfig) {
            return "mock_openid_fixed_demo_user";
        }

        try {
            String url = "https://api.weixin.qq.com/sns/jscode2session?appid=" + appId + "&secret=" + appSecret + "&js_code=" + code + "&grant_type=authorization_code";
            String body = restTemplate.getForObject(url, String.class);
            Map<String, Object> response = objectMapper.readValue(body, new TypeReference<Map<String, Object>>() {});
            if (response.get("openid") != null) {
                return String.valueOf(response.get("openid"));
            }
            String errMsg = response.get("errmsg") == null ? "微信接口返回异常" : String.valueOf(response.get("errmsg"));
            throw new RuntimeException("微信登录失败：" + errMsg);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("微信登录失败：无法解析微信接口返回结果");
        }
    }

    private String emptyToDefault(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
