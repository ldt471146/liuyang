package com.traffic.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.traffic.common.api.PageQuery;
import com.traffic.common.api.PageResponse;
import com.traffic.common.util.IpUtils;
import com.traffic.common.util.SecurityUtils;
import com.traffic.system.entity.SysLog;
import com.traffic.system.entity.SysUser;
import com.traffic.system.mapper.SysLogMapper;
import com.traffic.system.mapper.SysUserMapper;
import com.traffic.system.vo.SysLogPageItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysLogService {

    private final SysLogMapper sysLogMapper;
    private final SysUserMapper sysUserMapper;

    public void record(Long userId, String action, String ip) {
        SysLog log = new SysLog();
        log.setUserId(userId);
        log.setAction(action);
        log.setIp(ip);
        sysLogMapper.insert(log);
    }

    public void recordCurrent(String action) {
        Long userId = null;
        try {
            userId = SecurityUtils.getCurrentUserId();
        } catch (Exception ignored) {
        }
        String ip = null;
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            ip = IpUtils.resolveIp(attributes.getRequest());
        }
        record(userId, action, ip);
    }

    public java.util.List<SysLog> latest(int limit) {
        return sysLogMapper.selectList(new LambdaQueryWrapper<SysLog>()
                .orderByDesc(SysLog::getCreatedAt)
                .last("limit " + limit));
    }

    public PageResponse<SysLogPageItem> page(PageQuery query) {
        LambdaQueryWrapper<SysLog> wrapper = new LambdaQueryWrapper<>();
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            wrapper.like(SysLog::getAction, query.getKeyword());
        }
        wrapper.orderByDesc(SysLog::getCreatedAt);
        Page<SysLog> page = sysLogMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        java.util.List<Long> userIds = page.getRecords().stream()
                .map(SysLog::getUserId)
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList();
        Map<Long, String> usernameMap = userIds.isEmpty()
                ? Map.of()
                : sysUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, SysUser::getUsername));
        java.util.List<SysLogPageItem> records = page.getRecords().stream().map(log -> {
            SysLogPageItem item = new SysLogPageItem();
            item.setId(log.getId());
            item.setUserId(log.getUserId());
            item.setUsername(usernameMap.getOrDefault(log.getUserId(), "system"));
            item.setAction(log.getAction());
            item.setIp(log.getIp());
            item.setCreatedAt(log.getCreatedAt());
            return item;
        }).toList();
        return PageResponse.of(page, records);
    }
}
