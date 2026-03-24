package com.traffic.signal.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.traffic.system.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@TableName("t_road_segment")
public class RoadSegment extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private Long startId;
    private Long endId;
    private BigDecimal length;
    private Integer lanes;
}
