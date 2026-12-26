package org.example.campusclubmanagement.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.example.campusclubmanagement.dto.ChangePasswordDTO;
import org.example.campusclubmanagement.dto.LoginDTO;
import org.example.campusclubmanagement.dto.LoginVO;
import org.example.campusclubmanagement.dto.RegisterDTO;
import org.example.campusclubmanagement.dto.UserVO;
import org.example.campusclubmanagement.entity.User;
import org.example.campusclubmanagement.entity.UserRole;
import org.example.campusclubmanagement.exception.BusinessException;
import org.example.campusclubmanagement.mapper.ClubMemberMapper;
import org.example.campusclubmanagement.mapper.UserMapper;
import org.example.campusclubmanagement.mapper.UserRoleMapper;
import org.example.campusclubmanagement.service.AuthService;
import org.example.campusclubmanagement.util.JwtUtil;
import org.example.campusclubmanagement.util.UserContext;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * 认证服务实现
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final BCryptPasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();

    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final ClubMemberMapper clubMemberMapper;
    private final JwtUtil jwtUtil;

    @Override
    public LoginVO login(LoginDTO loginDTO) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, loginDTO.getUsername()));

        if (user == null) {
            throw new BusinessException("用户名或密码错误");
        }

        if (user.getStatus() == 0) {
            throw new BusinessException("账号已被禁用");
        }

        // 只允许 BCrypt 密码，历史 MD5 等旧格式不再兼容
        String rawPassword = loginDTO.getPassword();
        String storedPassword = user.getPassword();
        if (storedPassword == null || !storedPassword.startsWith("$2")) {
            throw new BusinessException("密码格式不支持，请联系管理员重置密码");
        }
        if (!PASSWORD_ENCODER.matches(rawPassword, storedPassword)) {
            throw new BusinessException("用户名或密码错误");
        }

        // 更新最后登录时间和在线活动时间
        LocalDateTime now = LocalDateTime.now();
        user.setLastLoginTime(now);
        user.setLastActiveTime(now);
        userMapper.updateById(user);

        // 生成Token，携带当前 tokenVersion
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getTokenVersion());

        LoginVO loginVO = new LoginVO();
        loginVO.setToken(token);
        loginVO.setUserId(user.getId());
        loginVO.setUsername(user.getUsername());
        loginVO.setNickname(user.getNickname() != null ? user.getNickname() : user.getRealName());
        loginVO.setAvatar(user.getAvatar());

        return loginVO;
    }

    @Override
    @Transactional
    public void register(RegisterDTO registerDTO) {
        // 检查用户名是否已存在
        Long count = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, registerDTO.getUsername()));
        if (count > 0) {
            throw new BusinessException("学号/用户名已被注册");
        }

        User user = new User();
        BeanUtils.copyProperties(registerDTO, user);
        user.setPassword(PASSWORD_ENCODER.encode(registerDTO.getPassword()));
        user.setNickname(registerDTO.getRealName());
        user.setStatus(1);
        user.setGender(0);

        userMapper.insert(user);

        // 注册后默认分配学生角色（role_id=7）
        UserRole userRole = new UserRole();
        userRole.setUserId(user.getId());
        userRole.setRoleId(7L);
        userRoleMapper.insert(userRole);
    }

    @Override
    public void heartbeat() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "未登录");
        }
        int updated = userMapper.update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .eq(User::getStatus, 1)
                .set(User::getLastActiveTime, LocalDateTime.now()));
        if (updated == 0) {
            throw new BusinessException(403, "账号不存在或已被禁用");
        }
    }

    @Override
    public void logout() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "未登录");
        }
        userMapper.update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .set(User::getLastActiveTime, null)
                .setSql("token_version = token_version + 1"));
    }

    @Override
    public void changePassword(ChangePasswordDTO changePasswordDTO) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "未登录");
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        String storedPassword = user.getPassword();
        if (storedPassword == null || !storedPassword.startsWith("$2")) {
            throw new BusinessException("密码格式不支持，请联系管理员重置密码");
        }
        if (!PASSWORD_ENCODER.matches(changePasswordDTO.getOldPassword(), storedPassword)) {
            throw new BusinessException("原密码不正确");
        }
        if (PASSWORD_ENCODER.matches(changePasswordDTO.getNewPassword(), storedPassword)) {
            throw new BusinessException("新密码不能与原密码相同");
        }
        // 更新密码并递增版本号，使已签发的Token全部失效
        userMapper.update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .set(User::getPassword, PASSWORD_ENCODER.encode(changePasswordDTO.getNewPassword()))
                .setSql("token_version = token_version + 1"));
    }

    @Override
    public UserVO getCurrentUser() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "未登录");
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);

        // 获取角色
        List<String> roles = userRoleMapper.findRoleCodesByUserId(userId);
        userVO.setRoles(roles != null ? roles : Collections.emptyList());
        userVO.setClubs(clubMemberMapper.selectCurrentClubs(userId));

        return userVO;
    }
}
