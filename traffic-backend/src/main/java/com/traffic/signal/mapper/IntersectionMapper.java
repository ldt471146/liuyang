package com.traffic.signal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.traffic.signal.entity.Intersection;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface IntersectionMapper extends BaseMapper<Intersection> {
}
