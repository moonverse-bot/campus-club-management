package org.example.campusclubmanagement.service;

import org.example.campusclubmanagement.dto.ClubMemberCreateDTO;
import org.example.campusclubmanagement.dto.ClubMemberUpdateDTO;
import org.example.campusclubmanagement.dto.ClubMemberVO;
import org.example.campusclubmanagement.dto.MemberLookupVO;
import org.example.campusclubmanagement.entity.ClubMember;

import java.util.List;

/**
 * 社团成员服务接口
 */
public interface ClubMemberService {

    List<ClubMemberVO> listByClubId(Long clubId);

    List<ClubMember> listByUserId(Long userId);

    MemberLookupVO lookupUser(Long clubId, String username);

    ClubMember getById(Long id);

    ClubMember getByClubAndUser(Long clubId, Long userId);

    void add(ClubMemberCreateDTO member);

    void update(ClubMemberUpdateDTO member);

    void delete(Long id);

    void quitClub(Long clubId, Long userId);
}
