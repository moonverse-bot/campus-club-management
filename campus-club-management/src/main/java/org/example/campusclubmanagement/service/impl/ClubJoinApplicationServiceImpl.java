package org.example.campusclubmanagement.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.example.campusclubmanagement.common.PageResult;
import org.example.campusclubmanagement.dto.ClubJoinApplicationCreateDTO;
import org.example.campusclubmanagement.dto.ClubJoinApplicationQueryDTO;
import org.example.campusclubmanagement.dto.ClubJoinApplicationReviewDTO;
import org.example.campusclubmanagement.dto.ClubJoinApplicationVO;
import org.example.campusclubmanagement.dto.ClubMemberCreateDTO;
import org.example.campusclubmanagement.entity.Club;
import org.example.campusclubmanagement.entity.ClubJoinApplication;
import org.example.campusclubmanagement.entity.ClubMember;
import org.example.campusclubmanagement.entity.User;
import org.example.campusclubmanagement.exception.BusinessException;
import org.example.campusclubmanagement.mapper.ClubJoinApplicationMapper;
import org.example.campusclubmanagement.mapper.ClubMapper;
import org.example.campusclubmanagement.mapper.ClubMemberMapper;
import org.example.campusclubmanagement.mapper.UserMapper;
import org.example.campusclubmanagement.service.ClubJoinApplicationService;
import org.example.campusclubmanagement.service.ClubMemberService;
import org.example.campusclubmanagement.service.PermissionChecker;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 入社申请服务实现
 */
@Service
@RequiredArgsConstructor
public class ClubJoinApplicationServiceImpl implements ClubJoinApplicationService {

    private static final int STATUS_PENDING = 0;
    private static final int STATUS_APPROVED = 1;
    private static final int STATUS_REJECTED = 2;

    private final ClubJoinApplicationMapper joinApplicationMapper;
    private final ClubMemberMapper clubMemberMapper;
    private final ClubMapper clubMapper;
    private final UserMapper userMapper;
    private final PermissionChecker permissionChecker;
    private final ClubMemberService clubMemberService;

    @Override
    @Transactional
    public void create(ClubJoinApplicationCreateDTO createDTO) {
        Long currentUserId = permissionChecker.currentUserId();
        Club club = clubMapper.selectById(createDTO.getClubId());
        if (club == null) {
            throw new BusinessException("社团不存在或已注销");
        }
        if (!Integer.valueOf(1).equals(club.getStatus())) {
            throw new BusinessException("该社团当前不可申请");
        }

        ClubMember member = clubMemberMapper.selectOne(new LambdaQueryWrapper<ClubMember>()
                .eq(ClubMember::getClubId, createDTO.getClubId())
                .eq(ClubMember::getUserId, currentUserId)
                .eq(ClubMember::getStatus, 1));
        if (member != null) {
            throw new BusinessException("您已是该社团成员，无需重复申请");
        }

        Long pendingCount = joinApplicationMapper.selectCount(new LambdaQueryWrapper<ClubJoinApplication>()
                .eq(ClubJoinApplication::getClubId, createDTO.getClubId())
                .eq(ClubJoinApplication::getUserId, currentUserId)
                .eq(ClubJoinApplication::getStatus, STATUS_PENDING));
        if (pendingCount != null && pendingCount > 0) {
            throw new BusinessException("您在该社团已有待审批的入社申请");
        }

        ClubJoinApplication application = new ClubJoinApplication();
        application.setClubId(createDTO.getClubId());
        application.setUserId(currentUserId);
        application.setReason(trimToNull(createDTO.getReason()));
        application.setStatus(STATUS_PENDING);
        application.setReviewerId(null);
        application.setReviewRemark(null);
        application.setReviewTime(null);
        joinApplicationMapper.insert(application);
    }

    @Override
    public PageResult<ClubJoinApplicationVO> listMine(ClubJoinApplicationQueryDTO queryDTO) {
        Long currentUserId = permissionChecker.currentUserId();
        validateStatus(queryDTO.getStatus());
        LambdaQueryWrapper<ClubJoinApplication> wrapper = new LambdaQueryWrapper<ClubJoinApplication>()
                .eq(ClubJoinApplication::getUserId, currentUserId)
                .eq(queryDTO.getClubId() != null, ClubJoinApplication::getClubId, queryDTO.getClubId())
                .eq(queryDTO.getStatus() != null, ClubJoinApplication::getStatus, queryDTO.getStatus())
                .orderByAsc(ClubJoinApplication::getStatus)
                .orderByDesc(ClubJoinApplication::getCreateTime);
        return page(queryDTO, wrapper);
    }

    @Override
    public PageResult<ClubJoinApplicationVO> listByClub(Long clubId, ClubJoinApplicationQueryDTO queryDTO) {
        if (clubId == null) {
            throw new BusinessException("社团ID不能为空");
        }
        if (clubMapper.selectById(clubId) == null) {
            throw new BusinessException("社团不存在或已注销");
        }
        permissionChecker.checkClubManager(clubId);
        validateStatus(queryDTO.getStatus());
        LambdaQueryWrapper<ClubJoinApplication> wrapper = new LambdaQueryWrapper<ClubJoinApplication>()
                .eq(ClubJoinApplication::getClubId, clubId)
                .eq(queryDTO.getStatus() != null, ClubJoinApplication::getStatus, queryDTO.getStatus())
                .orderByAsc(ClubJoinApplication::getStatus)
                .orderByDesc(ClubJoinApplication::getCreateTime);
        return page(queryDTO, wrapper);
    }

    @Override
    @Transactional
    public void review(Long id, ClubJoinApplicationReviewDTO reviewDTO) {
        Long currentUserId = permissionChecker.currentUserId();
        ClubJoinApplication application = joinApplicationMapper.selectById(id);
        if (application == null) {
            throw new BusinessException("入社申请不存在");
        }
        permissionChecker.checkClubManager(application.getClubId());

        Integer reviewStatus = reviewDTO.getStatus();
        if (reviewStatus == null
                || (reviewStatus != STATUS_APPROVED && reviewStatus != STATUS_REJECTED)) {
            throw new BusinessException("审批结果只能为通过或拒绝");
        }
        if (currentUserId.equals(application.getUserId())) {
            throw new BusinessException(403, "不能审批自己提交的入社申请");
        }
        if (!Integer.valueOf(STATUS_PENDING).equals(application.getStatus())) {
            throw new BusinessException("该申请已处理，不能重复审批");
        }
        String reviewRemark = trimToNull(reviewDTO.getReviewRemark());

        if (reviewStatus == STATUS_APPROVED) {
            checkApprovable(application);
        }

        int updated = joinApplicationMapper.update(null, new LambdaUpdateWrapper<ClubJoinApplication>()
                .eq(ClubJoinApplication::getId, id)
                .eq(ClubJoinApplication::getStatus, STATUS_PENDING)
                .set(ClubJoinApplication::getStatus, reviewStatus)
                .set(ClubJoinApplication::getReviewerId, currentUserId)
                .set(ClubJoinApplication::getReviewRemark, reviewRemark)
                .set(ClubJoinApplication::getReviewTime, LocalDateTime.now()));
        if (updated == 0) {
            throw new BusinessException("该申请已被其他管理员处理");
        }
        if (reviewStatus == STATUS_REJECTED) {
            return;
        }

        ClubMemberCreateDTO memberDTO = new ClubMemberCreateDTO();
        memberDTO.setClubId(application.getClubId());
        memberDTO.setUserId(application.getUserId());
        memberDTO.setPosition("member");
        memberDTO.setRemark("入社申请审批通过");
        clubMemberService.add(memberDTO);
    }

    /** 审批通过前校验社团与申请人状态，保证失败时提示明确 */
    private void checkApprovable(ClubJoinApplication application) {
        if (clubMapper.selectById(application.getClubId()) == null) {
            throw new BusinessException("社团不存在或已注销");
        }
        User applicant = userMapper.selectById(application.getUserId());
        if (applicant == null || !Integer.valueOf(1).equals(applicant.getStatus())) {
            throw new BusinessException("申请人不存在或已被禁用");
        }
        ClubMember member = clubMemberMapper.selectOne(new LambdaQueryWrapper<ClubMember>()
                .eq(ClubMember::getClubId, application.getClubId())
                .eq(ClubMember::getUserId, application.getUserId())
                .eq(ClubMember::getStatus, 1));
        if (member != null) {
            throw new BusinessException("该用户已是社团成员，无需重复审批");
        }
    }

    private PageResult<ClubJoinApplicationVO> page(ClubJoinApplicationQueryDTO queryDTO,
                                                   LambdaQueryWrapper<ClubJoinApplication> wrapper) {
        long current = normalizeCurrent(queryDTO.getCurrent());
        long size = normalizeSize(queryDTO.getSize());
        Page<ClubJoinApplication> page = joinApplicationMapper.selectPage(new Page<>(current, size), wrapper);
        return new PageResult<>(page.getTotal(), page.getPages(), page.getCurrent(), page.getSize(),
                toVOList(page.getRecords()));
    }

    /** 批量补齐社团、申请人、审批人名称，避免 N+1 查询 */
    private List<ClubJoinApplicationVO> toVOList(List<ClubJoinApplication> records) {
        if (records.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> userIds = records.stream()
                .flatMap(record -> Stream.of(record.getUserId(), record.getReviewerId()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> clubIds = records.stream()
                .map(ClubJoinApplication::getClubId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, User> users = userIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Map<Long, Club> clubs = clubIds.isEmpty() ? Collections.emptyMap()
                : clubMapper.selectBatchIds(clubIds).stream()
                .collect(Collectors.toMap(Club::getId, Function.identity()));

        return records.stream().map(record -> {
            ClubJoinApplicationVO vo = new ClubJoinApplicationVO();
            BeanUtils.copyProperties(record, vo);
            Club club = clubs.get(record.getClubId());
            if (club != null) {
                vo.setClubName(club.getClubName());
            }
            User applicant = users.get(record.getUserId());
            if (applicant != null) {
                vo.setUsername(applicant.getUsername());
                vo.setRealName(applicant.getRealName());
                vo.setNickname(applicant.getNickname());
                vo.setCollege(applicant.getCollege());
                vo.setMajor(applicant.getMajor());
                vo.setGrade(applicant.getGrade());
            }
            User reviewer = users.get(record.getReviewerId());
            if (reviewer != null) {
                vo.setReviewerName(displayName(reviewer));
            }
            return vo;
        }).toList();
    }

    private void validateStatus(Integer status) {
        if (status != null && status != STATUS_PENDING
                && status != STATUS_APPROVED && status != STATUS_REJECTED) {
            throw new BusinessException("审批状态参数不合法");
        }
    }

    private long normalizeCurrent(Long current) {
        return current == null || current < 1 ? 1L : current;
    }

    private long normalizeSize(Long size) {
        return size == null || size < 1 ? 10L : Math.min(size, 100L);
    }

    private String displayName(User user) {
        if (user.getRealName() != null && !user.getRealName().isBlank()) {
            return user.getRealName();
        }
        if (user.getNickname() != null && !user.getNickname().isBlank()) {
            return user.getNickname();
        }
        return user.getUsername();
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
