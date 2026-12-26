package org.example.campusclubmanagement.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.example.campusclubmanagement.common.PageResult;
import org.example.campusclubmanagement.dto.ClubCreateDTO;
import org.example.campusclubmanagement.dto.ClubQueryDTO;
import org.example.campusclubmanagement.dto.ClubUpdateDTO;
import org.example.campusclubmanagement.entity.Club;
import org.example.campusclubmanagement.entity.ClubMember;
import org.example.campusclubmanagement.entity.User;
import org.example.campusclubmanagement.exception.BusinessException;
import org.example.campusclubmanagement.mapper.ClubMapper;
import org.example.campusclubmanagement.mapper.ClubMemberMapper;
import org.example.campusclubmanagement.mapper.UserMapper;
import org.example.campusclubmanagement.service.ClubService;
import org.example.campusclubmanagement.service.MembershipRoleSyncService;
import org.example.campusclubmanagement.service.PermissionChecker;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 社团服务实现
 */
@Service
@RequiredArgsConstructor
public class ClubServiceImpl implements ClubService {

    private final ClubMapper clubMapper;
    private final ClubMemberMapper clubMemberMapper;
    private final UserMapper userMapper;
    private final PermissionChecker permissionChecker;
    private final MembershipRoleSyncService membershipRoleSyncService;

    @Override
    public PageResult<Club> pageList(ClubQueryDTO queryDTO) {
        LambdaQueryWrapper<Club> wrapper = new LambdaQueryWrapper<>();
        if (queryDTO.getKeyword() != null && !queryDTO.getKeyword().isEmpty()) {
            wrapper.like(Club::getClubName, queryDTO.getKeyword())
                    .or()
                    .like(Club::getClubCode, queryDTO.getKeyword());
        }
        if (queryDTO.getCategory() != null && !queryDTO.getCategory().isEmpty()) {
            wrapper.eq(Club::getCategory, queryDTO.getCategory());
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(Club::getStatus, queryDTO.getStatus());
        }
        wrapper.orderByDesc(Club::getCreateTime);

        Page<Club> page = clubMapper.selectPage(
                new Page<>(queryDTO.getCurrent(), queryDTO.getSize()),
                wrapper
        );

        return new PageResult<>(page.getTotal(), page.getPages(), page.getCurrent(), page.getSize(), page.getRecords());
    }

    @Override
    public Club getById(Long id) {
        Club club = clubMapper.selectById(id);
        if (club == null) {
            throw new BusinessException("社团不存在");
        }
        if (club.getPresidentId() != null) {
            User president = userMapper.selectById(club.getPresidentId());
            if (president != null) {
                club.setPresidentName(displayName(president));
            }
        }
        return club;
    }

    /** 优先真实姓名，其次昵称，避免前端出现“用户#id” */
    private String displayName(User user) {
        if (user.getRealName() != null && !user.getRealName().isBlank()) {
            return user.getRealName();
        }
        if (user.getNickname() != null && !user.getNickname().isBlank()) {
            return user.getNickname();
        }
        return user.getUsername();
    }

    @Override
    public void add(ClubCreateDTO dto) {
        Club club = new Club();
        BeanUtils.copyProperties(dto, club);
        permissionChecker.checkAdmin();
        // 检查社团名称是否已存在
        Long count = clubMapper.selectCount(new LambdaQueryWrapper<Club>()
                .eq(Club::getClubName, club.getClubName()));
        if (count > 0) {
            throw new BusinessException("社团名称已存在");
        }
        if (club.getMemberCount() == null) {
            club.setMemberCount(0);
        }
        if (club.getStatus() == null) {
            club.setStatus(1);
        }
        clubMapper.insert(club);
    }

    @Override
    public void update(ClubUpdateDTO dto) {
        Club club = new Club();
        BeanUtils.copyProperties(dto, club);
        permissionChecker.checkAdmin();
        if (club.getId() == null) {
            throw new BusinessException("社团ID不能为空");
        }
        clubMapper.updateById(club);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        permissionChecker.checkAdmin();
        List<Long> activeUserIds = clubMemberMapper.selectList(new LambdaQueryWrapper<ClubMember>()
                        .select(ClubMember::getUserId)
                        .eq(ClubMember::getClubId, id)
                        .eq(ClubMember::getStatus, 1))
                .stream()
                .map(ClubMember::getUserId)
                .toList();
        if (!activeUserIds.isEmpty()) {
            clubMemberMapper.update(null, new LambdaUpdateWrapper<ClubMember>()
                    .eq(ClubMember::getClubId, id)
                    .eq(ClubMember::getStatus, 1)
                    .set(ClubMember::getStatus, 0));
        }
        clubMapper.deleteById(id);
        membershipRoleSyncService.syncUsers(activeUserIds);
    }

    @Override
    public PageResult<Club> listAll(ClubQueryDTO queryDTO) {
        queryDTO.setCurrent(1L);
        queryDTO.setSize(100L);
        return pageList(queryDTO);
    }
}
