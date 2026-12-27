package org.example.campusclubmanagement.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import org.example.campusclubmanagement.common.PageResult;
import org.example.campusclubmanagement.dto.DynamicCommentCreateDTO;
import org.example.campusclubmanagement.dto.DynamicCommentVO;
import org.example.campusclubmanagement.dto.DynamicCreateDTO;
import org.example.campusclubmanagement.dto.DynamicLikeVO;
import org.example.campusclubmanagement.dto.DynamicUpdateDTO;
import org.example.campusclubmanagement.dto.DynamicVO;

/**
 * 动态服务接口
 */
public interface DynamicService {

    IPage<DynamicVO> pageList(Long current, Long size, Long clubId);

    DynamicVO getById(Long id);

    void add(DynamicCreateDTO dynamic);

    void update(DynamicUpdateDTO dynamic);

    void delete(Long id);

    DynamicLikeVO toggleLike(Long id);

    PageResult<DynamicCommentVO> listComments(Long dynamicId, Long current, Long size);

    void addComment(Long dynamicId, DynamicCommentCreateDTO dto);

    void deleteComment(Long commentId);
}
