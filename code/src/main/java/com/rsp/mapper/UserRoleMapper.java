// UserRoleMapper.java
package com.rsp.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rsp.entity.UserRole;
import org.apache.ibatis.annotations.*;
import java.util.List;

public interface UserRoleMapper extends BaseMapper<UserRole> {
    @Select("select r.role_code from user_role ur join role r on r.role_id=ur.role_id where ur.user_id=#{userId}")
    List<String> roleCodes(@Param("userId") Long userId);

    @Delete("delete from user_role where user_id=#{userId}")
    int deleteByUser(@Param("userId") Long userId);

    @Insert("insert into user_role(user_id,role_id,granted_by) values(#{userId},#{roleId},#{by})")
    int add(@Param("userId") Long userId, @Param("roleId") Long roleId, @Param("by") Long by);

    @Insert("insert ignore into user_role(user_id,role_id,granted_by) values(#{userId},#{roleId},#{by})")
    int addIgnore(@Param("userId") Long userId, @Param("roleId") Long roleId, @Param("by") Long by);
}