package com.rsp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rsp.entity.PointTransaction;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;

public interface PointTransactionMapper extends BaseMapper<PointTransaction> {

    @Select("select coalesce(sum(points),0) from point_transaction where user_id=#{uid} and txn_date=#{date}")
    int sumToday(@Param("uid") Long uid, @Param("date") LocalDate date);
}
