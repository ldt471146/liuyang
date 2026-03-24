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
@TableName("t_traffic_flow")
public class TrafficFlow extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long intersectionId;
    private String direction;
    private Integer volume;
    private BigDecimal speed;
    private BigDecimal occupancy;
    private LocalDateTime timestamp;
}
