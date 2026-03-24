package com.traffic.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.traffic.common.api.PageQuery;
import com.traffic.common.api.PageResponse;
import com.traffic.common.exception.BusinessException;
import com.traffic.system.dto.ConfigUpsertRequest;
import com.traffic.system.entity.SysConfig;
import com.traffic.system.mapper.SysConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class SysConfigService {

    private final SysConfigMapper sysConfigMapper;
    private final SysLogService sysLogService;

    public PageResponse<SysConfig> page(PageQuery query) {
        LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.and(w -> w.like(SysConfig::getConfigKey, query.getKeyword())
                    .or()
                    .like(SysConfig::getConfigName, query.getKeyword())
                    .or()
                    .like(SysConfig::getCategory, query.getKeyword()));
        }
        wrapper.orderByAsc(SysConfig::getCategory)
                .orderByAsc(SysConfig::getConfigKey);
        Page<SysConfig> page = sysConfigMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        return PageResponse.of(page, page.getRecords());
    }

    public SysConfig requireById(Long id) {
        SysConfig config = sysConfigMapper.selectById(id);
        if (config == null) {
            throw new BusinessException("系统参数不存在");
        }
        return config;
    }

    @Transactional
    public void create(ConfigUpsertRequest request) {
        ensureKeyUnique(request.getConfigKey(), null);
        SysConfig config = new SysConfig();
        BeanUtils.copyProperties(request, config);
        sysConfigMapper.insert(config);
        sysLogService.recordCurrent("新增系统参数：" + request.getConfigName());
    }

    @Transactional
    public void update(Long id, ConfigUpsertRequest request) {
        SysConfig config = requireById(id);
        ensureKeyUnique(request.getConfigKey(), id);
        BeanUtils.copyProperties(request, config);
        config.setId(id);
        sysConfigMapper.updateById(config);
        sysLogService.recordCurrent("更新系统参数：" + request.getConfigName());
    }

    @Transactional
    public void delete(Long id) {
        SysConfig config = requireById(id);
        sysConfigMapper.deleteById(id);
        sysLogService.recordCurrent("删除系统参数：" + config.getConfigName());
    }

    private void ensureKeyUnique(String configKey, Long excludeId) {
        SysConfig existing = sysConfigMapper.selectOne(new LambdaQueryWrapper<SysConfig>()
                .eq(SysConfig::getConfigKey, configKey)
                .last("limit 1"));
        if (existing != null && !existing.getId().equals(excludeId)) {
            throw new BusinessException("参数 Key 已存在");
        }
    }
}
