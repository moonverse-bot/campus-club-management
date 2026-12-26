package org.example.campusclubmanagement;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 公告与动态的发布权限，以及服务端字段不可伪造
 */
class PublishPermissionTest extends AbstractIntegrationTest {

    @Test
    void announcementPublishingIsRestricted() throws Exception {
        Long clubId = createClub("ANN_CLUB", "ANNCLUB");
        Long ministerId = createUser("t_ann_minister", "MINISTER");
        createUser("t_ann_student", "STUDENT");
        addMember(clubId, ministerId, "minister");

        String studentToken = login("t_ann_student");
        String ministerToken = login("t_ann_minister");

        assertThat(code(httpPost("/announcements", studentToken,
                Map.of("title", "campus announcement", "content", "body")))).isEqualTo(403);

        assertThat(code(httpPost("/announcements", studentToken,
                Map.of("clubId", clubId, "title", "club announcement", "content", "body")))).isEqualTo(403);

        JsonNode created = httpPost("/announcements", ministerToken,
                Map.of("clubId", clubId, "title", "club announcement", "content", "body", "publisherId", 1));
        assertThat(code(created)).isEqualTo(200);

        Long announcementId = jdbcTemplate.queryForObject(
                "SELECT id FROM announcement WHERE club_id = ? ORDER BY id DESC LIMIT 1", Long.class, clubId);
        JsonNode detail = httpGet("/announcements/" + announcementId, ministerToken).path("data");
        assertThat(detail.path("publisherId").asLong()).isEqualTo(ministerId);
        assertThat(detail.path("publisherName").asText()).isEqualTo("t_ann_minister");
        assertThat(detail.path("clubName").asText()).isEqualTo("ANN_CLUB");
    }

    @Test
    void dynamicPublishingForcesServerFields() throws Exception {
        Long clubId = createClub("DYN_CLUB", "DYNCLUB");
        Long studentId = createUser("t_dyn_student", "STUDENT");
        Long ministerId = createUser("t_dyn_minister", "MINISTER");
        addMember(clubId, ministerId, "minister");

        String studentToken = login("t_dyn_student");

        JsonNode campus = httpPost("/dynamics", studentToken,
                Map.of("content", "campus post", "likeCount", 999, "commentCount", 888));
        assertThat(code(campus)).isEqualTo(200);

        Map<String, Object> campusRow = jdbcTemplate.queryForMap(
                "SELECT user_id, club_id, like_count, comment_count FROM dynamic WHERE content = 'campus post'");
        assertThat(((Number) campusRow.get("user_id")).longValue()).isEqualTo(studentId);
        assertThat(campusRow.get("club_id")).isNull();
        assertThat(((Number) campusRow.get("like_count")).intValue()).isZero();
        assertThat(((Number) campusRow.get("comment_count")).intValue()).isZero();

        assertThat(code(httpPost("/dynamics", studentToken,
                Map.of("clubId", clubId, "content", "not my club")))).isEqualTo(403);

        String ministerToken = login("t_dyn_minister");
        assertThat(code(httpPost("/dynamics", ministerToken,
                Map.of("clubId", clubId, "content", "club post")))).isEqualTo(200);
    }
}
