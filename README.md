# 城市交通智慧调度系统

## 当前完成范围

- 单仓结构：`traffic-backend`、`traffic-frontend`、`traffic-simulator`、`sql`
- 后端基础：Spring Boot 3.5.11、Spring Security、JWT、MyBatis-Plus、MySQL、Redis、WebSocket 端点、定时聚合任务
- 前端基础：Vue 3、Vite、TypeScript、Element Plus、Pinia、Router
- 系统管理：登录页、系统总览、用户管理、角色管理、菜单管理、运行记录、系统参数
- 业务模块：监控大屏、信号调度、公交调度、预警中心、数据接入接口、应急优先路径
- 数据基础：路口、道路、信号方案、公交线路、公交车辆、流量、GPS、拥堵、调度记录、预警规则/记录
- 运行能力：热力图、Marker 实时弹窗、历史交通流导出、操作日志记录

## 默认账号

- 用户名：`admin`
- 密码：`123456`

## 后端启动

1. 使用 JDK 17 打开 `traffic-backend`
2. 确认 MySQL 可用，账号 `root`，密码 `123456`
3. 确认 Redis 已启动
4. 运行 `com.traffic.TrafficApplication`

后端会自动创建数据库 `traffic_dispatch` 并执行 `schema.sql`，同时自动写入管理员角色、菜单和账号。

如果你在命令行里启动 Maven，这台机器默认还是 JDK 8。可直接用根目录脚本：

```bash
mvn-jdk17.cmd -f traffic-backend\pom.xml spring-boot:run
```

## 前端启动

```bash
cd traffic-frontend
npm install
npm run dev
```

前端默认运行在 `http://127.0.0.1:5173`，接口代理到 `http://127.0.0.1:8080`。

如需真实高德地图，请额外配置环境变量：

```bash
VITE_AMAP_KEY=你的高德Key
VITE_AMAP_SECURITY_CODE=你的高德安全密钥
```

未配置时前端会使用内置演示态势图占位，不影响功能演示。

当前前端已包含：

- 高德地图真实容器
- 路口热力图与实时弹窗
- 预警页应急优先路径规划
- 系统页历史查询与 CSV 表格导出

## SQL

- 手工建表脚本：`sql/init.sql`
- 应用启动脚本：`traffic-backend/src/main/resources/sql/schema.sql`

## 数据模拟器

```bash
cd traffic-simulator
pip install -r requirements.txt
python producer.py --mode traffic-flow --file your-flow.csv
python producer.py --mode vehicle-gps --file your-gps.csv
```

模拟器当前支持两类数据回放：

- `traffic-flow` -> `/api/data/traffic-flow`
- `vehicle-gps` -> `/api/data/vehicle-gps`
