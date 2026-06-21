# DataHarvest

多源数据采集平台：期货、玻璃产业链、宏观、天气、新闻。全栈 Java 21 + Spring Boot 3.x。

## 技术栈

| 组件 | 选型 |
|------|------|
| 语言 | Java 21 |
| 框架 | Spring Boot 3.3 |
| 数据库 | MySQL 8（Flyway 迁移） |
| ORM | MyBatis-Plus |
| 缓存 | Redis 7 |
| HTTP 客户端 | WebClient + Resilience4j 重试 |
| 调度 | Spring Scheduler（后续可换 XXL-Job） |
| 期货数据源 | **Tushare Pro**（优先，替代直连交易所） |

## 数据域规划

```
┌─────────────────────────────────────────────────────────────┐
│  Phase 1（当前）     期货 ODS — Tushare 全接口采集           │
├─────────────────────────────────────────────────────────────┤
│  Phase 2             玻璃产业链 — 卓创/隆众 库存、产线、现货   │
│  Phase 3             宏观 — 国家统计局 CPI/PPI/地产/汽车      │
│  Phase 4             天气 — Open-Meteo / 中国天气网           │
│  Phase 5             新闻 — 财联社/新浪 + Embedding → Qdrant  │
└─────────────────────────────────────────────────────────────┘
```

### 期货关注品种

| 交易所 | 品种 |
|--------|------|
| 郑商所 CZCE | FG 玻璃、SA 纯碱、AP 苹果、CJ 红枣、RM 菜粕 |
| 大商所 DCE | C 玉米、M 豆粕、LH 生猪、I 铁矿石 |
| 上期所 SHFE | RB 螺纹、HC 热卷、CU 铜、AL 铝 |

Tushare 期货接口（均已接入）：

| Tushare API | 说明 | ODS 表 |
|-------------|------|--------|
| `fut_daily` | 日线行情（收盘价/成交量/持仓量） | `ods_future_daily` |
| `fut_wsr` | 仓单日报 | `ods_future_wsr` |
| `fut_holding` | 成交持仓排名（期货龙虎榜） | `ods_future_holding` |
| `fut_settle` | 结算参数/保证金 | `ods_future_settle` |
| `fut_mapping` | 主力合约映射 | `ods_fut_mapping` |
| `fut_basic` | 合约基础信息（手动/定期同步） | `ods_fut_basic` |

表结构见 Flyway：`V1__init_schema.sql`、`V2__tushare_futures_extend.sql`

### 数仓分层（ODS → DWD → DWS → ADS）

- **ODS**：原始采集，只追加/幂等 upsert，保留 `raw_payload`
- **DWD**：清洗标准化（后续）
- **DWS/ADS**：汇总指标、研究接口（后续）

## 快速开始

### 1. 云服务器 MySQL 建库

在 `113.45.133.59` 的 Docker MySQL 中执行：

```sql
CREATE DATABASE IF NOT EXISTS dataharvest
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;
```

### 2. 配置密钥

复制示例配置并填写真实值：

```bash
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
```

或通过环境变量：

```bash
export DB_PASSWORD=your_mysql_password
export REDIS_PASSWORD=your_redis_password
export TUSHARE_TOKEN=your_tushare_pro_token
```

> Tushare Pro 注册：https://tushare.pro  
> `fut_daily` 接口需 ≥2000 积分，可通过分享、捐助等方式获取。

### 3. 本地运行

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

### 4. 手动触发采集

```bash
# 全量采集（日线+仓单+持仓排名+结算+主力映射）
curl -X POST http://localhost:8080/api/collect/futures/all

# 指定交易日
curl -X POST "http://localhost:8080/api/collect/futures/all?tradeDate=2025-06-12"

# 单项采集
curl -X POST http://localhost:8080/api/collect/futures/daily
curl -X POST http://localhost:8080/api/collect/futures/wsr
curl -X POST http://localhost:8080/api/collect/futures/holding
curl -X POST http://localhost:8080/api/collect/futures/settle
curl -X POST http://localhost:8080/api/collect/futures/mapping

# 同步合约基础信息（非每日，按需触发）
curl -X POST http://localhost:8080/api/collect/futures/basic/sync
```

### 5. 定时任务

默认 Cron：`0 5 16 * * MON-FRI`（工作日 16:05，收盘后）。

可在 `application.yml` 的 `dataharvest.collect.futures.cron` 修改。

## 项目结构

```
com.dataharvest
├── controller/          # REST 接口
├── application/         # 编排、调度、任务日志
├── domain/              # 枚举、领域规则
└── infrastructure/      # DB、Tushare、配置
```

## 云服务器 Docker 部署

### 前置：SSH 登录

将本机公钥加入服务器（只需一次）：

```bash
# 查看本机公钥
cat ~/.ssh/id_ed25519.pub

# 在服务器上执行（或用云控制台「注入公钥」）
mkdir -p ~/.ssh && echo "你的公钥内容" >> ~/.ssh/authorized_keys
```

### 方式 A：本地一键远程部署

```bash
cd DataHarvest
cp .env.example .env
# 编辑 .env 填入 DB_PASSWORD、TUSHARE_TOKEN

bash deploy/remote-deploy.sh root@113.45.133.59 /opt/DataHarvest
```

### 方式 B：在服务器上手动部署

```bash
# 1. 上传代码到 /opt/DataHarvest
# 2. 配置环境变量
cp .env.example .env && vim .env

# 3. 一键部署（自动建库 + docker build + Flyway 建表）
bash deploy/deploy.sh
```

`deploy.sh` 会自动：
- 发现 MySQL/Redis Docker 容器及网络
- 创建 `dataharvest` 数据库
- 构建并启动 DataHarvest 容器
- Flyway 执行 `V1`、`V2` 迁移建表

### 验证

```bash
curl http://113.45.133.59:8080/actuator/health
curl -X POST http://113.45.133.59:8080/api/collect/futures/all
```

### 常用运维命令

```bash
docker compose logs -f dataharvest   # 查看日志
docker compose restart dataharvest   # 重启
docker compose down && docker compose up -d --build  # 重新构建
```

## 路线图

- [x] 项目骨架 + Flyway 表结构
- [x] Tushare 期货日线/仓单/持仓排名/结算/主力映射/合约信息
- [ ] 卓创/隆众 玻璃库存爬虫
- [ ] 国家统计局宏观指标
- [ ] Open-Meteo 天气采集
- [ ] 新闻采集 + LangChain4j Embedding + Qdrant RAG

## License

Private
