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
@TableName("t_signal_plan")
public class SignalPlan extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long intersectionId;
    private String planType;
    private String phaseConfig;
    private Integer cycleLength;
    private BigDecimal greenRatio;
    private Integer isActive;
}
