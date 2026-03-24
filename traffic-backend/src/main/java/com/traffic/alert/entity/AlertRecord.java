package com.traffic.alert.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.traffic.system.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@TableName("t_alert_record")
public class AlertRecord extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long ruleId;
    private String level;
    private String content;
    private String location;
    private String status;
    private LocalDateTime handledAt;
}
