package com.rsp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rsp.entity.UserBadge;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface UserBadgeMapper extends BaseMapper<UserBadge> {

    @Select("select count(*) from user_badge where user_id=#{uid} and badge_id=#{bid}")
    int exists(@Param("uid") Long uid, @Param("bid") Long bid);
}
