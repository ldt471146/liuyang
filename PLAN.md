# 城市交通智慧调度系统 - 项目规划

## Context

本科毕业设计项目，题目《基于城市交通智慧调度系统的设计与实现》。核心开发窗口 3/16-4/15（一个月），目标是交付可运行、可答辩演示的完整系统原型。

**架构简化原则**：单体 Spring Boot + REST 数据接入 + Redis/MySQL 双层存储，功能不缩水，架构降复杂度。

---

## 1. 技术栈

| 层级 | 技术选型                        | 说明 |
|------|-----------------------------|------|
| 后端 | Spring Boot 3.5.11 + JDK 17 | 单体应用，多 package 组织 |
| ORM | MyBatis-Plus                | 简化数据库操作 |
| 前端 | Vue 3 + Vite + TypeScript   | 组合式 API |
| UI | Element Plus                | 后台管理 + DataV 风格大屏 |
| 地图 | 高德地图 JS API 2.0             | 交通可视化核心 |
| 数据库 | MySQL 8.0                   | 业务数据 + 历史归档 |
| 缓存 | Redis 7.x                   | 实时状态缓存 + WebSocket 数据源 |
| 实时推送 | WebSocket (STOMP)           | Spring Boot 内置支持 |
| 图表 | ECharts 5                   | 大屏统计可视化 |
| 数据集 | NYC Taxi / T-Drive          | Python 脚本回放 |
| 数据接入 | REST API                    | Python 脚本通过 HTTP 推送数据到后端 |

---

## 2. 项目目录结构

```
traffic/
├── traffic-backend/                     # 单体 Spring Boot 应用
│   ├── pom.xml
│   └── src/main/java/com/traffic/
│       ├── TrafficApplication.java
│       ├── common/                      # 公共：Result、常量、工具类
│       ├── config/                      # 配置：Security、WebSocket、Redis
│       ├── entity/                      # 实体类
│       ├── mapper/                      # MyBatis-Plus Mapper
│       ├── service/                     # 业务逻辑
│       │   ├── system/                  #   用户/角色/权限
│       │   ├── data/                    #   数据接入 + 数据聚合
│       │   ├── signal/                  #   信号灯调度算法
│       │   ├── transit/                 #   公交调度
│       │   └── alert/                   #   预警检测与管理
│       ├── controller/                  # REST 接口
│       │   ├── system/
│       │   ├── monitor/
│       │   ├── data/                    #   数据接入接口（接收 Python 推送）
│       │   ├── signal/
│       │   ├── transit/
│       │   └── alert/
│       ├── websocket/                   # WebSocket 推送处理器
│       └── task/                        # 定时任务（流量聚合、拥堵计算）
│
├── traffic-frontend/                    # Vue 3 前端
│   ├── package.json
│   ├── vite.config.ts
│   └── src/
│       ├── api/                         # 接口请求
│       ├── components/                  # 公共组件
│       │   ├── AMapContainer.vue        #   高德地图容器
│       │   ├── TrafficLight.vue         #   信号灯动画组件
│       │   └── StatCard.vue             #   统计卡片
│       ├── composables/                 # useMap、useWebSocket 等
│       ├── layouts/
│       │   ├── AdminLayout.vue          #   后台管理布局
│       │   └── DashboardLayout.vue      #   大屏全屏布局
│       ├── router/
│       ├── stores/
│       ├── views/
│       │   ├── login/                   # 登录
│       │   ├── dashboard/               # 监控大屏
│       │   ├── signal/                  # 信号灯管理
│       │   ├── transit/                 # 公交调度
│       │   ├── alert/                   # 预警管理
│       │   └── system/                  # 系统管理
│       └── styles/
│
├── traffic-simulator/                   # Python 数据回放工具
│   ├── requirements.txt
│   ├── loader.py                        # 数据集加载转换
│   └── producer.py                      # HTTP 推送（调用后端 REST API）
│
├── sql/
│   └── init.sql
├── PLAN.md
└── README.md
```

---

## 3. 数据流架构

```
公开数据集 (CSV)
      │
      ▼
Python 脚本 (producer.py) ── 按时间线回放 ──▶ Spring Boot REST API
                                                   │
                                    ┌──────────────┤
                                    ▼              ▼
                                  Redis          MySQL
                              (实时状态)      (历史归档)
                                    │
                                    ▼
                          @Scheduled 轮询 Redis
                                    │
                                    ▼
                          WebSocket 推送前端
                                    │
                                    ▼
                              Vue 前端 (地图/图表/大屏)
```

**数据接入方式**：Python 脚本通过 HTTP POST 调用 Spring Boot 的 REST API 推送数据，后端接收后同时写入 Redis（实时状态）和 MySQL（历史归档）。定时任务轮询 Redis 做聚合计算，再通过 WebSocket 推送给前端。

---

## 4. 数据库设计

```sql
-- 系统管理
sys_user           (id, username, password, nickname, role_id, status, created_at)
sys_role           (id, name, permissions, remark)
sys_menu           (id, parent_id, name, path, icon, sort)
sys_log            (id, user_id, action, ip, created_at)

-- 交通基础
t_intersection     (id, name, lng, lat, phase_count, status)
t_road_segment     (id, name, start_id, end_id, length, lanes)
t_signal_plan      (id, intersection_id, plan_type, phase_config, is_active)
t_bus_line         (id, line_no, name, stations, total_length)
t_bus_vehicle      (id, plate_no, line_id, status)

-- 实时与历史
t_traffic_flow     (id, intersection_id, direction, volume, speed, occupancy, timestamp)
t_vehicle_gps      (id, vehicle_id, lng, lat, speed, heading, timestamp)
t_congestion       (id, road_segment_id, level, index_value, timestamp)

-- 调度与预警
t_signal_dispatch  (id, intersection_id, old_plan_id, new_plan_id, reason, created_at)
t_bus_dispatch     (id, line_id, action, detail, created_at)
t_alert_rule       (id, name, type, condition, level, enabled)
t_alert_record     (id, rule_id, level, content, location, status, created_at, handled_at)
```

---

## 5. 开发阶段与里程碑

### 第一阶段：项目骨架 + 系统管理（3/14 - 3/20，7天）
**后端：**
- [ ] 初始化 Spring Boot 项目，配置 MyBatis-Plus、MySQL、Redis
- [ ] 实现 JWT 登录认证 + 接口权限拦截
- [ ] 完成用户 / 角色 / 菜单 CRUD 接口
- [ ] 配置 WebSocket (STOMP) 端点

**前端：**
- [ ] 初始化 Vue 3 + Vite + TS，集成 Element Plus / Pinia / Router
- [ ] 实现登录页 + AdminLayout 布局（侧边栏 + 顶栏）
- [ ] 完成用户管理、角色管理页面
- [ ] 封装 axios 拦截器 + 路由守卫

**数据库：**
- [ ] 编写 init.sql，建表 + 插入初始数据

**里程碑 ✓**：能登录进后台，用户管理功能完整可用。

---

### 第二阶段：数据管道 + 地图集成（3/21 - 3/27，7天）

**数据接入：**
- [ ] 后端编写数据接入 REST API（接收 GPS 数据、流量数据）
- [ ] 编写 Python 脚本：加载 T-Drive/NYC Taxi 数据集 → 转换为 JSON → HTTP POST 推送到后端
- [ ] 后端接收数据后写入 Redis（实时）+ MySQL（历史）
- [ ] 后端 `@Scheduled(fixedRate=5000)` 定时聚合：路口流量/速度/拥堵指数
- [ ] WebSocket 定时推送 Redis 中的实时状态到前端

**前端地图：**
- [ ] 集成高德地图 JS API 2.0，封装 `AMapContainer` 组件
- [ ] 实现路口 Marker 标注 + 点击弹窗显示实时数据
- [ ] 实现热力图图层（基于流量数据）
- [ ] 接入 WebSocket，地图数据自动刷新

**里程碑 ✓**：Python 启动 → 数据通过 HTTP 流入后端 → Redis/MySQL 存储 → 前端地图实时显示路口流量。

---

### 第三阶段：核心业务功能（3/28 - 4/7，11天）

**信号灯模块（4天）：**
- [ ] 路口管理 CRUD（接口 + 页面 + 地图联动）
- [ ] 信号配时方案管理（相位编辑器）
- [ ] Webster 动态配时算法实现（输入实时流量 → 输出绿灯时长）
- [ ] 前端：信号灯动画组件 + 配时效果对比图表（ECharts）

**公交调度模块（3天）：**
- [ ] 线路 / 车辆管理 CRUD
- [ ] 车辆实时位置地图展示（轨迹连线）
- [ ] 发车间隔动态调整（基于拥堵指数）
- [ ] 调度记录列表

**预警模块（4天）：**
- [ ] 预警规则配置（阈值设定页面）
- [ ] 异常检测逻辑（在数据接入 Service 中判断：流量突变 / 速度骤降）
- [ ] 预警实时推送（WebSocket → 前端弹窗通知）
- [ ] 预警列表 + 处置操作
- [ ] 特种车辆优先路径（高德驾车路径规划 API）

**里程碑 ✓**：信号灯能根据流量动态调整，预警能实时弹出并处置。

---

### 第四阶段：监控大屏 + 收尾（4/8 - 4/15，8天）

**监控大屏（5天）：**
- [ ] 大屏全屏暗色布局（左 - 中 - 右三栏）
- [ ] 左栏：流量趋势折线图 + 拥堵路段 TOP5 + 统计卡片
- [ ] 中间：高德地图（热力图 + 路口标注 + 信号灯状态图标）
- [ ] 右栏：实时预警滚动列表 + 公交运行状态 + 信号灯调度日志
- [ ] 数据 5 秒自动刷新 + 数字翻牌动效

**收尾完善（3天）：**
- [ ] 操作日志记录
- [ ] 历史数据查询 + 导出 Excel
- [ ] 系统参数配置
- [ ] 全局异常处理 + 前端 loading / empty 状态

**里程碑 ✓**：全功能闭环，大屏可演示。

---

### 第五阶段：测试 + 论文（4/16 - 5/8）

- [ ] 功能测试：逐模块走通核心流程
- [ ] 性能测试：JMeter 压测接口吞吐量
- [ ] 算法验证：固定配时 vs 动态配时延误对比（目标降低 ≥ 15%）
- [ ] 地图性能：1000+ 标注点渲染流畅度
- [ ] 论文撰写：架构图、ER 图、功能截图、实验数据

---

## 6. 关键技术实现

### 6.1 REST 数据接入方案
```java
// 数据接入 Controller
@PostMapping("/api/data/traffic-flow")
public Result<?> receiveTrafficFlow(@RequestBody TrafficFlowDTO flow) {
    // 写入 Redis（实时状态）
    redisTemplate.opsForHash().put("traffic:flow:" + flow.getIntersectionId(),
        flow.getDirection(), flow);
    // 写入 MySQL（历史归档）
    trafficFlowMapper.insert(flow.toEntity());
    return Result.ok();
}

// 定时聚合计算
@Scheduled(fixedRate = 5000)
public void aggregateTrafficStats() {
    // 从 Redis 读取各路口最近 5 分钟数据
    // 计算平均流量、速度、拥堵指数
    // 更新 Redis 聚合结果
    // WebSocket 推送前端
}
```

### 6.2 Python 数据推送
```python
# producer.py - 通过 HTTP 推送数据
import requests
import time

API_URL = "http://localhost:8080/api/data/traffic-flow"

for record in dataset:
    requests.post(API_URL, json=record)
    time.sleep(interval)  # 按时间线回放
```

### 6.3 Webster 动态配时
- 公式：`C₀ = (1.5L + 5) / (1 - Σyᵢ)`
- L = 总损失时间，yᵢ = 各相位流量比（实际流量/饱和流量）
- 绿灯分配：`gᵢ = (C₀ - L) × yᵢ / Σyᵢ`

### 6.4 实时推送
- Spring Boot 配置 STOMP over WebSocket
- 后端 `@Scheduled` 轮询 Redis → 通过 `SimpMessagingTemplate.convertAndSend()` 推送
- 前端 `stompjs` 订阅 topic，更新 Pinia store → 驱动地图和图表刷新

---

## 7. 验证方案

1. **端到端数据流**：启动 Python producer → 观察后端接收日志 → 检查 Redis 实时值 → 前端地图刷新，延迟 < 3 秒
2. **信号灯算法**：对比固定 vs 动态配时下的车辆平均延误，目标降低 ≥ 15%
3. **前端地图**：加载 1000+ Marker，Chrome DevTools 验证帧率 ≥ 30fps
4. **功能走查**：登录 → 大屏 → 信号管理 → 公交调度 → 预警处置，全流程无阻断

---

## 8. 风险与应对

| 风险 | 应对 |
|------|------|
| 开发时间不足 | 优先大屏 + 信号灯 + 数据流三大核心；公交/预警做最小可用版 |
| 公开数据集格式不匹配 | 第二阶段首日验证 ETL 脚本，不通则切换数据集 |
| 高德 API 限额 | 个人开发者日均 30 万次调用，足够 |
| Python 推送性能 | 批量发送（每次 100 条），降低 HTTP 开销 |
