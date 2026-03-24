package com.traffic.signal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.traffic.signal.entity.SignalPlan;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SignalPlanMapper extends BaseMapper<SignalPlan> {
}
