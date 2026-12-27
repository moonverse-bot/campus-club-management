package org.example.campusclubmanagement.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.campusclubmanagement.common.PageResult;
import org.example.campusclubmanagement.common.Result;
import org.example.campusclubmanagement.dto.DynamicCommentCreateDTO;
import org.example.campusclubmanagement.dto.DynamicCommentVO;
import org.example.campusclubmanagement.dto.DynamicCreateDTO;
import org.example.campusclubmanagement.dto.DynamicLikeVO;
import org.example.campusclubmanagement.dto.DynamicUpdateDTO;
import org.example.campusclubmanagement.dto.DynamicVO;
import org.example.campusclubmanagement.service.DynamicService;
import org.springframework.web.bind.annotation.*;

/**
 * 动态管理控制器
 */
@RestController
@RequestMapping("/dynamics")
@RequiredArgsConstructor
public class DynamicController {

    private final DynamicService dynamicService;

    /**
     * 分页查询动态
     */
    @GetMapping
    public Result<IPage<DynamicVO>> pageList(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) Long clubId) {
        return Result.success(dynamicService.pageList(current, size, clubId));
    }

    /**
     * 根据ID查询动态
     */
    @GetMapping("/{id:\\d+}")
    public Result<DynamicVO> getById(@PathVariable Long id) {
        return Result.success(dynamicService.getById(id));
    }

    /**
     * 新增动态
     */
    @PostMapping
    public Result<Void> add(@Valid @RequestBody DynamicCreateDTO dynamic) {
        dynamicService.add(dynamic);
        return Result.success();
    }

    /**
     * 更新动态（仅内容与图片）
     */
    @PutMapping
    public Result<Void> update(@Valid @RequestBody DynamicUpdateDTO dynamic) {
        dynamicService.update(dynamic);
        return Result.success();
    }

    /**
     * 删除动态
     */
    @DeleteMapping("/{id:\\d+}")
    public Result<Void> delete(@PathVariable Long id) {
        dynamicService.delete(id);
        return Result.success();
    }

    /**
     * 点赞/取消点赞
     */
    @PostMapping("/{id:\\d+}/like")
    public Result<DynamicLikeVO> toggleLike(@PathVariable Long id) {
        return Result.success(dynamicService.toggleLike(id));
    }

    /**
     * 动态评论分页
     */
    @GetMapping("/{id:\\d+}/comments")
    public Result<PageResult<DynamicCommentVO>> listComments(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size) {
        return Result.success(dynamicService.listComments(id, current, size));
    }

    /**
     * 发表评论
     */
    @PostMapping("/{id:\\d+}/comments")
    public Result<Void> addComment(@PathVariable Long id,
                                   @Valid @RequestBody DynamicCommentCreateDTO comment) {
        dynamicService.addComment(id, comment);
        return Result.success();
    }

    /**
     * 删除评论（评论作者、动态作者或系统管理员）
     */
    @DeleteMapping("/comments/{commentId:\\d+}")
    public Result<Void> deleteComment(@PathVariable Long commentId) {
        dynamicService.deleteComment(commentId);
        return Result.success();
    }
}
