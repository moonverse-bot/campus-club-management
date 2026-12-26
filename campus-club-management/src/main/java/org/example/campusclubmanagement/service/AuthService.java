package org.example.campusclubmanagement.service;

import org.example.campusclubmanagement.dto.ChangePasswordDTO;
import org.example.campusclubmanagement.dto.LoginDTO;
import org.example.campusclubmanagement.dto.LoginVO;
import org.example.campusclubmanagement.dto.RegisterDTO;
import org.example.campusclubmanagement.dto.UserVO;

/**
 * 认证服务接口
 */
public interface AuthService {

    LoginVO login(LoginDTO loginDTO);

    void register(RegisterDTO registerDTO);

    UserVO getCurrentUser();

    /** 修改当前登录用户的密码，成功后旧Token失效 */
    void changePassword(ChangePasswordDTO changePasswordDTO);

    void heartbeat();

    void logout();
}
