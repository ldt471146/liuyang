package com.traffic.data.entity;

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
@TableName("t_vehicle_gps")
public class VehicleGps extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long vehicleId;
    private BigDecimal lng;
    private BigDecimal lat;
    private BigDecimal speed;
    private BigDecimal heading;
    private LocalDateTime timestamp;
}
