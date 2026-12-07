# 林州家乡特产交易平台

新乡工程学院《Java Web 应用开发》课程设计 **选题一：家乡特色产品交易平台**
特产地区：河南省安阳市林州市

## 一、技术栈

| 层次 | 技术 |
| --- | --- |
| 后端 | Spring Boot 3.5.6、MyBatis-Plus 3.5.9、JJWT 0.12.6、SpringDoc 2.8.9 |
| 数据库 | MySQL 8.0（库名 `linzhou_mall`，12 张表） |
| 前端 | Vue 3、Vite 6、Element Plus、Pinia、Vue Router、Axios |
| 构建 | Maven 多模块（common / dao / service / web）、Node 22 |

## 二、目录结构

```
linzhou-mall
├─ db/schema.sql          建库建表 + 种子数据（12 表、20 个商品；线上库已扩充到 30 个）
├─ linzhou-common         通用模块：R、ResultCode、BusinessException、UserContext、JwtUtil、PasswordUtil、DTO/VO
├─ linzhou-dao            持久层：12 个实体 + 12 个 Mapper
├─ linzhou-service        业务层：认证、商品、购物车、地址、订单、评价、收藏、统计
├─ linzhou-web            Web 层：启动类、配置、拦截器、全局异常、10 个 Controller
├─ frontend               前端工程：15 个页面（public/products 30 张实拍图、public/banners 3 张太行风景图）
├─ docs                   需求规格说明书、数据库设计说明书、部署说明、运行截图
└─ 启动系统.bat           一键启动（MySQL → 后端 → 前端 → 打开浏览器）
```

> 目录/数据规模、部署到生产（Nginx + jar）的具体步骤见 `docs/部署说明.md`。

## 三、启动步骤

### 1. 准备数据库

```bash
# 启动本机 MySQL（示例端口 3307）
mysql -h 127.0.0.1 -P 3307 -u root < db/schema.sql
# 授权业务账号（若已存在可跳过）
# GRANT ALL ON linzhou_mall.* TO 'eshop'@'127.0.0.1';
```

数据库连接配置在 `linzhou-web/src/main/resources/application.yml`，默认
`jdbc:mysql://127.0.0.1:3307/linzhou_mall`，账号 `eshop / 123456`，如与本机不同请自行修改。

### 2. 启动后端（端口 8081）

```bash
set JAVA_HOME=C:\Users\35772\.jdks\ms-17.0.20.1
mvnw.cmd -DskipTests package
java -jar linzhou-web\target\linzhou-web-1.0.0.jar
```

接口文档：<http://localhost:8081/doc.html>

### 3. 启动前端（端口 5173）

```bash
cd frontend
npm install
npm run dev
```

访问 <http://localhost:5173>，Vite 已把 `/api` 代理到 `127.0.0.1:8081`。

## 四、测试账号

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| admin | 123456 | 管理员（可进后台） |
| lz001 | 123456 | 普通用户 |
| lz002 | 123456 | 普通用户 |

## 五、功能概览

- 游客：首页轮播、分类、热销推荐、商品列表（搜索/分类/排序/分页）、商品详情与评价
- 用户：注册登录、购物车、下单、模拟支付、订单列表/详情、取消订单、确认收货、收货地址、收藏、评价、个人中心
- 管理员：数据看板（用户数/商品数/订单数/销售额/今日订单/状态分布/热销 Top5）、商品增删改查与上下架、订单查询与发货

订单状态：0 待付款 → 1 待发货 → 2 待收货 → 3 已完成，0 可转 4 已取消（回补库存）。

## 六、接口统计

共 40 个 REST 接口，统一返回 `{code, message, data}`；除认证接口与商品/分类/轮播/商品评价的 GET 查询外均需
`Authorization: Bearer <token>`。完整清单见《需求规格说明书》第 6 章。

## 七、配套文档

- `docs/林州家乡特产交易平台_需求规格说明书_v1.0.docx`
- `docs/林州家乡特产交易平台_数据库设计说明书_v1.0.docx`
- `docs/screenshot-home2.png`、`screenshot-products.png`、`screenshot-detail.png`（运行截图）