package com.traffic.signal.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.traffic.system.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("t_signal_dispatch")
public class SignalDispatch extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long intersectionId;
    private Long oldPlanId;
    private Long newPlanId;
    private Integer suggestedCycle;
    private String reason;
}
