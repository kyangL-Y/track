# ProjectPilot CRM 后端实现总结

**基于 Spring Boot + MyBatis-Plus + MySQL**

## 项目概述

ProjectPilot CRM 后端是从 Krayin CRM (Laravel) 迁移到 Spring Boot 的 Java 实现。项目采用 MyBatis-Plus 作为 ORM 框架，实现了完整的 CRM 核心功能。

## 技术栈

- **框架**: Spring Boot 3.2.2
- **Java 版本**: 17
- **ORM**: MyBatis-Plus 3.5.5
- **数据库**: MySQL 8.0+
- **认证**: JWT (jjwt 0.12.5)
- **工具库**: Lombok, Hutool
- **其他**: 腾讯云 COS, Milvus 向量数据库, 通义千问 AI

## 运行

- 配置文件按环境拆分：
  - `src/main/resources/application.yml`: 公共配置（不放敏感信息）
  - `src/main/resources/application-dev.yml`: 开发环境（支持环境变量覆盖）
  - `src/main/resources/application-prod.yml`: 生产环境（敏感信息必须通过环境变量注入）
- 环境变量模板：`.env.example`

```bash
./scripts/start-dev.ps1
```

PowerShell 里如果直接执行 Maven，请使用：

```powershell
mvn --% spring-boot:run -Dspring-boot.run.profiles=dev
```

## 项目结构

```
backend/
├── src/main/java/com/projectpilot/
│   ├── common/              # 通用类
│   │   ├── Result.java      # 统一响应格式
│   │   └── ResultCode.java  # 响应码定义
│   ├── config/              # 配置类
│   │   ├── SecurityConfig.java
│   │   ├── MyBatisPlusConfig.java
│   │   └── AsyncConfig.java
│   ├── controller/          # 控制器层
│   │   ├── AuthController.java
│   │   ├── PersonController.java
│   │   ├── LeadController.java
│   │   ├── ProductController.java
│   │   ├── QuoteController.java
│   │   ├── OrganizationController.java
│   │   └── ...
│   ├── dto/                 # 数据传输对象
│   ├── entity/              # 实体类
│   │   ├── User.java
│   │   ├── Role.java
│   │   ├── Person.java
│   │   ├── Organization.java
│   │   ├── Lead.java
│   │   ├── LeadSource.java
│   │   ├── LeadType.java
│   │   ├── LeadPipeline.java
│   │   ├── LeadStage.java
│   │   ├── Product.java
│   │   ├── Quote.java
│   │   ├── QuoteItem.java
│   │   ├── Activity.java
│   │   ├── Email.java
│   │   └── Tag.java
│   ├── mapper/              # MyBatis Mapper 接口
│   │   ├── PersonMapper.java
│   │   ├── LeadMapper.java
│   │   ├── ProductMapper.java
│   │   ├── QuoteMapper.java
│   │   └── ...
│   ├── service/             # 服务层接口
│   │   ├── PersonService.java
│   │   ├── LeadService.java
│   │   ├── ProductService.java
│   │   ├── QuoteService.java
│   │   └── OrganizationService.java
│   ├── service/impl/        # 服务层实现
│   │   ├── PersonServiceImpl.java
│   │   ├── LeadServiceImpl.java
│   │   ├── ProductServiceImpl.java
│   │   ├── QuoteServiceImpl.java
│   │   └── OrganizationServiceImpl.java
│   ├── security/            # 安全相关
│   ├── exception/           # 异常处理
│   ├── vo/                  # 视图对象
│   └── ProjectPilotApplication.java
├── src/main/resources/
│   ├── application.yml      # 应用配置
│   └── mapper/              # MyBatis XML 映射文件（可选）
├── src/main/resources/sql/00_init_all.sql # 数据库初始化脚本（权威）
└── pom.xml                  # Maven 配置
```

## 已实现的核心模块

### 1. 认证模块
- **实体**: User, Role
- **功能**:
  - 用户登录/注册
  - JWT Token 认证
  - 角色权限管理

### 2. 客户管理模块
- **实体**: Person, Organization
- **功能**:
  - 客户/联系人 CRUD
  - 组织 CRUD
  - 客户与组织关联
  - 支持 JSON 字段（emails, contact_numbers, address）

### 3. 线索管理模块
- **实体**: Lead, LeadSource, LeadType, LeadPipeline, LeadStage
- **功能**:
  - 线索 CRUD
  - 线索状态管理（进行中/已赢单/已输单）
  - 销售管道和阶段管理
  - 线索来源和类型管理
  - 线索转换功能

### 4. 产品管理模块
- **实体**: Product
- **功能**:
  - 产品 CRUD
  - SKU 管理
  - 库存管理
  - 价格管理

### 5. 报价管理模块
- **实体**: Quote, QuoteItem
- **功能**:
  - 报价 CRUD
  - 报价项管理
  - 支持折扣、税费、调整金额
  - 支持账单地址和发货地址（JSON）

### 6. 活动管理模块
- **实体**: Activity
- **功能**:
  - 活动 CRUD
  - 支持多种活动类型（call, meeting, lunch, task, deadline）
  - 活动调度管理
  - 活动完成状态

### 7. 邮件管理模块
- **实体**: Email
- **功能**:
  - 邮件 CRUD
  - 邮件文件夹管理（inbox, sent, draft, trash, spam）
  - 支持抄送、密送
  - 邮件关联（person, lead）

### 8. 标签模块
- **实体**: Tag
- **功能**:
  - 标签 CRUD
  - 标签颜色管理
  - 用户自定义标签

## API 接口规范

### 统一响应格式

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

### 核心 API 端点

#### 认证 API
- `POST /api/auth/login` - 用户登录
- `POST /api/auth/register` - 用户注册

#### 客户 API
- `GET /api/persons` - 分页查询客户列表
- `GET /api/persons/{id}` - 获取客户详情
- `POST /api/persons` - 创建客户
- `PUT /api/persons/{id}` - 更新客户
- `DELETE /api/persons/{id}` - 删除客户

#### 线索 API
- `GET /api/leads` - 分页查询线索列表
- `GET /api/leads/{id}` - 获取线索详情
- `POST /api/leads` - 创建线索
- `PUT /api/leads/{id}` - 更新线索
- `DELETE /api/leads/{id}` - 删除线索
- `POST /api/leads/{id}/convert` - 转换线索状态

#### 产品 API
- `GET /api/products` - 分页查询产品列表
- `GET /api/products/{id}` - 获取产品详情
- `POST /api/products` - 创建产品
- `PUT /api/products/{id}` - 更新产品
- `DELETE /api/products/{id}` - 删除产品

#### 报价 API
- `GET /api/quotes` - 分页查询报价列表
- `GET /api/quotes/{id}` - 获取报价详情
- `POST /api/quotes` - 创建报价
- `PUT /api/quotes/{id}` - 更新报价
- `DELETE /api/quotes/{id}` - 删除报价

#### 组织 API
- `GET /api/organizations` - 分页查询组织列表
- `GET /api/organizations/{id}` - 获取组织详情
- `POST /api/organizations` - 创建组织
- `PUT /api/organizations/{id}` - 更新组织
- `DELETE /api/organizations/{id}` - 删除组织

## 数据库设计

### 核心表结构

1. **users** - 用户表
2. **roles** - 角色表
3. **persons** - 客户/联系人表
4. **organizations** - 组织表
5. **leads** - 线索表
6. **lead_sources** - 线索来源表
7. **lead_types** - 线索类型表
8. **lead_pipelines** - 销售管道表
9. **lead_stages** - 销售阶段表
10. **products** - 产品表
11. **quotes** - 报价表
12. **quote_items** - 报价项表
13. **activities** - 活动表
14. **emails** - 邮件表
15. **tags** - 标签表

### JSON 字段处理

使用 MyBatis-Plus 的 `JacksonTypeHandler` 处理 JSON 字段：

```java
@TableField(typeHandler = JacksonTypeHandler.class)
private List<String> emails;

@TableField(typeHandler = JacksonTypeHandler.class)
private Map<String, String> address;
```

### 软删除

所有实体都支持软删除：

```java
@TableLogic
private Integer deleted;
```

### 自动填充

使用 MyBatis-Plus 的自动填充功能：

```java
@TableField(fill = FieldFill.INSERT)
private LocalDateTime createdAt;

@TableField(fill = FieldFill.INSERT_UPDATE)
private LocalDateTime updatedAt;
```

## 配置说明

### application.yml

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/project_pilot?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false
    username: root
    password: your_password
    driver-class-name: com.mysql.cj.jdbc.Driver

mybatis-plus:
  configuration:
    map-underscore-to-camel-case: true
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
  global-config:
    db-config:
      id-type: auto
      logic-delete-field: deleted
      logic-delete-value: 1
      logic-not-delete-value: 0

jwt:
  secret: your-256-bit-secret-key-here-please-change-in-production
  expiration: 86400000  # 24小时
```

## 快速开始

### 1. 数据库初始化

```bash
mysql -u root -p < src/main/resources/sql/00_init_all.sql
```

### 2. 修改配置

编辑 `src/main/resources/application.yml`，修改数据库连接信息。

### 3. 启动项目

```bash
mvn spring-boot:run
```

或者使用 IDE 直接运行 `ProjectPilotApplication.java`。

### 4. 访问 API

- API 基础路径: `http://localhost:8080/api`
- 初始化脚本不会插入任何默认用户/默认密码
- 首次使用请先调用 `POST /api/auth/register` 注册账号
- 超级管理员：在数据库中将目标用户的 `users.is_super_admin` 置为 `1`（建议只指定 1 个）

## 待实现功能

### P1 - 重要功能
- [ ] 活动参与者管理
- [ ] 活动文件管理
- [ ] 邮件附件管理
- [ ] 用户组管理
- [ ] 完整的权限控制

### P2 - 辅助功能
- [ ] 属性管理（自定义字段）
- [ ] 仪表盘统计
- [ ] 数据导出

### P3 - 高级功能
- [ ] 邮件模板
- [ ] Webhook
- [ ] 工作流
- [ ] 数据导入
- [ ] 仓库管理
- [ ] Web 表单
- [ ] 营销模块

## 与前端对接

前端项目位于 `frontend/` 目录，使用 Vue 3 + Vite。

### CORS 配置

需要在 Spring Boot 中配置 CORS：

```java
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:5173")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true);
    }
}
```

### 前端 API 配置

前端需要配置 API 基础路径：

```javascript
// frontend/src/api/axios.js
const API_BASE_URL = 'http://localhost:8080/api'
```

## 注意事项

1. **安全性**
   - 生产环境必须修改 JWT secret
   - 建议使用 HTTPS
   - 实现完整的权限控制

2. **性能优化**
   - 添加 Redis 缓存
   - 数据库索引优化
   - 分页查询优化

3. **数据一致性**
   - 使用事务管理
   - 外键约束
   - 数据校验

4. **日志记录**
   - 添加操作日志
   - 异常日志
   - 审计日志

## 开发规范

1. **代码风格**
   - 使用 Lombok 简化代码
   - 遵循 RESTful API 设计规范
   - 统一异常处理

2. **命名规范**
   - 实体类：大驼峰命名
   - 方法名：小驼峰命名
   - 常量：全大写下划线分隔

3. **注释规范**
   - 类和方法添加 JavaDoc
   - 复杂逻辑添加行内注释

## 参考文档

- [API 接口设计规范](./docs/api/API接口设计.md)
- [数据库架构分析](./docs/database/数据库架构分析.md)
- [Spring Boot 官方文档](https://spring.io/projects/spring-boot)
- [MyBatis-Plus 官方文档](https://baomidou.com/)

## 更新日志

### 2026-02-05
- ✅ 完成核心实体类创建（Person, Organization, Lead, Product, Quote, Activity, Email, Tag）
- ✅ 完成 Mapper 接口创建
- ✅ 完成 Service 层实现
- ✅ 完成 Controller 层实现
- ✅ 创建数据库初始化脚本
- ✅ 创建后端实现总结文档

---

**项目状态**: 核心功能已完成，可以开始前后端联调测试。
