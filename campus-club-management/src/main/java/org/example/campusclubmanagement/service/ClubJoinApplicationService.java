package org.example.campusclubmanagement.service;

import org.example.campusclubmanagement.common.PageResult;
import org.example.campusclubmanagement.dto.ClubJoinApplicationCreateDTO;
import org.example.campusclubmanagement.dto.ClubJoinApplicationQueryDTO;
import org.example.campusclubmanagement.dto.ClubJoinApplicationReviewDTO;
import org.example.campusclubmanagement.dto.ClubJoinApplicationVO;

/**
 * 入社申请服务接口
 */
public interface ClubJoinApplicationService {

    void create(ClubJoinApplicationCreateDTO createDTO);

    PageResult<ClubJoinApplicationVO> listMine(ClubJoinApplicationQueryDTO queryDTO);

    PageResult<ClubJoinApplicationVO> listByClub(Long clubId, ClubJoinApplicationQueryDTO queryDTO);

    void review(Long id, ClubJoinApplicationReviewDTO reviewDTO);
}
