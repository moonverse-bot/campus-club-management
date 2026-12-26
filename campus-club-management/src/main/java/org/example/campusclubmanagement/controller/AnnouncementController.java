package org.example.campusclubmanagement.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.campusclubmanagement.common.Result;
import org.example.campusclubmanagement.dto.AnnouncementCreateDTO;
import org.example.campusclubmanagement.dto.AnnouncementUpdateDTO;
import org.example.campusclubmanagement.dto.AnnouncementVO;
import org.example.campusclubmanagement.service.AnnouncementService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 公告管理控制器
 */
@RestController
@RequestMapping("/announcements")
@RequiredArgsConstructor
public class AnnouncementController {

    private final AnnouncementService announcementService;

    /**
     * 获取置顶公告
     */
    @GetMapping("/top")
    public Result<List<AnnouncementVO>> listTop() {
        return Result.success(announcementService.listTop());
    }

    /**
     * 分页查询公告
     */
    @GetMapping
    public Result<IPage<AnnouncementVO>> pageList(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) Long clubId) {
        return Result.success(announcementService.pageList(current, size, clubId));
    }

    /**
     * 根据社团ID查询公告
     */
    @GetMapping("/club/{clubId}")
    public Result<List<AnnouncementVO>> listByClubId(@PathVariable Long clubId) {
        return Result.success(announcementService.listByClubId(clubId));
    }

    /**
     * 根据ID查询公告
     */
    @GetMapping("/{id:\\d+}")
    public Result<AnnouncementVO> getById(@PathVariable Long id) {
        return Result.success(announcementService.getById(id));
    }

    /**
     * 新增公告
     */
    @PostMapping
    public Result<Void> add(@Valid @RequestBody AnnouncementCreateDTO announcement) {
        announcementService.add(announcement);
        return Result.success();
    }

    /**
     * 更新公告（仅标题、内容、置顶）
     */
    @PutMapping
    public Result<Void> update(@Valid @RequestBody AnnouncementUpdateDTO announcement) {
        announcementService.update(announcement);
        return Result.success();
    }

    /**
     * 删除公告
     */
    @DeleteMapping("/{id:\\d+}")
    public Result<Void> delete(@PathVariable Long id) {
        announcementService.delete(id);
        return Result.success();
    }
}
