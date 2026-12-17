package com.rsp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rsp.entity.Attempt;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

public interface AttemptMapper extends BaseMapper<Attempt> {

    @Select("select count(*) from attempt where user_id=#{uid} and level_id=#{lid} and attempt_date=#{date}")
    int countToday(@Param("uid") Long uid, @Param("lid") Long lid, @Param("date") LocalDate date);

    @Select("select coalesce(max(attempt_seq),0) from attempt where user_id=#{uid} and level_id=#{lid}")
    int maxSeq(@Param("uid") Long uid, @Param("lid") Long lid);

    @Select("select * from attempt where user_id=#{uid} order by start_time desc")
    List<Attempt> listByUser(@Param("uid") Long uid);
}
