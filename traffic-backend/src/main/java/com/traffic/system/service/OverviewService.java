package com.traffic.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.traffic.system.entity.SysLog;
import com.traffic.system.entity.SysMenu;
import com.traffic.system.entity.SysRole;
import com.traffic.system.entity.SysUser;
import com.traffic.system.mapper.SysMenuMapper;
import com.traffic.system.mapper.SysRoleMapper;
import com.traffic.system.mapper.SysUserMapper;
import com.traffic.system.vo.DashboardOverviewVo;
import com.traffic.system.vo.RecentLogVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OverviewService {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysMenuMapper sysMenuMapper;
    private final SysLogService sysLogService;

    public DashboardOverviewVo overview() {
        DashboardOverviewVo vo = new DashboardOverviewVo();
        vo.setUserCount(sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()));
        vo.setRoleCount(sysRoleMapper.selectCount(new LambdaQueryWrapper<SysRole>()));
        vo.setMenuCount(sysMenuMapper.selectCount(new LambdaQueryWrapper<SysMenu>()));
        var logs = sysLogService.latest(8);
        if (logs.isEmpty()) {
            vo.setRecentLogs(Collections.emptyList());
            return vo;
        }
        Map<Long, String> userMap = sysUserMapper.selectBatchIds(logs.stream().map(SysLog::getUserId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(SysUser::getId, SysUser::getNickname, (left, right) -> left));
        vo.setRecentLogs(logs.stream().map(log -> {
            RecentLogVo item = new RecentLogVo();
            item.setId(log.getId());
            item.setAction(log.getAction());
            item.setOperator(userMap.getOrDefault(log.getUserId(), "系统"));
            item.setIp(log.getIp());
            item.setCreatedAt(log.getCreatedAt());
            return item;
        }).toList());
        return vo;
    }
}
