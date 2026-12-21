# micro-coffee（Phase 1：微服务底座与连通性验证）

基于 **JDK 17 + Spring Boot 3.5.x + Spring Cloud 2025.0.x + Spring Cloud Alibaba 2025.0.x** 构建的极简微服务骨架，仅包含公共返回/异常模块、WebFlux 网关、两个最小业务服务及本地 Docker 中间件编排。

## 技术栈与版本

| 组件 | 版本 |
| --- | --- |
| JDK | 17 |
| Spring Boot | `3.5.16` |
| Spring Cloud | `2025.0.3` |
| Spring Cloud Alibaba | `2025.0.0.0` |
| 命名空间 | 统一 `jakarta.*`（无 `javax.*`、无 `bootstrap.yml`） |

## 模块与端口

| 模块 | 端口 | 职责说明 |
| --- | --- | --- |
| `coffee-common` | - | 统一返回体 `Result<T>`、基础业务异常 `BizException`、错误码枚举 `ErrorCode` |
| `coffee-gateway` | `8080` | Spring Cloud Gateway（WebFlux）+ LoadBalancer + Nacos；路由 `/order/** -> lb://coffee-order`、`/coupon/** -> lb://coffee-coupon` |
| `coffee-order` | `8081` | 订单服务骨架，注册到 Nacos，提供 `GET /order/health` |
| `coffee-coupon` | `8082` | 优惠券服务骨架，注册到 Nacos，提供 `GET /coupon/health` |

## 本地中间件（Docker Compose）

顶层已显式声明 `name: micro-coffee`，未写死 `container_name`，4 个中间件均绑定独立命名数据卷（`micro-coffee_*`），与本机已有容器数据完全隔离：

| 服务 | 镜像（默认经 `docker.m.daocloud.io` 拉取） | 端口 | 默认凭证 / 说明 |
| --- | --- | --- | --- |
| MySQL | `mysql:8.0` | `3306` | `root` / `root123456`（自动初始化空库 `coffee_order`、`coffee_coupon`） |
| Redis | `redis:7-alpine` | `6379` | 已开启 AOF（`--appendonly yes`） |
| RabbitMQ | `rabbitmq:3.13-management-alpine` | `5672` / `15672` | `admin` / `admin123`，控制台 `http://localhost:15672` |
| Nacos | `nacos/nacos-server:v2.4.3` | `8848` / `9848` | `MODE=standalone` 内置存储，控制台 `http://localhost:8848/nacos` |

> 可通过环境变量临时切换其他镜像源，例如：`DOCKER_REGISTRY=docker.1ms.run docker compose up -d`。

---

## 按顺序验证步骤

> 请确保使用 **JDK 17** 执行 Maven 与启动服务。若本机 `~/.mavenrc` 曾固定为旧版 JDK，可在命令前加上 `MAVEN_SKIP_RC=1 JAVA_HOME=<你的JDK17路径>`。

### 1. 启动 Docker 容器并检查状态

```bash
# 后台启动全部 4 个中间件
docker compose up -d

# 查看容器运行与健康检查状态（等待全部变为 Up / healthy）
docker compose ps

# （可选）确认隔离数据卷及 MySQL 空库已初始化
docker volume ls --filter name=micro-coffee
docker compose exec mysql mysql -uroot -proot123456 -e "SHOW DATABASES;"
```

### 2. 执行 `mvn clean compile` 确认零依赖冲突

```bash
mvn clean compile
```

（若需要通过命令行 `java -jar` 启动，请顺便执行一次打包：）

```bash
mvn clean package -DskipTests
```

### 3. 启动 3 个微服务并验证 Nacos 服务列表在线

可在 IntelliJ IDEA 中分别运行 3 个启动类，或在 3 个终端窗口中分别执行：

```bash
# 终端 1：启动订单服务 (8081)
java -jar coffee-order/target/coffee-order-0.1.0-SNAPSHOT.jar

# 终端 2：启动优惠券服务 (8082)
java -jar coffee-coupon/target/coffee-coupon-0.1.0-SNAPSHOT.jar

# 终端 3：启动网关服务 (8080)
java -jar coffee-gateway/target/coffee-gateway-0.1.0-SNAPSHOT.jar
```

验证 Nacos 服务注册在线：

- 控制台查看：打开 `http://localhost:8848/nacos`，进入「服务管理 -> 服务列表」，确认 `coffee-gateway`、`coffee-order`、`coffee-coupon` 均已注册且健康实例数为 `1`。
- 命令行查看：

```bash
curl -s "http://127.0.0.1:8848/nacos/v1/ns/service/list?pageNo=1&pageSize=10"
```

### 4. 通过网关验证连通性

```bash
# 验证订单服务路由 (/order/** -> lb://coffee-order)
curl -i http://localhost:8080/order/health

# 验证优惠券服务路由 (/coupon/** -> lb://coffee-coupon)
curl -i http://localhost:8080/coupon/health
```

预期返回 `HTTP/1.1 200 OK` 及如下格式的 JSON：

```json
{"code":200,"message":"success","data":{"service":"coffee-order","port":"8081","status":"UP"},"timestamp":1734779000000}
```

```json
{"code":200,"message":"success","data":{"service":"coffee-coupon","port":"8082","status":"UP"},"timestamp":1734779000000}
```

---

## 停止与清理

```bash
# 仅停止并移除容器（保留命名数据卷）
docker compose down

# 停止并清空本项目独立的 4 个命名数据卷
docker compose down -v
```
