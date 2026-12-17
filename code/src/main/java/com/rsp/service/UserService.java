package com.rsp.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rsp.common.*;
import com.rsp.entity.*;
import com.rsp.mapper.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final ClassGroupMapper classGroupMapper;
    private final RoleMapper roleMapper;
    private final BCryptPasswordEncoder encoder;
    private final AuditService audit;

    public UserService(UserMapper u, UserRoleMapper ur, ClassGroupMapper cg, RoleMapper r,
                       BCryptPasswordEncoder e, AuditService a) {
        this.userMapper = u; this.userRoleMapper = ur; this.classGroupMapper = cg;
        this.roleMapper = r; this.encoder = e; this.audit = a;
    }

    public PageResult<Map<String, Object>> page(long page, long size, String keyword, Integer status, Long classId) {
        LambdaQueryWrapper<User> w = Wrappers.<User>lambdaQuery()
                .eq(status != null, User::getStatus, status)
                .eq(classId != null, User::getClassId, classId)
                .and(keyword != null && !keyword.isBlank(),
                        q -> q.like(User::getUsername, keyword).or().like(User::getNickname, keyword))
                .orderByAsc(User::getUserId);
        Page<User> p = userMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = p.getRecords().stream().map(u -> R.m(
                "userId", u.getUserId(), "username", u.getUsername(), "nickname", u.getNickname(),
                "realName", u.getRealName(), "className", className(u.getClassId()),
                "status", u.getStatus(), "lastLoginAt", u.getLastLoginAt(), "createdAt", u.getCreatedAt()
        )).collect(Collectors.toList());
        return new PageResult<>(rows, p.getTotal(), page, size);
    }

    @Transactional
    public void status(Long id, Integer status) {
        if (status == null || status < 0 || status > 2) throw new ApiException(Err.PARAM);
        if (userMapper.selectById(id) == null) throw new ApiException(Err.NOTFOUND, "用户不存在");
        if (id.equals(UserCtx.id()) && status != 0) throw new ApiException(Err.PARAM, "不能禁用自己");
        User up = new User();
        up.setUserId(id); up.setStatus(status);
        userMapper.updateById(up);
        audit.log("USER_STATUS", "user", id, null, String.valueOf(status));
    }

    @Transactional
    public void roles(Long id, List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) throw new ApiException(Err.PARAM, "至少一个角色");
        if (userMapper.selectById(id) == null) throw new ApiException(Err.NOTFOUND, "用户不存在");
        userRoleMapper.deleteByUser(id);
        for (Long rid : roleIds) {
            Role r = roleMapper.selectById(rid);
            if (r == null || r.getStatus() != 0) throw new ApiException(Err.PARAM, "角色不存在或已停用");
            userRoleMapper.add(id, rid, UserCtx.id());
        }
        audit.log("USER_ROLE", "user", id, null, roleIds.toString());
    }

    public void resetPassword(Long id, String newPassword) {
        if (userMapper.selectById(id) == null) throw new ApiException(Err.NOTFOUND, "用户不存在");
        if (newPassword == null || newPassword.length() < 8) throw new ApiException(Err.PARAM, "新密码至少 8 位");
        User up = new User();
        up.setUserId(id); up.setPasswordHash(encoder.encode(newPassword));
        userMapper.updateById(up);
        audit.log("USER_RESET_PWD", "user", id, null, null);
    }

    private String className(Long id) {
        if (id == null) return null;
        ClassGroup c = classGroupMapper.selectById(id);
        return c == null ? null : c.getClassName();
    }
}