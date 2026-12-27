package org.example.campusclubmanagement.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.example.campusclubmanagement.common.PageResult;
import org.example.campusclubmanagement.dto.DynamicCommentCreateDTO;
import org.example.campusclubmanagement.dto.DynamicCommentVO;
import org.example.campusclubmanagement.dto.DynamicCreateDTO;
import org.example.campusclubmanagement.dto.DynamicLikeVO;
import org.example.campusclubmanagement.dto.DynamicUpdateDTO;
import org.example.campusclubmanagement.dto.DynamicVO;
import org.example.campusclubmanagement.entity.Dynamic;
import org.example.campusclubmanagement.entity.DynamicComment;
import org.example.campusclubmanagement.entity.DynamicLike;
import org.example.campusclubmanagement.entity.User;
import org.example.campusclubmanagement.exception.BusinessException;
import org.example.campusclubmanagement.mapper.DynamicCommentMapper;
import org.example.campusclubmanagement.mapper.DynamicLikeMapper;
import org.example.campusclubmanagement.mapper.DynamicMapper;
import org.example.campusclubmanagement.mapper.UserMapper;
import org.example.campusclubmanagement.service.DynamicService;
import org.example.campusclubmanagement.service.PermissionChecker;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 动态服务实现
 */
@Service
@RequiredArgsConstructor
public class DynamicServiceImpl implements DynamicService {

    private static final int MAX_IMAGES = 9;

    private final DynamicMapper dynamicMapper;
    private final DynamicLikeMapper dynamicLikeMapper;
    private final DynamicCommentMapper dynamicCommentMapper;
    private final UserMapper userMapper;
    private final PermissionChecker permissionChecker;

    @Override
    public IPage<DynamicVO> pageList(Long current, Long size, Long clubId) {
        long pageCurrent = current == null || current < 1 ? 1L : current;
        long pageSize = size == null || size < 1 ? 10L : Math.min(size, 100L);
        LambdaQueryWrapper<Dynamic> wrapper = new LambdaQueryWrapper<>();
        if (clubId != null) {
            wrapper.eq(Dynamic::getClubId, clubId);
        }
        wrapper.orderByDesc(Dynamic::getCreateTime).orderByDesc(Dynamic::getId);
        Page<Dynamic> page = dynamicMapper.selectPage(new Page<>(pageCurrent, pageSize), wrapper);

        Long currentUserId = permissionChecker.currentUserId();
        Set<Long> likedIds = likedDynamicIds(
                page.getRecords().stream().map(Dynamic::getId).toList(), currentUserId);
        List<DynamicVO> records = page.getRecords().stream()
                .map(item -> toVO(item, likedIds.contains(item.getId())))
                .toList();
        Page<DynamicVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(records);
        return result;
    }

    @Override
    public DynamicVO getById(Long id) {
        Dynamic dynamic = requireDynamic(id);
        Set<Long> likedIds = likedDynamicIds(List.of(id), permissionChecker.currentUserId());
        return toVO(dynamic, likedIds.contains(id));
    }

    @Override
    public void add(DynamicCreateDTO dto) {
        Long currentUserId = permissionChecker.currentUserId();
        // 指定社团时，仅该社团成员或系统管理员可发布
        if (dto.getClubId() != null
                && permissionChecker.positionInClub(dto.getClubId()) == null
                && !permissionChecker.isAdmin()) {
            throw new BusinessException(403, "只能发布自己所在社团的动态");
        }
        validateImages(dto.getImages());

        Dynamic dynamic = new Dynamic();
        dynamic.setClubId(dto.getClubId());
        // 发布人和互动计数由服务端控制
        dynamic.setUserId(currentUserId);
        dynamic.setContent(dto.getContent());
        dynamic.setImages(dto.getImages());
        dynamic.setLikeCount(0);
        dynamic.setCommentCount(0);
        dynamicMapper.insert(dynamic);
    }

    @Override
    public void update(DynamicUpdateDTO dto) {
        Dynamic existing = requireDynamic(dto.getId());
        checkOwnOrAdmin(existing.getUserId());
        validateImages(dto.getImages());
        // 仅允许修改内容与图片，社团归属、发布人和计数保持不变
        dynamicMapper.update(null, new LambdaUpdateWrapper<Dynamic>()
                .eq(Dynamic::getId, dto.getId())
                .set(Dynamic::getContent, dto.getContent())
                .set(Dynamic::getImages, dto.getImages()));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Dynamic existing = requireDynamic(id);
        checkOwnOrAdmin(existing.getUserId());
        // 同步清理点赞（物理删除）与评论（逻辑删除），避免孤立数据
        dynamicLikeMapper.delete(new LambdaQueryWrapper<DynamicLike>()
                .eq(DynamicLike::getDynamicId, id));
        dynamicCommentMapper.delete(new LambdaQueryWrapper<DynamicComment>()
                .eq(DynamicComment::getDynamicId, id));
        dynamicMapper.deleteById(id);
    }

    @Override
    @Transactional
    public DynamicLikeVO toggleLike(Long id) {
        requireDynamic(id);
        Long currentUserId = permissionChecker.currentUserId();
        DynamicLike existing = dynamicLikeMapper.selectOne(new LambdaQueryWrapper<DynamicLike>()
                .eq(DynamicLike::getDynamicId, id)
                .eq(DynamicLike::getUserId, currentUserId));
        boolean liked;
        if (existing == null) {
            DynamicLike like = new DynamicLike();
            like.setDynamicId(id);
            like.setUserId(currentUserId);
            dynamicLikeMapper.insert(like);
            dynamicMapper.increaseLikeCount(id);
            liked = true;
        } else {
            dynamicLikeMapper.deleteById(existing.getId());
            dynamicMapper.decreaseLikeCount(id);
            liked = false;
        }
        Dynamic latest = dynamicMapper.selectById(id);
        DynamicLikeVO vo = new DynamicLikeVO();
        vo.setLiked(liked);
        vo.setLikeCount(latest == null || latest.getLikeCount() == null ? 0 : latest.getLikeCount());
        return vo;
    }

    @Override
    public PageResult<DynamicCommentVO> listComments(Long dynamicId, Long current, Long size) {
        requireDynamic(dynamicId);
        long pageCurrent = current == null || current < 1 ? 1L : current;
        long pageSize = size == null || size < 1 ? 10L : Math.min(size, 100L);
        Page<DynamicComment> page = dynamicCommentMapper.selectPage(
                new Page<>(pageCurrent, pageSize),
                new LambdaQueryWrapper<DynamicComment>()
                        .eq(DynamicComment::getDynamicId, dynamicId)
                        .orderByDesc(DynamicComment::getCreateTime)
                        .orderByDesc(DynamicComment::getId));
        return new PageResult<>(page.getTotal(), page.getPages(), page.getCurrent(), page.getSize(),
                toCommentVOList(page.getRecords()));
    }

    @Override
    @Transactional
    public void addComment(Long dynamicId, DynamicCommentCreateDTO dto) {
        requireDynamic(dynamicId);
        String content = dto.getContent() == null ? "" : dto.getContent().trim();
        if (content.isEmpty()) {
            throw new BusinessException("评论内容不能为空");
        }
        if (content.length() > 500) {
            throw new BusinessException("评论内容不能超过500个字符");
        }
        DynamicComment comment = new DynamicComment();
        comment.setDynamicId(dynamicId);
        comment.setUserId(permissionChecker.currentUserId());
        comment.setContent(content);
        dynamicCommentMapper.insert(comment);
        dynamicMapper.increaseCommentCount(dynamicId);
    }

    @Override
    @Transactional
    public void deleteComment(Long commentId) {
        DynamicComment comment = dynamicCommentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException("评论不存在");
        }
        Dynamic dynamic = dynamicMapper.selectById(comment.getDynamicId());
        Long currentUserId = permissionChecker.currentUserId();
        boolean allowed = permissionChecker.isAdmin()
                || currentUserId.equals(comment.getUserId())
                || (dynamic != null && currentUserId.equals(dynamic.getUserId()));
        if (!allowed) {
            throw new BusinessException(403, "无权删除该评论");
        }
        int updated = dynamicCommentMapper.delete(new LambdaQueryWrapper<DynamicComment>()
                .eq(DynamicComment::getId, commentId));
        if (updated == 0) {
            throw new BusinessException("评论不存在或已被删除");
        }
        dynamicMapper.decreaseCommentCount(comment.getDynamicId());
    }

    private Dynamic requireDynamic(Long id) {
        Dynamic dynamic = dynamicMapper.selectById(id);
        if (dynamic == null) {
            throw new BusinessException("动态不存在");
        }
        return dynamic;
    }

    /** 图片列表最多 9 张，服务端兜底校验 */
    private void validateImages(String images) {
        if (images == null || images.isBlank()) {
            return;
        }
        long count = Arrays.stream(images.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .count();
        if (count > MAX_IMAGES) {
            throw new BusinessException("动态图片最多9张");
        }
    }

    private Set<Long> likedDynamicIds(Collection<Long> dynamicIds, Long userId) {
        List<Long> ids = dynamicIds.stream().filter(Objects::nonNull).toList();
        if (ids.isEmpty()) {
            return Collections.emptySet();
        }
        return dynamicLikeMapper.selectList(new LambdaQueryWrapper<DynamicLike>()
                        .eq(DynamicLike::getUserId, userId)
                        .in(DynamicLike::getDynamicId, ids))
                .stream()
                .map(DynamicLike::getDynamicId)
                .collect(Collectors.toSet());
    }

    private DynamicVO toVO(Dynamic dynamic, boolean liked) {
        DynamicVO vo = new DynamicVO();
        BeanUtils.copyProperties(dynamic, vo);
        vo.setLiked(liked);
        return vo;
    }

    /** 批量补全评论用户信息，避免 N+1 查询 */
    private List<DynamicCommentVO> toCommentVOList(List<DynamicComment> comments) {
        if (comments.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> userIds = comments.stream()
                .map(DynamicComment::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, User> users = userIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        return comments.stream().map(comment -> {
            DynamicCommentVO vo = new DynamicCommentVO();
            vo.setId(comment.getId());
            vo.setDynamicId(comment.getDynamicId());
            vo.setUserId(comment.getUserId());
            vo.setContent(comment.getContent());
            vo.setCreateTime(comment.getCreateTime());
            User user = users.get(comment.getUserId());
            if (user != null) {
                vo.setUsername(user.getUsername());
                vo.setRealName(user.getRealName());
                vo.setNickname(user.getNickname());
                vo.setAvatar(user.getAvatar());
            }
            return vo;
        }).toList();
    }

    private void checkOwnOrAdmin(Long ownerId) {
        if (permissionChecker.isAdmin()) {
            return;
        }
        if (!permissionChecker.currentUserId().equals(ownerId)) {
            throw new BusinessException(403, "只能操作自己发布的动态");
        }
    }
}
