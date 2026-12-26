package org.example.campusclubmanagement.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import org.example.campusclubmanagement.dto.AnnouncementCreateDTO;
import org.example.campusclubmanagement.dto.AnnouncementUpdateDTO;
import org.example.campusclubmanagement.dto.AnnouncementVO;

import java.util.List;

/**
 * 公告服务接口
 */
public interface AnnouncementService {

    List<AnnouncementVO> listTop();

    List<AnnouncementVO> listByClubId(Long clubId);

    IPage<AnnouncementVO> pageList(Long current, Long size, Long clubId);

    AnnouncementVO getById(Long id);

    void add(AnnouncementCreateDTO announcement);

    void update(AnnouncementUpdateDTO announcement);

    void delete(Long id);
}
