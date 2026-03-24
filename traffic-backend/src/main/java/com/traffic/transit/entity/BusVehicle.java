package com.traffic.transit.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.traffic.system.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName("t_bus_vehicle")
public class BusVehicle extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String plateNo;
    private Long lineId;
    private String status;
    private BigDecimal lng;
    private BigDecimal lat;
    private BigDecimal speed;
    private LocalDateTime lastReportTime;
}
