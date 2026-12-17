// PermissionMapper.java
package com.rsp.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rsp.entity.Permission;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

public interface PermissionMapper extends BaseMapper<Permission> {
    @Select("select distinct p.perm_code from user_role ur " +
            "join role_permission rp on rp.role_id=ur.role_id " +
            "join permission p on p.permission_id=rp.permission_id where ur.user_id=#{userId}")
    List<String> permCodes(@Param("userId") Long userId);
}