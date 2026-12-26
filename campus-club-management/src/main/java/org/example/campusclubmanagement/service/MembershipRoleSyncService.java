package org.example.campusclubmanagement.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.campusclubmanagement.dto.CurrentClubVO;
import org.example.campusclubmanagement.entity.Club;
import org.example.campusclubmanagement.entity.ClubMember;
import org.example.campusclubmanagement.entity.Role;
import org.example.campusclubmanagement.entity.UserRole;
import org.example.campusclubmanagement.exception.BusinessException;
import org.example.campusclubmanagement.mapper.ClubMapper;
import org.example.campusclubmanagement.mapper.ClubMemberMapper;
import org.example.campusclubmanagement.mapper.RoleMapper;
import org.example.campusclubmanagement.mapper.UserRoleMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 成员职位、全局角色与社团统计同步服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MembershipRoleSyncService {

    private static final Map<String, String> POSITION_ROLE_CODES = Map.of(
            "president", "PRESIDENT",
            "vice_president", "VICE_PRESIDENT",
            "minister", "MINISTER",
            "vice_minister", "VICE_MINISTER",
            "member", "MEMBER"
    );
    private static final Set<String> CLUB_ROLE_CODES = Set.copyOf(POSITION_ROLE_CODES.values());

    private final ClubMemberMapper clubMemberMapper;
    private final UserRoleMapper userRoleMapper;
    private final RoleMapper roleMapper;
    private final ClubMapper clubMapper;

    /** 根据用户的全部在职成员职位同步五种社团角色，保留其他角色。 */
    @Transactional
    public void syncUserRoles(Long userId) {
        Set<String> requiredRoleCodes = clubMemberMapper.selectCurrentClubs(userId)
                .stream()
                .map(CurrentClubVO::getPosition)
                .map(POSITION_ROLE_CODES::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Set<String> roleCodesToLoad = new HashSet<>(CLUB_ROLE_CODES);
        roleCodesToLoad.add("STUDENT");
        Map<String, Long> roleIds = roleMapper.selectList(new LambdaQueryWrapper<Role>()
                        .in(Role::getRoleCode, roleCodesToLoad))
                .stream()
                .collect(Collectors.toMap(Role::getRoleCode, Role::getId));
        Set<Long> managedRoleIds = CLUB_ROLE_CODES.stream()
                .map(roleIds::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> targetRoleIds = requiredRoleCodes.stream()
                .map(roleCode -> requireRoleId(roleIds, roleCode))
                .collect(Collectors.toSet());

        List<UserRole> existingRoles = userRoleMapper.selectList(new LambdaQueryWrapper<UserRole>()
                .eq(UserRole::getUserId, userId));
        List<Long> relationIdsToDelete = existingRoles.stream()
                .filter(userRole -> managedRoleIds.contains(userRole.getRoleId())
                        && !targetRoleIds.contains(userRole.getRoleId()))
                .map(UserRole::getId)
                .toList();
        if (!relationIdsToDelete.isEmpty()) {
            userRoleMapper.deleteBatchIds(relationIdsToDelete);
        }

        Set<Long> existingTargetRoleIds = existingRoles.stream()
                .map(UserRole::getRoleId)
                .filter(targetRoleIds::contains)
                .collect(Collectors.toSet());
        targetRoleIds.stream()
                .filter(roleId -> !existingTargetRoleIds.contains(roleId))
                .forEach(roleId -> insertUserRole(userId, roleId));

        List<String> currentRoleCodes = userRoleMapper.findRoleCodesByUserId(userId);
        boolean hasNonClubRole = currentRoleCodes != null && currentRoleCodes.stream()
                .anyMatch(roleCode -> !CLUB_ROLE_CODES.contains(roleCode));
        if (targetRoleIds.isEmpty() && !hasNonClubRole) {
            insertUserRole(userId, requireRoleId(roleIds, "STUDENT"));
        }
    }

    /** 重算社团在职成员数，并选择成员记录 ID 最小的在职社长。 */
    @Transactional
    public void syncClub(Long clubId) {
        Long memberCount = clubMemberMapper.selectCount(new LambdaQueryWrapper<ClubMember>()
                .eq(ClubMember::getClubId, clubId)
                .eq(ClubMember::getStatus, 1));
        List<ClubMember> presidents = clubMemberMapper.selectList(new LambdaQueryWrapper<ClubMember>()
                .eq(ClubMember::getClubId, clubId)
                .eq(ClubMember::getStatus, 1)
                .eq(ClubMember::getPosition, "president")
                .orderByAsc(ClubMember::getId));
        if (presidents.size() > 1) {
            log.warn("社团 {} 存在 {} 个在职社长，按成员记录 ID 选择 {}（用户 {}）",
                    clubId, presidents.size(), presidents.get(0).getId(), presidents.get(0).getUserId());
        }

        Long presidentId = presidents.isEmpty() ? null : presidents.get(0).getUserId();
        clubMapper.update(null, new LambdaUpdateWrapper<Club>()
                .eq(Club::getId, clubId)
                .set(Club::getMemberCount, memberCount.intValue())
                .set(Club::getPresidentId, presidentId));
    }

    /** 批量同步多个用户的全局角色。 */
    @Transactional
    public void syncUsers(Collection<Long> userIds) {
        if (userIds == null) {
            return;
        }
        userIds.stream().filter(Objects::nonNull).distinct().forEach(this::syncUserRoles);
    }

    /** 批量同步多个社团的成员数和社长。 */
    @Transactional
    public void syncClubs(Collection<Long> clubIds) {
        if (clubIds == null) {
            return;
        }
        clubIds.stream().filter(Objects::nonNull).distinct().forEach(this::syncClub);
    }

    private Long requireRoleId(Map<String, Long> roleIds, String roleCode) {
        Long roleId = roleIds.get(roleCode);
        if (roleId == null) {
            throw new BusinessException("系统角色配置不完整：" + roleCode);
        }
        return roleId;
    }

    private void insertUserRole(Long userId, Long roleId) {
        UserRole userRole = new UserRole();
        userRole.setUserId(userId);
        userRole.setRoleId(roleId);
        userRoleMapper.insert(userRole);
    }
}
