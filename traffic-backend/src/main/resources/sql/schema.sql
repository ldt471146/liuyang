create table if not exists sys_role (
    id bigint primary key auto_increment,
    name varchar(64) not null,
    code varchar(64) not null,
    permissions varchar(1000),
    remark varchar(255),
    status tinyint not null default 1,
    created_at datetime,
    updated_at datetime,
    unique key uk_sys_role_code (code)
);

create table if not exists sys_user (
    id bigint primary key auto_increment,
    username varchar(64) not null,
    password varchar(255) not null,
    nickname varchar(64) not null,
    role_id bigint not null,
    status tinyint not null default 1,
    last_login_at datetime,
    created_at datetime,
    updated_at datetime,
    unique key uk_sys_user_username (username),
    key idx_sys_user_role_id (role_id)
);

create table if not exists sys_menu (
    id bigint primary key auto_increment,
    parent_id bigint not null default 0,
    name varchar(64) not null,
    path varchar(128) not null,
    component varchar(128),
    icon varchar(64),
    sort_order int not null default 1,
    permission_code varchar(128),
    menu_type varchar(32) not null,
    visible tinyint not null default 1,
    created_at datetime,
    updated_at datetime,
    key idx_sys_menu_parent_id (parent_id)
);

create table if not exists sys_log (
    id bigint primary key auto_increment,
    user_id bigint,
    action varchar(255) not null,
    ip varchar(64),
    created_at datetime
);

create table if not exists sys_config (
    id bigint primary key auto_increment,
    config_key varchar(128) not null,
    config_name varchar(128) not null,
    config_value varchar(2000),
    category varchar(64),
    remark varchar(255),
    created_at datetime,
    updated_at datetime,
    unique key uk_sys_config_key (config_key)
);

create table if not exists t_intersection (
    id bigint primary key auto_increment,
    name varchar(64) not null,
    lng decimal(10, 6) not null,
    lat decimal(10, 6) not null,
    phase_count int not null default 4,
    status tinyint not null default 1,
    created_at datetime,
    updated_at datetime
);

create table if not exists t_road_segment (
    id bigint primary key auto_increment,
    name varchar(64) not null,
    start_id bigint,
    end_id bigint,
    length decimal(10, 2),
    lanes int not null default 2,
    created_at datetime,
    updated_at datetime
);

create table if not exists t_signal_plan (
    id bigint primary key auto_increment,
    intersection_id bigint not null,
    plan_type varchar(32) not null,
    phase_config varchar(2000),
    cycle_length int,
    green_ratio decimal(6, 2),
    is_active tinyint not null default 0,
    created_at datetime,
    updated_at datetime
);

create table if not exists t_bus_line (
    id bigint primary key auto_increment,
    line_no varchar(32) not null,
    name varchar(64) not null,
    stations varchar(2000),
    total_length decimal(10, 2),
    status tinyint not null default 1,
    created_at datetime,
    updated_at datetime
);

create table if not exists t_bus_vehicle (
    id bigint primary key auto_increment,
    plate_no varchar(32) not null,
    line_id bigint not null,
    status varchar(32) not null,
    lng decimal(10, 6),
    lat decimal(10, 6),
    speed decimal(10, 2),
    last_report_time datetime,
    created_at datetime,
    updated_at datetime
);

create table if not exists t_traffic_flow (
    id bigint primary key auto_increment,
    intersection_id bigint not null,
    direction varchar(32) not null,
    volume int not null,
    speed decimal(10, 2) not null,
    occupancy decimal(10, 2) not null,
    timestamp datetime not null,
    created_at datetime,
    updated_at datetime
);

create table if not exists t_vehicle_gps (
    id bigint primary key auto_increment,
    vehicle_id bigint not null,
    lng decimal(10, 6) not null,
    lat decimal(10, 6) not null,
    speed decimal(10, 2),
    heading decimal(10, 2),
    timestamp datetime not null,
    created_at datetime,
    updated_at datetime
);

create table if not exists t_congestion (
    id bigint primary key auto_increment,
    road_segment_id bigint,
    level varchar(32) not null,
    index_value decimal(10, 2) not null,
    timestamp datetime not null,
    created_at datetime,
    updated_at datetime
);

create table if not exists t_signal_dispatch (
    id bigint primary key auto_increment,
    intersection_id bigint not null,
    old_plan_id bigint,
    new_plan_id bigint,
    suggested_cycle int,
    reason varchar(255),
    created_at datetime,
    updated_at datetime
);

create table if not exists t_bus_dispatch (
    id bigint primary key auto_increment,
    line_id bigint not null,
    action varchar(64) not null,
    detail varchar(255),
    created_at datetime,
    updated_at datetime
);

create table if not exists t_alert_rule (
    id bigint primary key auto_increment,
    name varchar(64) not null,
    type varchar(32) not null,
    condition_json varchar(1000),
    level varchar(32) not null,
    enabled tinyint not null default 1,
    created_at datetime,
    updated_at datetime
);

create table if not exists t_alert_record (
    id bigint primary key auto_increment,
    rule_id bigint,
    level varchar(32) not null,
    content varchar(255) not null,
    location varchar(128),
    status varchar(32) not null,
    created_at datetime,
    handled_at datetime,
    updated_at datetime
);
