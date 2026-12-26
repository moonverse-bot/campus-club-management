package org.example.campusclubmanagement;

import org.example.campusclubmanagement.entity.Club;
import org.example.campusclubmanagement.mapper.ClubMapper;
import org.example.campusclubmanagement.mapper.UserRoleMapper;
import org.example.campusclubmanagement.service.MembershipRoleSyncService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 成员职位与全局角色、社团统计的同步
 */
class MembershipSyncTest extends AbstractIntegrationTest {

    @Autowired
    private MembershipRoleSyncService membershipRoleSyncService;

    @Autowired
    private UserRoleMapper userRoleMapper;

    @Autowired
    private ClubMapper clubMapper;

    @Test
    void userRolesFollowActiveMembershipPositions() {
        Long userId = createUser("t_sync_user", "STUDENT");
        Long clubA = createClub("SYNC_CLUB_A", "SYNCA");
        Long clubB = createClub("SYNC_CLUB_B", "SYNCB");
        addMember(clubA, userId, "minister");
        addMember(clubB, userId, "president");

        membershipRoleSyncService.syncUserRoles(userId);
        assertThat(userRoleMapper.findRoleCodesByUserId(userId))
                .contains("MINISTER", "PRESIDENT", "STUDENT")
                .doesNotContain("MEMBER");

        jdbcTemplate.update("UPDATE club_member SET position = 'member' WHERE club_id = ? AND user_id = ?",
                clubA, userId);
        membershipRoleSyncService.syncUserRoles(userId);
        assertThat(userRoleMapper.findRoleCodesByUserId(userId))
                .contains("MEMBER", "PRESIDENT")
                .doesNotContain("MINISTER");

        jdbcTemplate.update("UPDATE club_member SET status = 0 WHERE user_id = ?", userId);
        membershipRoleSyncService.syncUserRoles(userId);
        assertThat(userRoleMapper.findRoleCodesByUserId(userId)).containsExactly("STUDENT");
    }

    @Test
    void clubStatsFollowActiveMembers() {
        Long presidentId = createUser("t_stat_president", "STUDENT");
        Long memberId = createUser("t_stat_member", "STUDENT");
        Long clubId = createClub("STATS_CLUB", "STATSC");
        addMember(clubId, presidentId, "president");
        addMember(clubId, memberId, "member");

        membershipRoleSyncService.syncClub(clubId);
        Club club = clubMapper.selectById(clubId);
        assertThat(club.getMemberCount()).isEqualTo(2);
        assertThat(club.getPresidentId()).isEqualTo(presidentId);

        jdbcTemplate.update("UPDATE club_member SET status = 0 WHERE club_id = ? AND user_id = ?",
                clubId, presidentId);
        membershipRoleSyncService.syncClub(clubId);
        club = clubMapper.selectById(clubId);
        assertThat(club.getMemberCount()).isEqualTo(1);
        assertThat(club.getPresidentId()).isNull();
    }
}
