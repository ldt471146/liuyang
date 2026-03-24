package com.traffic.data.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.traffic.alert.service.AlertService;
import com.traffic.common.exception.BusinessException;
import com.traffic.data.dto.TrafficFlowIngestRequest;
import com.traffic.data.dto.VehicleGpsIngestRequest;
import com.traffic.data.entity.TrafficFlow;
import com.traffic.data.entity.VehicleGps;
import com.traffic.data.mapper.TrafficFlowMapper;
import com.traffic.data.mapper.VehicleGpsMapper;
import com.traffic.signal.entity.Intersection;
import com.traffic.signal.mapper.IntersectionMapper;
import com.traffic.transit.entity.BusVehicle;
import com.traffic.transit.mapper.BusVehicleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DataIngestionService {

    private final TrafficFlowMapper trafficFlowMapper;
    private final VehicleGpsMapper vehicleGpsMapper;
    private final IntersectionMapper intersectionMapper;
    private final BusVehicleMapper busVehicleMapper;
    private final AlertService alertService;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    @Transactional
    public void ingestTrafficFlow(TrafficFlowIngestRequest request) {
        Intersection intersection = intersectionMapper.selectById(request.getIntersectionId());
        if (intersection == null) {
            throw new BusinessException("路口不存在");
        }
        TrafficFlow flow = new TrafficFlow();
        flow.setIntersectionId(request.getIntersectionId());
        flow.setDirection(request.getDirection());
        flow.setVolume(request.getVolume());
        flow.setSpeed(request.getSpeed());
        flow.setOccupancy(request.getOccupancy());
        flow.setTimestamp(LocalDateTime.now());
        trafficFlowMapper.insert(flow);
        cache("traffic:flow:latest:" + request.getIntersectionId() + ":" + request.getDirection(), flow);
        alertService.evaluateTrafficFlow(flow, intersection);
    }

    @Transactional
    public void ingestVehicleGps(VehicleGpsIngestRequest request) {
        BusVehicle vehicle = busVehicleMapper.selectById(request.getVehicleId());
        if (vehicle == null) {
            throw new BusinessException("公交车辆不存在");
        }
        VehicleGps gps = new VehicleGps();
        gps.setVehicleId(request.getVehicleId());
        gps.setLng(request.getLng());
        gps.setLat(request.getLat());
        gps.setSpeed(request.getSpeed());
        gps.setHeading(request.getHeading());
        gps.setTimestamp(LocalDateTime.now());
        vehicleGpsMapper.insert(gps);

        vehicle.setLng(request.getLng());
        vehicle.setLat(request.getLat());
        vehicle.setSpeed(request.getSpeed());
        vehicle.setLastReportTime(gps.getTimestamp());
        busVehicleMapper.updateById(vehicle);
        cache("traffic:gps:latest:" + request.getVehicleId(), gps);
    }

    private void cache(String key, Object payload) {
        try {
            stringRedisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(payload));
        } catch (Exception ignored) {
        }
    }
}
