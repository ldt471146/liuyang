package com.traffic.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.traffic.system.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    @Select("select * from sys_user where username = #{username} limit 1")
    SysUser findByUsername(String username);
}
