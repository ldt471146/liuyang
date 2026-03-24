package com.traffic.transit.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.traffic.system.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@TableName("t_bus_line")
public class BusLine extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String lineNo;
    private String name;
    private String stations;
    private BigDecimal totalLength;
    private Integer status;
}
