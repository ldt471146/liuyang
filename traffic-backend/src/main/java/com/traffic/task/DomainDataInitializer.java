package com.traffic.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.traffic.alert.entity.AlertRecord;
import com.traffic.alert.entity.AlertRule;
import com.traffic.alert.mapper.AlertRecordMapper;
import com.traffic.alert.mapper.AlertRuleMapper;
import com.traffic.data.entity.TrafficFlow;
import com.traffic.data.entity.VehicleGps;
import com.traffic.data.mapper.TrafficFlowMapper;
import com.traffic.data.mapper.VehicleGpsMapper;
import com.traffic.signal.entity.Intersection;
import com.traffic.signal.entity.RoadSegment;
import com.traffic.signal.entity.SignalPlan;
import com.traffic.signal.mapper.IntersectionMapper;
import com.traffic.signal.mapper.RoadSegmentMapper;
import com.traffic.signal.mapper.SignalPlanMapper;
import com.traffic.transit.entity.BusLine;
import com.traffic.transit.entity.BusVehicle;
import com.traffic.transit.mapper.BusLineMapper;
import com.traffic.transit.mapper.BusVehicleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Component
@Order(20)
@RequiredArgsConstructor
public class DomainDataInitializer implements CommandLineRunner {

    private final IntersectionMapper intersectionMapper;
    private final RoadSegmentMapper roadSegmentMapper;
    private final SignalPlanMapper signalPlanMapper;
    private final BusLineMapper busLineMapper;
    private final BusVehicleMapper busVehicleMapper;
    private final AlertRuleMapper alertRuleMapper;
    private final AlertRecordMapper alertRecordMapper;
    private final TrafficFlowMapper trafficFlowMapper;
    private final VehicleGpsMapper vehicleGpsMapper;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        seedIntersections();
        seedRoadSegments();
        seedSignalPlans();
        seedTransit();
        seedAlertRules();
        seedRealtimeSamples();
    }

    private void seedIntersections() {
        if (intersectionMapper.selectCount(new LambdaQueryWrapper<Intersection>()) > 0) {
            return;
        }
        insertIntersection("中山路-人民路", "121.473701", "31.230416", 4);
        insertIntersection("延安路-西藏路", "121.478221", "31.234512", 4);
        insertIntersection("世纪大道-浦东南路", "121.512522", "31.239885", 6);
    }

    private void seedRoadSegments() {
        if (roadSegmentMapper.selectCount(new LambdaQueryWrapper<RoadSegment>()) > 0) {
            return;
        }
        List<Intersection> intersections = intersectionMapper.selectList(new LambdaQueryWrapper<Intersection>().orderByAsc(Intersection::getId));
        if (intersections.size() < 3) {
            return;
        }
        insertRoad("中山路走廊", intersections.get(0).getId(), intersections.get(1).getId(), "1.60", 3);
        insertRoad("世纪大道主线", intersections.get(1).getId(), intersections.get(2).getId(), "2.10", 4);
    }

    private void seedSignalPlans() {
        if (signalPlanMapper.selectCount(new LambdaQueryWrapper<SignalPlan>()) > 0) {
            return;
        }
        for (Intersection intersection : intersectionMapper.selectList(new LambdaQueryWrapper<Intersection>().orderByAsc(Intersection::getId))) {
            SignalPlan plan = new SignalPlan();
            plan.setIntersectionId(intersection.getId());
            plan.setPlanType("ADAPTIVE");
            plan.setPhaseConfig("{\"phases\":" + intersection.getPhaseCount() + "}");
            plan.setCycleLength(80);
            plan.setGreenRatio(BigDecimal.valueOf(0.55));
            plan.setIsActive(1);
            signalPlanMapper.insert(plan);
        }
    }

    private void seedTransit() {
        if (busLineMapper.selectCount(new LambdaQueryWrapper<BusLine>()) == 0) {
            insertLine("101", "中环快线", "中山路站,人民广场,浦东大道", "18.5");
            insertLine("201", "滨江接驳线", "外滩,陆家嘴,世纪公园", "12.2");
        }
        if (busVehicleMapper.selectCount(new LambdaQueryWrapper<BusVehicle>()) > 0) {
            return;
        }
        List<BusLine> lines = busLineMapper.selectList(new LambdaQueryWrapper<BusLine>().orderByAsc(BusLine::getId));
        if (lines.size() < 2) {
            return;
        }
        insertVehicle("沪A-TR101", lines.get(0).getId(), "ONLINE", "121.474100", "31.231100", "28.5");
        insertVehicle("沪A-TR102", lines.get(0).getId(), "ONLINE", "121.478500", "31.233900", "21.2");
        insertVehicle("沪A-TR201", lines.get(1).getId(), "ONLINE", "121.511300", "31.240100", "19.8");
    }

    private void seedAlertRules() throws Exception {
        if (alertRuleMapper.selectCount(new LambdaQueryWrapper<AlertRule>()) > 0) {
            return;
        }
        insertRule("速度骤降预警", "LOW_SPEED", 20, "HIGH");
        insertRule("高流量预警", "HIGH_VOLUME", 260, "MEDIUM");
        insertRule("高占有率预警", "HIGH_OCCUPANCY", 70, "HIGH");
    }

    private void seedRealtimeSamples() {
        if (trafficFlowMapper.selectCount(new LambdaQueryWrapper<TrafficFlow>()) == 0) {
            List<Intersection> intersections = intersectionMapper.selectList(new LambdaQueryWrapper<Intersection>().orderByAsc(Intersection::getId));
            LocalDateTime now = LocalDateTime.now();
            int minuteOffset = 8;
            for (Intersection intersection : intersections) {
                for (int i = 0; i < 8; i++) {
                    insertFlow(intersection.getId(), "NORTH", 140 + i * 10 + intersection.getId().intValue() * 8,
                            BigDecimal.valueOf(Math.max(14, 34 - i * 2 - intersection.getId())),
                            BigDecimal.valueOf(35 + i * 4),
                            now.minusMinutes(minuteOffset - i));
                }
            }
        }
        if (vehicleGpsMapper.selectCount(new LambdaQueryWrapper<VehicleGps>()) == 0) {
            for (BusVehicle vehicle : busVehicleMapper.selectList(new LambdaQueryWrapper<BusVehicle>().orderByAsc(BusVehicle::getId))) {
                VehicleGps gps = new VehicleGps();
                gps.setVehicleId(vehicle.getId());
                gps.setLng(vehicle.getLng());
                gps.setLat(vehicle.getLat());
                gps.setSpeed(vehicle.getSpeed());
                gps.setHeading(BigDecimal.valueOf(90));
                gps.setTimestamp(LocalDateTime.now().minusMinutes(2));
                vehicleGpsMapper.insert(gps);
            }
        }
        if (alertRecordMapper.selectCount(new LambdaQueryWrapper<AlertRecord>()) == 0) {
            AlertRule rule = alertRuleMapper.selectOne(new LambdaQueryWrapper<AlertRule>().last("limit 1"));
            if (rule != null) {
                AlertRecord record = new AlertRecord();
                record.setRuleId(rule.getId());
                record.setLevel(rule.getLevel());
                record.setContent("中山路走廊出现速度波动，请关注信号配时");
                record.setLocation("中山路走廊");
                record.setStatus("PENDING");
                alertRecordMapper.insert(record);
            }
        }
    }

    private void insertIntersection(String name, String lng, String lat, int phaseCount) {
        Intersection intersection = new Intersection();
        intersection.setName(name);
        intersection.setLng(new BigDecimal(lng));
        intersection.setLat(new BigDecimal(lat));
        intersection.setPhaseCount(phaseCount);
        intersection.setStatus(1);
        intersectionMapper.insert(intersection);
    }

    private void insertRoad(String name, Long startId, Long endId, String length, int lanes) {
        RoadSegment segment = new RoadSegment();
        segment.setName(name);
        segment.setStartId(startId);
        segment.setEndId(endId);
        segment.setLength(new BigDecimal(length));
        segment.setLanes(lanes);
        roadSegmentMapper.insert(segment);
    }

    private void insertLine(String lineNo, String name, String stations, String totalLength) {
        BusLine line = new BusLine();
        line.setLineNo(lineNo);
        line.setName(name);
        line.setStations(stations);
        line.setTotalLength(new BigDecimal(totalLength));
        line.setStatus(1);
        busLineMapper.insert(line);
    }

    private void insertVehicle(String plateNo, Long lineId, String status, String lng, String lat, String speed) {
        BusVehicle vehicle = new BusVehicle();
        vehicle.setPlateNo(plateNo);
        vehicle.setLineId(lineId);
        vehicle.setStatus(status);
        vehicle.setLng(new BigDecimal(lng));
        vehicle.setLat(new BigDecimal(lat));
        vehicle.setSpeed(new BigDecimal(speed));
        vehicle.setLastReportTime(LocalDateTime.now().minusMinutes(2));
        busVehicleMapper.insert(vehicle);
    }

    private void insertRule(String name, String type, int threshold, String level) throws Exception {
        AlertRule rule = new AlertRule();
        rule.setName(name);
        rule.setType(type);
        rule.setConditionJson(objectMapper.writeValueAsString(Map.of("threshold", threshold)));
        rule.setLevel(level);
        rule.setEnabled(1);
        alertRuleMapper.insert(rule);
    }

    private void insertFlow(Long intersectionId, String direction, int volume, BigDecimal speed,
                            BigDecimal occupancy, LocalDateTime timestamp) {
        TrafficFlow flow = new TrafficFlow();
        flow.setIntersectionId(intersectionId);
        flow.setDirection(direction);
        flow.setVolume(volume);
        flow.setSpeed(speed);
        flow.setOccupancy(occupancy);
        flow.setTimestamp(timestamp);
        trafficFlowMapper.insert(flow);
    }
}
