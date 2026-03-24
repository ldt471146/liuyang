package com.traffic.websocket;

import com.traffic.alert.entity.AlertRecord;
import com.traffic.monitor.vo.DashboardSnapshotVo;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RealtimePushService {

    private final SimpMessagingTemplate messagingTemplate;

    @Value("${traffic.websocket.dashboard-topic}")
    private String dashboardTopic;

    @Value("${traffic.websocket.alert-topic}")
    private String alertTopic;

    public void pushDashboard(DashboardSnapshotVo snapshot) {
        messagingTemplate.convertAndSend(dashboardTopic, snapshot);
    }

    public void pushAlert(AlertRecord record) {
        messagingTemplate.convertAndSend(alertTopic, record);
    }
}
