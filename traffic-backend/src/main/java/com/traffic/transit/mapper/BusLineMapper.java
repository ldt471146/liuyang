package com.traffic.transit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.traffic.transit.entity.BusLine;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BusLineMapper extends BaseMapper<BusLine> {
}
