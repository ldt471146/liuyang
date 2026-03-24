package com.traffic.transit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.traffic.common.api.PageQuery;
import com.traffic.common.api.PageResponse;
import com.traffic.common.exception.BusinessException;
import com.traffic.monitor.vo.BusVehicleRealtimeVo;
import com.traffic.monitor.vo.CongestionVo;
import com.traffic.transit.dto.BusLineUpsertRequest;
import com.traffic.transit.dto.BusVehicleUpsertRequest;
import com.traffic.transit.entity.BusDispatch;
import com.traffic.transit.entity.BusLine;
import com.traffic.transit.entity.BusVehicle;
import com.traffic.transit.mapper.BusDispatchMapper;
import com.traffic.transit.mapper.BusLineMapper;
import com.traffic.transit.mapper.BusVehicleMapper;
import com.traffic.system.service.SysLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TransitService {

    private final BusLineMapper busLineMapper;
    private final BusVehicleMapper busVehicleMapper;
    private final BusDispatchMapper busDispatchMapper;
    private final SysLogService sysLogService;

    public PageResponse<BusLine> pageLines(PageQuery query) {
        LambdaQueryWrapper<BusLine> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.and(w -> w.like(BusLine::getName, query.getKeyword())
                    .or()
                    .like(BusLine::getLineNo, query.getKeyword()));
        }
        wrapper.orderByAsc(BusLine::getId);
        Page<BusLine> page = busLineMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        return PageResponse.of(page, page.getRecords());
    }

    public PageResponse<BusVehicle> pageVehicles(PageQuery query) {
        LambdaQueryWrapper<BusVehicle> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like(BusVehicle::getPlateNo, query.getKeyword());
        }
        wrapper.orderByAsc(BusVehicle::getId);
        Page<BusVehicle> page = busVehicleMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        return PageResponse.of(page, page.getRecords());
    }

    public List<BusLine> listLines() {
        return busLineMapper.selectList(new LambdaQueryWrapper<BusLine>().orderByAsc(BusLine::getId));
    }

    public List<BusVehicleRealtimeVo> listRealtimeVehicles() {
        Map<Long, String> lineMap = listLines().stream()
                .collect(Collectors.toMap(BusLine::getId, BusLine::getName));
        return busVehicleMapper.selectList(new LambdaQueryWrapper<BusVehicle>().orderByAsc(BusVehicle::getId))
                .stream()
                .map(vehicle -> {
                    BusVehicleRealtimeVo item = new BusVehicleRealtimeVo();
                    item.setId(vehicle.getId());
                    item.setPlateNo(vehicle.getPlateNo());
                    item.setLineId(vehicle.getLineId());
                    item.setLineName(lineMap.getOrDefault(vehicle.getLineId(), "-"));
                    item.setStatus(vehicle.getStatus());
                    item.setLng(vehicle.getLng());
                    item.setLat(vehicle.getLat());
                    item.setSpeed(vehicle.getSpeed());
                    return item;
                })
                .toList();
    }

    public List<BusDispatch> latestDispatches(int limit) {
        return busDispatchMapper.selectList(new LambdaQueryWrapper<BusDispatch>()
                .orderByDesc(BusDispatch::getCreatedAt)
                .last("limit " + limit));
    }

    @Transactional
    public void createLine(BusLineUpsertRequest request) {
        BusLine line = new BusLine();
        BeanUtils.copyProperties(request, line);
        busLineMapper.insert(line);
        sysLogService.recordCurrent("新增公交线路：" + request.getName());
    }

    @Transactional
    public void updateLine(Long id, BusLineUpsertRequest request) {
        BusLine line = requireLine(id);
        BeanUtils.copyProperties(request, line);
        line.setId(id);
        busLineMapper.updateById(line);
        sysLogService.recordCurrent("更新公交线路：" + request.getName());
    }

    @Transactional
    public void deleteLine(Long id) {
        BusLine line = requireLine(id);
        busLineMapper.deleteById(id);
        sysLogService.recordCurrent("删除公交线路：" + line.getName());
    }

    @Transactional
    public void createVehicle(BusVehicleUpsertRequest request) {
        requireLine(request.getLineId());
        BusVehicle vehicle = new BusVehicle();
        BeanUtils.copyProperties(request, vehicle);
        busVehicleMapper.insert(vehicle);
        sysLogService.recordCurrent("新增公交车辆：" + request.getPlateNo());
    }

    @Transactional
    public void updateVehicle(Long id, BusVehicleUpsertRequest request) {
        requireLine(request.getLineId());
        BusVehicle vehicle = requireVehicle(id);
        BeanUtils.copyProperties(request, vehicle);
        vehicle.setId(id);
        busVehicleMapper.updateById(vehicle);
        sysLogService.recordCurrent("更新公交车辆：" + request.getPlateNo());
    }

    @Transactional
    public void deleteVehicle(Long id) {
        BusVehicle vehicle = requireVehicle(id);
        busVehicleMapper.deleteById(id);
        sysLogService.recordCurrent("删除公交车辆：" + vehicle.getPlateNo());
    }

    @Transactional
    public void applyDispatchSuggestions(List<CongestionVo> congestions) {
        BigDecimal highestIndex = congestions.stream()
                .map(CongestionVo::getIndexValue)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
        String action = highestIndex.compareTo(BigDecimal.valueOf(12)) > 0 ? "加密发车" : "维持班次";
        String detail = highestIndex.compareTo(BigDecimal.valueOf(12)) > 0
                ? "检测到拥堵路段指数偏高，建议压缩发车间隔"
                : "线路运行平稳，维持当前班次";

        for (BusLine line : listLines()) {
            BusDispatch latest = busDispatchMapper.selectOne(new LambdaQueryWrapper<BusDispatch>()
                    .eq(BusDispatch::getLineId, line.getId())
                    .orderByDesc(BusDispatch::getCreatedAt)
                    .last("limit 1"));
            if (latest != null && action.equals(latest.getAction())) {
                latest.setDetail(detail);
                latest.setUpdatedAt(LocalDateTime.now());
                busDispatchMapper.updateById(latest);
                continue;
            }
            BusDispatch dispatch = new BusDispatch();
            dispatch.setLineId(line.getId());
            dispatch.setAction(action);
            dispatch.setDetail(detail);
            busDispatchMapper.insert(dispatch);
        }
    }

    private BusLine requireLine(Long id) {
        BusLine line = busLineMapper.selectById(id);
        if (line == null) {
            throw new BusinessException("公交线路不存在");
        }
        return line;
    }

    private BusVehicle requireVehicle(Long id) {
        BusVehicle vehicle = busVehicleMapper.selectById(id);
        if (vehicle == null) {
            throw new BusinessException("公交车辆不存在");
        }
        return vehicle;
    }
}
