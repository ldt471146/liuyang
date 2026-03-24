package com.traffic.alert.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.traffic.alert.dto.AlertHandleRequest;
import com.traffic.alert.dto.AlertRuleUpsertRequest;
import com.traffic.alert.entity.AlertRecord;
import com.traffic.alert.entity.AlertRule;
import com.traffic.alert.mapper.AlertRecordMapper;
import com.traffic.alert.mapper.AlertRuleMapper;
import com.traffic.common.api.PageQuery;
import com.traffic.common.api.PageResponse;
import com.traffic.common.exception.BusinessException;
import com.traffic.data.entity.TrafficFlow;
import com.traffic.signal.entity.Intersection;
import com.traffic.system.service.SysLogService;
import com.traffic.websocket.RealtimePushService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AlertService {

    private final AlertRuleMapper alertRuleMapper;
    private final AlertRecordMapper alertRecordMapper;
    private final ObjectMapper objectMapper;
    private final RealtimePushService realtimePushService;
    private final SysLogService sysLogService;

    public PageResponse<AlertRule> pageRules(PageQuery query) {
        LambdaQueryWrapper<AlertRule> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.and(w -> w.like(AlertRule::getName, query.getKeyword())
                    .or()
                    .like(AlertRule::getType, query.getKeyword()));
        }
        wrapper.orderByDesc(AlertRule::getCreatedAt);
        Page<AlertRule> page = alertRuleMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        return PageResponse.of(page, page.getRecords());
    }

    public PageResponse<AlertRecord> pageRecords(PageQuery query) {
        LambdaQueryWrapper<AlertRecord> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.and(w -> w.like(AlertRecord::getContent, query.getKeyword())
                    .or()
                    .like(AlertRecord::getLocation, query.getKeyword()));
        }
        wrapper.orderByDesc(AlertRecord::getCreatedAt);
        Page<AlertRecord> page = alertRecordMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        return PageResponse.of(page, page.getRecords());
    }

    public List<AlertRecord> latestActive(int limit) {
        return alertRecordMapper.selectList(new LambdaQueryWrapper<AlertRecord>()
                .eq(AlertRecord::getStatus, "PENDING")
                .orderByDesc(AlertRecord::getCreatedAt)
                .last("limit " + limit));
    }

    @Transactional
    public void createRule(AlertRuleUpsertRequest request) {
        AlertRule rule = new AlertRule();
        BeanUtils.copyProperties(request, rule);
        alertRuleMapper.insert(rule);
        sysLogService.recordCurrent("新增预警规则：" + request.getName());
    }

    @Transactional
    public void updateRule(Long id, AlertRuleUpsertRequest request) {
        AlertRule rule = requireRule(id);
        BeanUtils.copyProperties(request, rule);
        rule.setId(id);
        alertRuleMapper.updateById(rule);
        sysLogService.recordCurrent("更新预警规则：" + request.getName());
    }

    @Transactional
    public void deleteRule(Long id) {
        AlertRule rule = requireRule(id);
        alertRuleMapper.deleteById(id);
        sysLogService.recordCurrent("删除预警规则：" + rule.getName());
    }

    @Transactional
    public void handleRecord(Long id, AlertHandleRequest request) {
        AlertRecord record = requireRecord(id);
        record.setStatus(request.getStatus());
        record.setHandledAt(LocalDateTime.now());
        alertRecordMapper.updateById(record);
        sysLogService.recordCurrent("处置预警记录 ID：" + id);
    }

    @Transactional
    public void evaluateTrafficFlow(TrafficFlow flow, Intersection intersection) {
        List<AlertRule> rules = alertRuleMapper.selectList(new LambdaQueryWrapper<AlertRule>()
                .eq(AlertRule::getEnabled, 1));
        for (AlertRule rule : rules) {
            BigDecimal threshold = extractThreshold(rule.getConditionJson(), BigDecimal.valueOf(30));
            boolean triggered;
            switch (rule.getType()) {
                case "LOW_SPEED":
                    triggered = flow.getSpeed().compareTo(threshold) < 0;
                    break;
                case "HIGH_OCCUPANCY":
                    triggered = flow.getOccupancy().compareTo(threshold) > 0;
                    break;
                case "HIGH_VOLUME":
                    triggered = BigDecimal.valueOf(flow.getVolume()).compareTo(threshold) > 0;
                    break;
                default:
                    triggered = false;
                    break;
            }
            if (triggered) {
                createRecord(rule, intersection.getName() + " " + rule.getName(), intersection.getName());
            }
        }
    }

    @Transactional
    public AlertRecord createRecord(AlertRule rule, String content, String location) {
        AlertRecord existing = alertRecordMapper.selectOne(new LambdaQueryWrapper<AlertRecord>()
                .eq(AlertRecord::getContent, content)
                .eq(AlertRecord::getStatus, "PENDING")
                .orderByDesc(AlertRecord::getCreatedAt)
                .last("limit 1"));
        if (existing != null && existing.getCreatedAt() != null
                && existing.getCreatedAt().isAfter(LocalDateTime.now().minusMinutes(5))) {
            return existing;
        }
        AlertRecord record = new AlertRecord();
        record.setRuleId(rule.getId());
        record.setLevel(rule.getLevel());
        record.setContent(content);
        record.setLocation(location);
        record.setStatus("PENDING");
        alertRecordMapper.insert(record);
        realtimePushService.pushAlert(record);
        return record;
    }

    private BigDecimal extractThreshold(String conditionJson, BigDecimal defaultValue) {
        if (!StringUtils.hasText(conditionJson)) {
            return defaultValue;
        }
        try {
            JsonNode node = objectMapper.readTree(conditionJson).path("threshold");
            if (node.isMissingNode()) {
                return defaultValue;
            }
            return node.decimalValue();
        } catch (Exception ignored) {
            return defaultValue;
        }
    }

    private AlertRule requireRule(Long id) {
        AlertRule rule = alertRuleMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException("预警规则不存在");
        }
        return rule;
    }

    private AlertRecord requireRecord(Long id) {
        AlertRecord record = alertRecordMapper.selectById(id);
        if (record == null) {
            throw new BusinessException("预警记录不存在");
        }
        return record;
    }
}
