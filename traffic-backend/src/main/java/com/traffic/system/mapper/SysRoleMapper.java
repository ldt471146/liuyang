package com.traffic.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.traffic.system.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

    @Select("select * from sys_role where code = #{code} limit 1")
    SysRole findByCode(String code);
}
