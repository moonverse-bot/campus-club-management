package org.example.campusclubmanagement;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * 集成测试基类：
 * 使用 MockMvc 在同一线程内调用接口，配合 @Transactional 在每个用例结束后回滚，
 * 测试数据全部自建，不依赖演示库中被手工修改过的角色/职位状态。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
abstract class AbstractIntegrationTest {

    protected static final String DEFAULT_PASSWORD = "pass123456";

    private static final BCryptPasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    /** 创建测试用户并分配全局角色，返回用户ID */
    protected Long createUser(String username, String... roleCodes) {
        jdbcTemplate.update("INSERT INTO `user` (username, password, nickname, real_name, gender, status, deleted) "
                        + "VALUES (?, ?, ?, ?, 1, 1, 0)",
                username, PASSWORD_ENCODER.encode(DEFAULT_PASSWORD), username, username);
        Long userId = jdbcTemplate.queryForObject("SELECT id FROM `user` WHERE username = ?", Long.class, username);
        for (String roleCode : roleCodes) {
            jdbcTemplate.update("INSERT INTO user_role (user_id, role_id) SELECT ?, id FROM role WHERE role_code = ?",
                    userId, roleCode);
        }
        return userId;
    }

    protected Long createClub(String clubName, String clubCode) {
        jdbcTemplate.update("INSERT INTO club (club_name, club_code, member_count, status, deleted) VALUES (?, ?, 0, 1, 0)",
                clubName, clubCode);
        return jdbcTemplate.queryForObject("SELECT id FROM club WHERE club_name = ?", Long.class, clubName);
    }

    protected void addMember(Long clubId, Long userId, String position) {
        jdbcTemplate.update("INSERT INTO club_member (club_id, user_id, position, status, deleted) VALUES (?, ?, ?, 1, 0)",
                clubId, userId, position);
    }

    protected String login(String username) throws Exception {
        return login(username, DEFAULT_PASSWORD);
    }

    protected String login(String username, String password) throws Exception {
        JsonNode node = httpPost("/auth/login", null, Map.of("username", username, "password", password));
        String token = node.path("data").path("token").asText();
        assertThat(token).as("登录应返回token").isNotBlank();
        return token;
    }

    protected MvcResult raw(MockHttpServletRequestBuilder builder, String token, Object body) throws Exception {
        if (token != null && !token.isBlank()) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON)
                    .content(body instanceof String text ? text : objectMapper.writeValueAsString(body));
        }
        return mockMvc.perform(builder).andReturn();
    }

    protected JsonNode body(MvcResult result) throws Exception {
        String content = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return content.isBlank() ? objectMapper.createObjectNode() : objectMapper.readTree(content);
    }

    protected JsonNode httpGet(String url, String token) throws Exception {
        return body(raw(get(url), token, null));
    }

    protected JsonNode httpPost(String url, String token, Object body) throws Exception {
        return body(raw(post(url), token, body));
    }

    protected JsonNode httpPut(String url, String token, Object body) throws Exception {
        return body(raw(put(url), token, body));
    }

    protected JsonNode httpDelete(String url, String token) throws Exception {
        return body(raw(delete(url), token, null));
    }

    protected int httpStatus(String url, String token) throws Exception {
        return raw(get(url), token, null).getResponse().getStatus();
    }

    protected int code(JsonNode node) {
        return node.path("code").asInt();
    }

    protected String message(JsonNode node) {
        return node.path("message").asText();
    }
}
