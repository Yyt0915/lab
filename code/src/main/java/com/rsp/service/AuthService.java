package com.rsp.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.rsp.common.*;
import com.rsp.entity.*;
import com.rsp.mapper.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
public class AuthService {

    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final PermissionMapper permissionMapper;
    private final ClassGroupMapper classGroupMapper;
    private final BCryptPasswordEncoder encoder;
    private final JwtUtil jwt;

    public AuthService(UserMapper userMapper,
                       UserRoleMapper userRoleMapper,
                       PermissionMapper permissionMapper,
                       ClassGroupMapper classGroupMapper,
                       BCryptPasswordEncoder encoder,
                       JwtUtil jwt) {
        this.userMapper = userMapper;
        this.userRoleMapper = userRoleMapper;
        this.permissionMapper = permissionMapper;
        this.classGroupMapper = classGroupMapper;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @Transactional
    public Object register(String username, String password, String nickname, Long classId) {
        if (username == null || username.length() < 4 || username.length() > 50) {
            throw new ApiException(Err.PARAM, "用户名 4—50 位");
        }
        if (password == null || password.length() < 8 || password.length() > 20
                || !password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            throw new ApiException(Err.PARAM, "密码 8—20 位且含字母与数字");
        }
        if (userMapper.selectCount(Wrappers.<User>lambdaQuery().eq(User::getUsername, username)) > 0) {
            throw new ApiException(Err.PARAM, "用户名已存在");
        }

        User u = new User();
        u.setUsername(username);
        u.setPasswordHash(encoder.encode(password));
        u.setNickname(nickname == null || nickname.isBlank() ? username : nickname);
        u.setClassId(classId);
        u.setStatus(0);
        u.setLoginFailCount(0);
        userMapper.insert(u);

        userRoleMapper.add(u.getUserId(), 2L, u.getUserId());

        return R.m("userId", u.getUserId(),
                "username", u.getUsername(),
                "nickname", u.getNickname(),
                "roleCodes", userRoleMapper.roleCodes(u.getUserId()));
    }

    public Object login(String username, String password) {
        User u = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, username));
        if (u == null) {
            throw new ApiException(Err.UNAUTH, "账号或密码错误");
        }
        if (u.getStatus() == null || u.getStatus() != 0) {
            throw new ApiException(Err.DISABLED);
        }
        if (u.getLockUntil() != null && u.getLockUntil().isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            throw new ApiException(Err.TOOMANY, "账号已锁定，请 15 分钟后再试");
        }
        if (!encoder.matches(password, u.getPasswordHash())) {
            int fail = (u.getLoginFailCount() == null ? 0 : u.getLoginFailCount()) + 1;
            User upd = new User();
            upd.setUserId(u.getUserId());
            upd.setLoginFailCount(fail);
            if (fail >= 5) {
                upd.setLockUntil(LocalDateTime.now(ZoneOffset.UTC).plusMinutes(15));
            }
            userMapper.updateById(upd);
            throw new ApiException(Err.UNAUTH, "账号或密码错误");
        }

        User upd = new User();
        upd.setUserId(u.getUserId());
        upd.setLoginFailCount(0);
        upd.setLockUntil(null);
        upd.setLastLoginAt(LocalDateTime.now(ZoneOffset.UTC));
        userMapper.updateById(upd);

        return R.m("token", jwt.create(u.getUserId()),
                "tokenType", "Bearer",
                "expiresIn", jwt.ttl(),
                "user", R.m(
                        "userId", u.getUserId(),
                        "username", u.getUsername(),
                        "nickname", u.getNickname(),
                        "avatarUrl", null,
                        "classId", u.getClassId(),
                        "className", className(u.getClassId()),
                        "roleCodes", userRoleMapper.roleCodes(u.getUserId()),
                        "permissions", permissionMapper.permCodes(u.getUserId())
                ));
    }

    public void logout(String token) {
        JwtFilter.BLACK.put(token, System.currentTimeMillis() + jwt.ttl() * 1000);
    }

    public Object me() {
        User u = userMapper.selectById(UserCtx.id());
        if (u == null) {
            throw new ApiException(Err.UNAUTH, "用户不存在");
        }
        return R.m("userId", u.getUserId(),
                "username", u.getUsername(),
                "nickname", u.getNickname(),
                "avatarAssetId", u.getAvatarAssetId(),
                "classId", u.getClassId(),
                "roleCodes", userRoleMapper.roleCodes(u.getUserId()),
                "permissions", permissionMapper.permCodes(u.getUserId()));
    }

    public void profile(String nickname) {
        if (nickname == null || nickname.isBlank()) {
            throw new ApiException(Err.PARAM, "昵称不能为空");
        }
        String n = nickname.trim();
        if (n.length() > 30) {
            throw new ApiException(Err.PARAM, "昵称不超过 30 字");
        }
        User u = new User();
        u.setUserId(UserCtx.id());
        u.setNickname(n);
        userMapper.updateById(u);
    }

    public void changePassword(String oldPassword, String newPassword) {
        User u = userMapper.selectById(UserCtx.id());
        if (u == null) {
            throw new ApiException(Err.UNAUTH, "用户不存在");
        }
        if (oldPassword == null || !encoder.matches(oldPassword, u.getPasswordHash())) {
            throw new ApiException(Err.PARAM, "原密码错误");
        }
        if (newPassword == null || newPassword.length() < 8 || newPassword.length() > 20) {
            throw new ApiException(Err.PARAM, "新密码 8—20 位");
        }
        User upd = new User();
        upd.setUserId(u.getUserId());
        upd.setPasswordHash(encoder.encode(newPassword));
        userMapper.updateById(upd);
    }

    private String className(Long classId) {
        if (classId == null) {
            return null;
        }
        ClassGroup c = classGroupMapper.selectById(classId);
        return c == null ? null : c.getClassName();
    }
}