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
@TableName("t_intersection")
public class Intersection extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private BigDecimal lng;
    private BigDecimal lat;
    private Integer phaseCount;
    private Integer status;
}
