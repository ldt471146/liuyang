package com.traffic.signal.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.traffic.common.api.PageQuery;
import com.traffic.common.api.PageResponse;
import com.traffic.common.exception.BusinessException;
import com.traffic.monitor.vo.IntersectionRealtimeVo;
import com.traffic.signal.dto.IntersectionUpsertRequest;
import com.traffic.signal.dto.SignalPlanUpsertRequest;
import com.traffic.signal.entity.Intersection;
import com.traffic.signal.entity.RoadSegment;
import com.traffic.signal.entity.SignalDispatch;
import com.traffic.signal.entity.SignalPlan;
import com.traffic.signal.mapper.IntersectionMapper;
import com.traffic.signal.mapper.RoadSegmentMapper;
import com.traffic.signal.mapper.SignalDispatchMapper;
import com.traffic.signal.mapper.SignalPlanMapper;
import com.traffic.system.service.SysLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SignalService {

    private final IntersectionMapper intersectionMapper;
    private final RoadSegmentMapper roadSegmentMapper;
    private final SignalPlanMapper signalPlanMapper;
    private final SignalDispatchMapper signalDispatchMapper;
    private final SysLogService sysLogService;

    @Value("${traffic.algorithm.saturation-flow}")
    private int saturationFlow;

    public PageResponse<Intersection> pageIntersections(PageQuery query) {
        LambdaQueryWrapper<Intersection> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like(Intersection::getName, query.getKeyword());
        }
        wrapper.orderByAsc(Intersection::getId);
        Page<Intersection> page = intersectionMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        return PageResponse.of(page, page.getRecords());
    }

    public List<Intersection> listIntersections() {
        return intersectionMapper.selectList(new LambdaQueryWrapper<Intersection>().orderByAsc(Intersection::getId));
    }

    public List<RoadSegment> listRoadSegments() {
        return roadSegmentMapper.selectList(new LambdaQueryWrapper<RoadSegment>().orderByAsc(RoadSegment::getId));
    }

    public List<SignalPlan> listPlans() {
        return signalPlanMapper.selectList(new LambdaQueryWrapper<SignalPlan>().orderByAsc(SignalPlan::getIntersectionId));
    }

    public List<SignalDispatch> latestDispatches(int limit) {
        return signalDispatchMapper.selectList(new LambdaQueryWrapper<SignalDispatch>()
                .orderByDesc(SignalDispatch::getCreatedAt)
                .last("limit " + limit));
    }

    @Transactional
    public void createIntersection(IntersectionUpsertRequest request) {
        Intersection intersection = new Intersection();
        BeanUtils.copyProperties(request, intersection);
        intersectionMapper.insert(intersection);
        sysLogService.recordCurrent("新增路口：" + request.getName());
    }

    @Transactional
    public void updateIntersection(Long id, IntersectionUpsertRequest request) {
        Intersection intersection = requireIntersection(id);
        BeanUtils.copyProperties(request, intersection);
        intersection.setId(id);
        intersectionMapper.updateById(intersection);
        sysLogService.recordCurrent("更新路口：" + request.getName());
    }

    @Transactional
    public void deleteIntersection(Long id) {
        Intersection intersection = requireIntersection(id);
        intersectionMapper.deleteById(id);
        sysLogService.recordCurrent("删除路口：" + intersection.getName());
    }

    @Transactional
    public void createPlan(SignalPlanUpsertRequest request) {
        requireIntersection(request.getIntersectionId());
        if (request.getIsActive() == 1) {
            deactivatePlans(request.getIntersectionId(), null);
        }
        SignalPlan plan = new SignalPlan();
        BeanUtils.copyProperties(request, plan);
        signalPlanMapper.insert(plan);
        sysLogService.recordCurrent("新增信号方案，路口 ID：" + request.getIntersectionId());
    }

    @Transactional
    public void updatePlan(Long id, SignalPlanUpsertRequest request) {
        SignalPlan plan = requirePlan(id);
        requireIntersection(request.getIntersectionId());
        if (request.getIsActive() == 1) {
            deactivatePlans(request.getIntersectionId(), id);
        }
        BeanUtils.copyProperties(request, plan);
        plan.setId(id);
        signalPlanMapper.updateById(plan);
        sysLogService.recordCurrent("更新信号方案 ID：" + id);
    }

    @Transactional
    public void deletePlan(Long id) {
        SignalPlan plan = requirePlan(id);
        signalPlanMapper.deleteById(id);
        sysLogService.recordCurrent("删除信号方案 ID：" + plan.getId());
    }

    @Transactional
    public void applyWebsterSuggestions(List<IntersectionRealtimeVo> intersections) {
        for (IntersectionRealtimeVo item : intersections) {
            SignalPlan plan = signalPlanMapper.selectOne(new LambdaQueryWrapper<SignalPlan>()
                    .eq(SignalPlan::getIntersectionId, item.getId())
                    .eq(SignalPlan::getIsActive, 1)
                    .last("limit 1"));
            if (plan == null) {
                plan = signalPlanMapper.selectOne(new LambdaQueryWrapper<SignalPlan>()
                        .eq(SignalPlan::getIntersectionId, item.getId())
                        .last("limit 1"));
            }
            int cycle = calculateCycle(item);
            item.setSuggestedCycle(cycle);
            item.setSignalState(cycle >= 90 ? "协调控制" : "常规放行");
            if (plan == null) {
                continue;
            }
            BigDecimal greenRatio = BigDecimal.valueOf(Math.max(cycle - item.getPhaseCount() * 4, 15))
                    .divide(BigDecimal.valueOf(cycle), 2, RoundingMode.HALF_UP);
            plan.setCycleLength(cycle);
            plan.setGreenRatio(greenRatio);
            signalPlanMapper.updateById(plan);

            SignalDispatch latest = signalDispatchMapper.selectOne(new LambdaQueryWrapper<SignalDispatch>()
                    .eq(SignalDispatch::getIntersectionId, item.getId())
                    .orderByDesc(SignalDispatch::getCreatedAt)
                    .last("limit 1"));
            if (latest == null || latest.getSuggestedCycle() == null
                    || Math.abs(latest.getSuggestedCycle() - cycle) >= 5) {
                SignalDispatch dispatch = new SignalDispatch();
                dispatch.setIntersectionId(item.getId());
                dispatch.setOldPlanId(plan.getId());
                dispatch.setNewPlanId(plan.getId());
                dispatch.setSuggestedCycle(cycle);
                dispatch.setReason("根据实时流量自动调整配时");
                signalDispatchMapper.insert(dispatch);
                continue;
            }
            latest.setUpdatedAt(LocalDateTime.now());
            signalDispatchMapper.updateById(latest);
        }
    }

    private int calculateCycle(IntersectionRealtimeVo item) {
        int phaseCount = item.getPhaseCount() == null || item.getPhaseCount() <= 0 ? 4 : item.getPhaseCount();
        double flowRatio = item.getCurrentVolume() == null ? 0D : Math.min(item.getCurrentVolume() / (double) saturationFlow, 0.85D);
        double loss = phaseCount * 4D;
        double cycle = (1.5D * loss + 5D) / Math.max(1D - flowRatio, 0.15D);
        return (int) Math.max(40, Math.min(160, Math.round(cycle)));
    }

    private void deactivatePlans(Long intersectionId, Long excludeId) {
        List<SignalPlan> plans = signalPlanMapper.selectList(new LambdaQueryWrapper<SignalPlan>()
                .eq(SignalPlan::getIntersectionId, intersectionId));
        for (SignalPlan plan : plans) {
            if (excludeId != null && excludeId.equals(plan.getId())) {
                continue;
            }
            plan.setIsActive(0);
            signalPlanMapper.updateById(plan);
        }
    }

    private Intersection requireIntersection(Long id) {
        Intersection intersection = intersectionMapper.selectById(id);
        if (intersection == null) {
            throw new BusinessException("路口不存在");
        }
        return intersection;
    }

    private SignalPlan requirePlan(Long id) {
        SignalPlan plan = signalPlanMapper.selectById(id);
        if (plan == null) {
            throw new BusinessException("信号方案不存在");
        }
        return plan;
    }
}
