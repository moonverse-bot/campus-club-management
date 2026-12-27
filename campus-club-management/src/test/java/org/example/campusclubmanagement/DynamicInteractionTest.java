package org.example.campusclubmanagement;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 动态编辑、点赞与评论
 */
class DynamicInteractionTest extends AbstractIntegrationTest {

    private Long createDynamic(String token, String content, String images) throws Exception {
        Map<String, Object> payload = new HashMap<>();
        payload.put("content", content);
        if (images != null) {
            payload.put("images", images);
        }
        JsonNode resp = httpPost("/dynamics", token, payload);
        assertThat(code(resp)).as(message(resp)).isEqualTo(200);
        return jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM dynamic WHERE content = ?", Long.class, content);
    }

    private int likeCount(Long dynamicId) {
        return jdbcTemplate.queryForObject(
                "SELECT like_count FROM dynamic WHERE id = ?", Integer.class, dynamicId);
    }

    private int commentCount(Long dynamicId) {
        return jdbcTemplate.queryForObject(
                "SELECT comment_count FROM dynamic WHERE id = ?", Integer.class, dynamicId);
    }

    private Long latestCommentId(Long dynamicId) {
        return jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM dynamic_comment WHERE dynamic_id = ?", Long.class, dynamicId);
    }

    @Test
    void toggleLikeAndCount() throws Exception {
        createUser("t_dyn_like_author");
        createUser("t_dyn_liker");
        String authorToken = login("t_dyn_like_author");
        String likerToken = login("t_dyn_liker");
        Long dynamicId = createDynamic(authorToken, "like target post", null);

        JsonNode liked = httpPost("/dynamics/" + dynamicId + "/like", likerToken, null);
        assertThat(code(liked)).as(message(liked)).isEqualTo(200);
        assertThat(liked.path("data").path("liked").asBoolean()).isTrue();
        assertThat(liked.path("data").path("likeCount").asInt()).isEqualTo(1);
        assertThat(likeCount(dynamicId)).isEqualTo(1);

        JsonNode cancelled = httpPost("/dynamics/" + dynamicId + "/like", likerToken, null);
        assertThat(code(cancelled)).isEqualTo(200);
        assertThat(cancelled.path("data").path("liked").asBoolean()).isFalse();
        assertThat(cancelled.path("data").path("likeCount").asInt()).isZero();
        assertThat(likeCount(dynamicId)).isZero();

        // 再次点赞后，两个用户看到各自的点赞状态
        assertThat(code(httpPost("/dynamics/" + dynamicId + "/like", likerToken, null))).isEqualTo(200);
        assertThat(likeCount(dynamicId)).isEqualTo(1);
        JsonNode asLiker = httpGet("/dynamics/" + dynamicId, likerToken).path("data");
        assertThat(asLiker.path("liked").asBoolean()).isTrue();
        assertThat(asLiker.path("likeCount").asInt()).isEqualTo(1);
        JsonNode asAuthor = httpGet("/dynamics/" + dynamicId, authorToken).path("data");
        assertThat(asAuthor.path("liked").asBoolean()).isFalse();

        // 不存在的动态不能点赞
        JsonNode missing = httpPost("/dynamics/99999999/like", likerToken, null);
        assertThat(code(missing)).isEqualTo(500);
        assertThat(message(missing)).contains("动态不存在");
    }

    @Test
    void pageListContainsLikedStatus() throws Exception {
        createUser("t_dyn_page_author");
        createUser("t_dyn_page_liker");
        String authorToken = login("t_dyn_page_author");
        String likerToken = login("t_dyn_page_liker");
        Long dynamicId = createDynamic(authorToken, "page liked post", null);
        assertThat(code(httpPost("/dynamics/" + dynamicId + "/like", likerToken, null))).isEqualTo(200);

        JsonNode page = httpGet("/dynamics?current=1&size=30", likerToken).path("data");
        assertThat(page.path("total").asLong()).isGreaterThanOrEqualTo(1);
        JsonNode target = null;
        for (JsonNode record : page.path("records")) {
            if (record.path("id").asLong() == dynamicId) {
                target = record;
            }
        }
        assertThat(target).isNotNull();
        assertThat(target.path("liked").asBoolean()).isTrue();
        assertThat(target.path("likeCount").asInt()).isEqualTo(1);

        JsonNode authorPage = httpGet("/dynamics?current=1&size=30", authorToken).path("data");
        for (JsonNode record : authorPage.path("records")) {
            if (record.path("id").asLong() == dynamicId) {
                assertThat(record.path("liked").asBoolean()).isFalse();
            }
        }
    }

    @Test
    void commentCreateListAndCount() throws Exception {
        createUser("t_dyn_comment_author");
        createUser("t_dyn_comment_first");
        createUser("t_dyn_comment_second");
        String authorToken = login("t_dyn_comment_author");
        String firstToken = login("t_dyn_comment_first");
        String secondToken = login("t_dyn_comment_second");
        Long dynamicId = createDynamic(authorToken, "comment target post", null);

        assertThat(code(httpPost("/dynamics/" + dynamicId + "/comments", firstToken,
                Map.of("content", "first comment")))).isEqualTo(200);
        assertThat(code(httpPost("/dynamics/" + dynamicId + "/comments", secondToken,
                Map.of("content", "second comment")))).isEqualTo(200);
        assertThat(commentCount(dynamicId)).isEqualTo(2);

        JsonNode list = httpGet("/dynamics/" + dynamicId + "/comments?current=1&size=10", authorToken);
        assertThat(code(list)).isEqualTo(200);
        JsonNode data = list.path("data");
        assertThat(data.path("total").asLong()).isEqualTo(2);
        JsonNode records = data.path("records");
        // 按创建时间倒序，最新评论在前
        assertThat(records.get(0).path("content").asText()).isEqualTo("second comment");
        assertThat(records.get(0).path("username").asText()).isEqualTo("t_dyn_comment_second");
        assertThat(records.get(1).path("content").asText()).isEqualTo("first comment");

        // 内容校验
        assertThat(code(httpPost("/dynamics/" + dynamicId + "/comments", firstToken,
                Map.of("content", "   ")))).isEqualTo(400);
        assertThat(code(httpPost("/dynamics/" + dynamicId + "/comments", firstToken,
                Map.of("content", "x".repeat(501))))).isEqualTo(400);
    }

    @Test
    void deleteCommentPermission() throws Exception {
        createUser("t_dyn_del_author");
        createUser("t_dyn_del_commenter");
        createUser("t_dyn_del_outsider");
        createUser("t_dyn_del_admin", "SUPER_ADMIN");
        String authorToken = login("t_dyn_del_author");
        String commenterToken = login("t_dyn_del_commenter");
        String outsiderToken = login("t_dyn_del_outsider");
        String adminToken = login("t_dyn_del_admin");
        Long dynamicId = createDynamic(authorToken, "delete comment post", null);

        assertThat(code(httpPost("/dynamics/" + dynamicId + "/comments", commenterToken,
                Map.of("content", "other comment")))).isEqualTo(200);
        Long commentId = latestCommentId(dynamicId);

        // 无关用户不能删除
        JsonNode denied = httpDelete("/dynamics/comments/" + commentId, outsiderToken);
        assertThat(code(denied)).isEqualTo(403);
        assertThat(commentCount(dynamicId)).isEqualTo(1);

        // 动态作者可以删除他人评论
        assertThat(code(httpDelete("/dynamics/comments/" + commentId, authorToken))).isEqualTo(200);
        assertThat(commentCount(dynamicId)).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT deleted FROM dynamic_comment WHERE id = ?", Integer.class, commentId)).isEqualTo(1);

        // 管理员可以删除评论
        assertThat(code(httpPost("/dynamics/" + dynamicId + "/comments", commenterToken,
                Map.of("content", "admin delete comment")))).isEqualTo(200);
        Long secondCommentId = latestCommentId(dynamicId);
        assertThat(code(httpDelete("/dynamics/comments/" + secondCommentId, adminToken))).isEqualTo(200);
        assertThat(commentCount(dynamicId)).isZero();

        // 评论作者可以删除自己的评论
        assertThat(code(httpPost("/dynamics/" + dynamicId + "/comments", commenterToken,
                Map.of("content", "self delete comment")))).isEqualTo(200);
        Long thirdCommentId = latestCommentId(dynamicId);
        assertThat(code(httpDelete("/dynamics/comments/" + thirdCommentId, commenterToken))).isEqualTo(200);
        assertThat(commentCount(dynamicId)).isZero();

        // 已删除评论不能重复删除
        JsonNode again = httpDelete("/dynamics/comments/" + thirdCommentId, commenterToken);
        assertThat(code(again)).isEqualTo(500);
        assertThat(message(again)).contains("不存在");
    }

    @Test
    void editPermissionAndImageLimit() throws Exception {
        createUser("t_dyn_edit_author");
        createUser("t_dyn_edit_other");
        createUser("t_dyn_edit_admin", "ADMIN");
        String authorToken = login("t_dyn_edit_author");
        String otherToken = login("t_dyn_edit_other");
        String adminToken = login("t_dyn_edit_admin");
        Long dynamicId = createDynamic(authorToken, "edit target post", null);

        // 本人可编辑
        assertThat(code(httpPut("/dynamics", authorToken,
                Map.of("id", dynamicId, "content", "author edited", "images", "/api/uploads/a.png")))).isEqualTo(200);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT content FROM dynamic WHERE id = ?", String.class, dynamicId))
                .isEqualTo("author edited");

        // 管理员可编辑
        assertThat(code(httpPut("/dynamics", adminToken,
                Map.of("id", dynamicId, "content", "admin edited")))).isEqualTo(200);

        // 其他人不能编辑
        JsonNode denied = httpPut("/dynamics", otherToken,
                Map.of("id", dynamicId, "content", "other edited"));
        assertThat(code(denied)).isEqualTo(403);

        // 图片超过 9 张：编辑与创建都应被拒绝
        String tenImages = "1.png,2.png,3.png,4.png,5.png,6.png,7.png,8.png,9.png,10.png";
        JsonNode tooManyOnEdit = httpPut("/dynamics", authorToken,
                Map.of("id", dynamicId, "content", "too many images", "images", tenImages));
        assertThat(code(tooManyOnEdit)).isEqualTo(500);
        assertThat(message(tooManyOnEdit)).contains("最多9张");

        JsonNode tooManyOnCreate = httpPost("/dynamics", authorToken,
                Map.of("content", "create too many images", "images", tenImages));
        assertThat(code(tooManyOnCreate)).isEqualTo(500);
        assertThat(message(tooManyOnCreate)).contains("最多9张");
    }

    @Test
    void deleteDynamicCleansInteractions() throws Exception {
        createUser("t_dyn_clean_author");
        createUser("t_dyn_clean_other");
        String authorToken = login("t_dyn_clean_author");
        String otherToken = login("t_dyn_clean_other");
        Long dynamicId = createDynamic(authorToken, "clean target post", null);

        assertThat(code(httpPost("/dynamics/" + dynamicId + "/like", otherToken, null))).isEqualTo(200);
        assertThat(code(httpPost("/dynamics/" + dynamicId + "/comments", otherToken,
                Map.of("content", "clean comment")))).isEqualTo(200);

        assertThat(code(httpDelete("/dynamics/" + dynamicId, authorToken))).isEqualTo(200);

        assertThat(jdbcTemplate.queryForObject(
                "SELECT deleted FROM dynamic WHERE id = ?", Integer.class, dynamicId)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dynamic_like WHERE dynamic_id = ?", Integer.class, dynamicId)).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT deleted FROM dynamic_comment WHERE dynamic_id = ?", Integer.class, dynamicId)).isEqualTo(1);
    }
}
