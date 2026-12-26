package org.example.campusclubmanagement.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.example.campusclubmanagement.dto.ClubMemberCreateDTO;
import org.example.campusclubmanagement.dto.ClubMemberUpdateDTO;
import org.example.campusclubmanagement.dto.ClubMemberVO;
import org.example.campusclubmanagement.dto.MemberLookupVO;
import org.example.campusclubmanagement.entity.ClubMember;
import org.example.campusclubmanagement.entity.Department;
import org.example.campusclubmanagement.entity.User;
import org.example.campusclubmanagement.exception.BusinessException;
import org.example.campusclubmanagement.mapper.ClubMapper;
import org.example.campusclubmanagement.mapper.ClubMemberMapper;
import org.example.campusclubmanagement.mapper.DepartmentMapper;
import org.example.campusclubmanagement.mapper.UserMapper;
import org.example.campusclubmanagement.service.ClubMemberService;
import org.example.campusclubmanagement.service.MembershipRoleSyncService;
import org.example.campusclubmanagement.service.PermissionChecker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 社团成员服务实现
 */
@Service
@RequiredArgsConstructor
public class ClubMemberServiceImpl implements ClubMemberService {

    private static final Set<String> ALLOWED_POSITIONS =
            Set.of("president", "vice_president", "minister", "vice_minister", "member");

    private final ClubMemberMapper clubMemberMapper;
    private final ClubMapper clubMapper;
    private final UserMapper userMapper;
    private final DepartmentMapper departmentMapper;
    private final PermissionChecker permissionChecker;
    private final MembershipRoleSyncService membershipRoleSyncService;

    @Override
    public List<ClubMemberVO> listByClubId(Long clubId) {
        List<ClubMember> members = clubMemberMapper.selectList(new LambdaQueryWrapper<ClubMember>()
                .eq(ClubMember::getClubId, clubId)
                .eq(ClubMember::getStatus, 1)
                .orderByAsc(ClubMember::getId));
        if (members.isEmpty()) {
            return Collections.emptyList();
        }

        Set<Long> userIds = members.stream()
                .map(ClubMember::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> departmentIds = members.stream()
                .map(ClubMember::getDepartmentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, User> userMap = userIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, user -> user));
        Map<Long, Department> departmentMap = departmentIds.isEmpty() ? Collections.emptyMap()
                : departmentMapper.selectBatchIds(departmentIds).stream()
                .collect(Collectors.toMap(Department::getId, department -> department));

        return members.stream().map(member -> {
            ClubMemberVO vo = new ClubMemberVO();
            vo.setId(member.getId());
            vo.setClubId(member.getClubId());
            vo.setUserId(member.getUserId());
            vo.setDepartmentId(member.getDepartmentId());
            vo.setPosition(member.getPosition());
            vo.setJoinDate(member.getJoinDate());
            vo.setStatus(member.getStatus());
            vo.setRemark(member.getRemark());
            vo.setCreateTime(member.getCreateTime());

            User user = userMap.get(member.getUserId());
            if (user != null) {
                vo.setUsername(user.getUsername());
                vo.setRealName(user.getRealName());
                vo.setNickname(user.getNickname());
                vo.setCollege(user.getCollege());
                vo.setMajor(user.getMajor());
                vo.setGrade(user.getGrade());
            }
            Department department = departmentMap.get(member.getDepartmentId());
            if (department != null) {
                vo.setDepartmentName(department.getDeptName());
            }
            return vo;
        }).toList();
    }

    @Override
    public List<ClubMember> listByUserId(Long userId) {
        return clubMemberMapper.selectList(new LambdaQueryWrapper<ClubMember>()
                .eq(ClubMember::getUserId, userId)
                .eq(ClubMember::getStatus, 1));
    }

    @Override
    public MemberLookupVO lookupUser(Long clubId, String username) {
        permissionChecker.checkClubManager(clubId);
        if (username == null || username.trim().isEmpty()) {
            throw new BusinessException("请输入学号");
        }
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username.trim())
                .eq(User::getStatus, 1));
        if (user == null) {
            throw new BusinessException("未找到该学号对应的正常用户");
        }
        MemberLookupVO vo = new MemberLookupVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setCollege(user.getCollege());
        vo.setMajor(user.getMajor());
        vo.setGrade(user.getGrade());
        return vo;
    }

    @Override
    public ClubMember getById(Long id) {
        ClubMember member = clubMemberMapper.selectById(id);
        if (member == null) {
            throw new BusinessException("成员不存在");
        }
        return member;
    }

    @Override
    public ClubMember getByClubAndUser(Long clubId, Long userId) {
        return clubMemberMapper.selectOne(new LambdaQueryWrapper<ClubMember>()
                .eq(ClubMember::getClubId, clubId)
                .eq(ClubMember::getUserId, userId));
    }

    @Override
    @Transactional
    public void add(ClubMemberCreateDTO dto) {
        permissionChecker.checkClubManager(dto.getClubId());
        if (clubMapper.selectById(dto.getClubId()) == null) {
            throw new BusinessException("社团不存在");
        }

        String position = dto.getPosition() == null ? "member" : dto.getPosition();
        if (!ALLOWED_POSITIONS.contains(position)) {
            throw new BusinessException("成员职位不合法");
        }
        // 非系统管理员只能添加普通成员，防止越权提拔
        if (!permissionChecker.isAdmin() && !"member".equals(position)) {
            throw new BusinessException(403, "无权设置该成员职位");
        }

        User user = userMapper.selectById(dto.getUserId());
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException("用户不存在或状态异常");
        }
        checkDepartment(dto.getClubId(), dto.getDepartmentId());

        ClubMember exist = getByClubAndUser(dto.getClubId(), dto.getUserId());
        if (exist != null && exist.getStatus() != null && exist.getStatus() == 1) {
            throw new BusinessException("该用户已是社团成员");
        }
        if ("president".equals(position)) {
            checkPresidentUnique(dto.getClubId(), exist == null ? null : exist.getId());
        }

        ClubMember member = new ClubMember();
        member.setClubId(dto.getClubId());
        member.setUserId(dto.getUserId());
        member.setDepartmentId(dto.getDepartmentId());
        member.setPosition(position);
        member.setJoinDate(dto.getJoinDate() == null ? LocalDate.now() : dto.getJoinDate());
        member.setRemark(dto.getRemark());
        // 服务端固定为在职，忽略客户端传入的状态
        member.setStatus(1);

        if (exist != null) {
            // 重新加入时复用原成员记录，本次提交的部门/职位/时间/备注为准
            clubMemberMapper.update(null, new LambdaUpdateWrapper<ClubMember>()
                    .eq(ClubMember::getId, exist.getId())
                    .set(ClubMember::getDepartmentId, dto.getDepartmentId())
                    .set(ClubMember::getPosition, position)
                    .set(ClubMember::getJoinDate, member.getJoinDate())
                    .set(ClubMember::getRemark, dto.getRemark())
                    .set(ClubMember::getStatus, 1));
        } else {
            clubMemberMapper.insert(member);
        }

        membershipRoleSyncService.syncUserRoles(dto.getUserId());
        membershipRoleSyncService.syncClub(dto.getClubId());
    }

    @Override
    @Transactional
    public void update(ClubMemberUpdateDTO dto) {
        ClubMember existing = clubMemberMapper.selectById(dto.getId());
        if (existing == null) {
            throw new BusinessException("成员不存在");
        }
        permissionChecker.checkClubManager(existing.getClubId());

        if (dto.getPosition() != null && !ALLOWED_POSITIONS.contains(dto.getPosition())) {
            throw new BusinessException("成员职位不合法");
        }
        boolean positionChanged = dto.getPosition() != null
                && !dto.getPosition().equals(existing.getPosition());
        if (positionChanged) {
            if (!permissionChecker.isAdmin()) {
                throw new BusinessException(403, "无权修改成员职位");
            }
            if ("president".equals(dto.getPosition())) {
                checkPresidentUnique(existing.getClubId(), existing.getId());
            }
        }
        checkDepartment(existing.getClubId(), dto.getDepartmentId());

        LambdaUpdateWrapper<ClubMember> wrapper = new LambdaUpdateWrapper<ClubMember>()
                .eq(ClubMember::getId, existing.getId())
                .set(ClubMember::getDepartmentId, dto.getDepartmentId());
        if (dto.getPosition() != null) {
            wrapper.set(ClubMember::getPosition, dto.getPosition());
        }
        if (dto.getJoinDate() != null) {
            wrapper.set(ClubMember::getJoinDate, dto.getJoinDate());
        }
        if (dto.getRemark() != null) {
            wrapper.set(ClubMember::getRemark, dto.getRemark());
        }
        clubMemberMapper.update(null, wrapper);

        membershipRoleSyncService.syncUserRoles(existing.getUserId());
        membershipRoleSyncService.syncClub(existing.getClubId());
    }

    @Override
    @Transactional
    public void delete(Long id) {
        ClubMember member = clubMemberMapper.selectById(id);
        if (member == null) {
            throw new BusinessException("成员不存在");
        }
        permissionChecker.checkClubManager(member.getClubId());
        ClubMember statusUpdate = new ClubMember();
        statusUpdate.setId(id);
        statusUpdate.setStatus(0);
        clubMemberMapper.updateById(statusUpdate);
        membershipRoleSyncService.syncUserRoles(member.getUserId());
        membershipRoleSyncService.syncClub(member.getClubId());
    }

    @Override
    @Transactional
    public void quitClub(Long clubId, Long userId) {
        if (!permissionChecker.currentUserId().equals(userId)) {
            throw new BusinessException(403, "只能退出自己所在的社团");
        }
        ClubMember member = getByClubAndUser(clubId, userId);
        if (member == null) {
            throw new BusinessException("您不是该社团成员");
        }
        member.setStatus(0);
        clubMemberMapper.updateById(member);
        membershipRoleSyncService.syncUserRoles(userId);
        membershipRoleSyncService.syncClub(clubId);
    }

    /** 每个社团最多一个在职社长 */
    private void checkPresidentUnique(Long clubId, Long excludeMemberId) {
        LambdaQueryWrapper<ClubMember> wrapper = new LambdaQueryWrapper<ClubMember>()
                .eq(ClubMember::getClubId, clubId)
                .eq(ClubMember::getStatus, 1)
                .eq(ClubMember::getPosition, "president");
        if (excludeMemberId != null) {
            wrapper.ne(ClubMember::getId, excludeMemberId);
        }
        if (clubMemberMapper.selectCount(wrapper) > 0) {
            throw new BusinessException("该社团已有在职社长，请先调整原社长职位");
        }
    }

    /** 部门必须存在且属于同一社团 */
    private void checkDepartment(Long clubId, Long departmentId) {
        if (departmentId == null) {
            return;
        }
        Department department = departmentMapper.selectById(departmentId);
        if (department == null || !clubId.equals(department.getClubId())) {
            throw new BusinessException("所选部门不属于该社团");
        }
    }

}
