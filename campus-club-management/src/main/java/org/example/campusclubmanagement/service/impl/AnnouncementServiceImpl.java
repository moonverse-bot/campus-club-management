package org.example.campusclubmanagement.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.example.campusclubmanagement.dto.AnnouncementCreateDTO;
import org.example.campusclubmanagement.dto.AnnouncementUpdateDTO;
import org.example.campusclubmanagement.dto.AnnouncementVO;
import org.example.campusclubmanagement.entity.Announcement;
import org.example.campusclubmanagement.entity.Club;
import org.example.campusclubmanagement.entity.User;
import org.example.campusclubmanagement.exception.BusinessException;
import org.example.campusclubmanagement.mapper.AnnouncementMapper;
import org.example.campusclubmanagement.mapper.ClubMapper;
import org.example.campusclubmanagement.mapper.UserMapper;
import org.example.campusclubmanagement.service.AnnouncementService;
import org.example.campusclubmanagement.service.PermissionChecker;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 公告服务实现
 */
@Service
@RequiredArgsConstructor
public class AnnouncementServiceImpl implements AnnouncementService {

    private final AnnouncementMapper announcementMapper;
    private final UserMapper userMapper;
    private final ClubMapper clubMapper;
    private final PermissionChecker permissionChecker;

    @Override
    public List<AnnouncementVO> listTop() {
        return toVOList(announcementMapper.selectList(new LambdaQueryWrapper<Announcement>()
                .eq(Announcement::getIsTop, 1)
                .orderByDesc(Announcement::getCreateTime)
                .last("LIMIT 10")));
    }

    @Override
    public List<AnnouncementVO> listByClubId(Long clubId) {
        return toVOList(announcementMapper.selectList(new LambdaQueryWrapper<Announcement>()
                .eq(Announcement::getClubId, clubId)
                .orderByDesc(Announcement::getCreateTime)));
    }

    @Override
    public IPage<AnnouncementVO> pageList(Long current, Long size, Long clubId) {
        LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<>();
        if (clubId != null) {
            wrapper.eq(Announcement::getClubId, clubId);
        }
        wrapper.orderByDesc(Announcement::getIsTop)
                .orderByDesc(Announcement::getCreateTime);
        Page<Announcement> page = announcementMapper.selectPage(new Page<>(current, size), wrapper);

        Page<AnnouncementVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(toVOList(page.getRecords()));
        return result;
    }

    @Override
    public AnnouncementVO getById(Long id) {
        Announcement announcement = announcementMapper.selectById(id);
        if (announcement == null) {
            throw new BusinessException("公告不存在");
        }
        List<AnnouncementVO> list = toVOList(List.of(announcement));
        return list.get(0);
    }

    @Override
    public void add(AnnouncementCreateDTO dto) {
        checkAnnouncementPermission(dto.getClubId());
        if (dto.getClubId() != null && clubMapper.selectById(dto.getClubId()) == null) {
            throw new BusinessException("社团不存在");
        }

        Announcement announcement = new Announcement();
        announcement.setClubId(dto.getClubId());
        announcement.setTitle(dto.getTitle());
        announcement.setContent(dto.getContent());
        announcement.setIsTop(dto.getIsTop() == null ? 0 : dto.getIsTop());
        // 发布人由服务端控制，忽略客户端传入
        announcement.setPublisherId(permissionChecker.currentUserId());
        announcementMapper.insert(announcement);
    }

    @Override
    public void update(AnnouncementUpdateDTO dto) {
        Announcement existing = announcementMapper.selectById(dto.getId());
        if (existing == null) {
            throw new BusinessException("公告不存在");
        }
        checkAnnouncementPermission(existing.getClubId());
        // 所属社团与发布人不可修改
        LambdaUpdateWrapper<Announcement> wrapper = new LambdaUpdateWrapper<Announcement>()
                .eq(Announcement::getId, dto.getId())
                .set(Announcement::getTitle, dto.getTitle())
                .set(Announcement::getContent, dto.getContent());
        if (dto.getIsTop() != null) {
            wrapper.set(Announcement::getIsTop, dto.getIsTop());
        }
        announcementMapper.update(null, wrapper);
    }

    @Override
    public void delete(Long id) {
        Announcement existing = announcementMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("公告不存在");
        }
        checkAnnouncementPermission(existing.getClubId());
        announcementMapper.deleteById(id);
    }

    /** 全校公告(无 clubId)仅系统管理员可发；社团公告限本社团管理者 */
    private void checkAnnouncementPermission(Long clubId) {
        if (clubId == null) {
            permissionChecker.checkAdmin();
        } else {
            permissionChecker.checkClubManager(clubId);
        }
    }

    /** 批量装配发布人与社团名称，避免 N+1 */
    private List<AnnouncementVO> toVOList(List<Announcement> announcements) {
        if (announcements == null || announcements.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> publisherIds = announcements.stream()
                .map(Announcement::getPublisherId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> clubIds = announcements.stream()
                .map(Announcement::getClubId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, User> userMap = publisherIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(publisherIds).stream()
                .collect(Collectors.toMap(User::getId, user -> user));
        Map<Long, Club> clubMap = clubIds.isEmpty() ? Collections.emptyMap()
                : clubMapper.selectBatchIds(clubIds).stream()
                .collect(Collectors.toMap(Club::getId, club -> club));

        return announcements.stream().map(announcement -> {
            AnnouncementVO vo = new AnnouncementVO();
            vo.setId(announcement.getId());
            vo.setTitle(announcement.getTitle());
            vo.setContent(announcement.getContent());
            vo.setIsTop(announcement.getIsTop());
            vo.setCreateTime(announcement.getCreateTime());
            vo.setClubId(announcement.getClubId());
            vo.setPublisherId(announcement.getPublisherId());

            User publisher = userMap.get(announcement.getPublisherId());
            if (publisher != null) {
                vo.setPublisherName(displayName(publisher));
            }
            Club club = clubMap.get(announcement.getClubId());
            if (club != null) {
                vo.setClubName(club.getClubName());
            }
            return vo;
        }).toList();
    }

    /** 优先真实姓名，其次昵称，最后学号 */
    private String displayName(User user) {
        if (user.getRealName() != null && !user.getRealName().isBlank()) {
            return user.getRealName();
        }
        if (user.getNickname() != null && !user.getNickname().isBlank()) {
            return user.getNickname();
        }
        return user.getUsername();
    }
}
