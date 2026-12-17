package com.rsp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rsp.entity.RolePermission;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

public interface RolePermissionMapper extends BaseMapper<RolePermission> {

    @Insert("insert ignore into role_permission(role_id, permission_id) values(#{r}, #{p})")
    int add(@Param("r") Long roleId, @Param("p") Long permissionId);
}