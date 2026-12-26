package org.example.campusclubmanagement.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.campusclubmanagement.common.PageResult;
import org.example.campusclubmanagement.common.Result;
import org.example.campusclubmanagement.dto.ClubJoinApplicationCreateDTO;
import org.example.campusclubmanagement.dto.ClubJoinApplicationQueryDTO;
import org.example.campusclubmanagement.dto.ClubJoinApplicationReviewDTO;
import org.example.campusclubmanagement.dto.ClubJoinApplicationVO;
import org.example.campusclubmanagement.service.ClubJoinApplicationService;
import org.springframework.web.bind.annotation.*;

/**
 * 入社申请与审批控制器
 */
@RestController
@RequestMapping("/join-applications")
@RequiredArgsConstructor
public class ClubJoinApplicationController {

    private final ClubJoinApplicationService joinApplicationService;

    /**
     * 提交入社申请
     */
    @PostMapping
    public Result<Void> create(@Valid @RequestBody ClubJoinApplicationCreateDTO createDTO) {
        joinApplicationService.create(createDTO);
        return Result.success();
    }

    /**
     * 我的入社申请
     */
    @GetMapping("/my")
    public Result<PageResult<ClubJoinApplicationVO>> listMine(ClubJoinApplicationQueryDTO queryDTO) {
        return Result.success(joinApplicationService.listMine(queryDTO));
    }

    /**
     * 指定社团的入社申请（管理员或该社团社长/副社长/部长）
     */
    @GetMapping("/club/{clubId}")
    public Result<PageResult<ClubJoinApplicationVO>> listByClub(@PathVariable Long clubId,
                                                                ClubJoinApplicationQueryDTO queryDTO) {
        return Result.success(joinApplicationService.listByClub(clubId, queryDTO));
    }

    /**
     * 审批入社申请
     */
    @PutMapping("/{id}/review")
    public Result<Void> review(@PathVariable Long id,
                               @Valid @RequestBody ClubJoinApplicationReviewDTO reviewDTO) {
        joinApplicationService.review(id, reviewDTO);
        return Result.success();
    }
}
