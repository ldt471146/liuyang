package com.traffic.transit.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.traffic.system.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("t_bus_dispatch")
public class BusDispatch extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long lineId;
    private String action;
    private String detail;
}
