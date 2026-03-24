package com.traffic.signal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.traffic.signal.entity.SignalDispatch;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SignalDispatchMapper extends BaseMapper<SignalDispatch> {
}
