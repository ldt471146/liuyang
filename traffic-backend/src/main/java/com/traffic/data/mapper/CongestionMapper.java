package com.traffic.data.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.traffic.data.entity.Congestion;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CongestionMapper extends BaseMapper<Congestion> {
}
