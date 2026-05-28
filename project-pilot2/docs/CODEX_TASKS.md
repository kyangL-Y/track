# ProjectPilot — Codex 任务清单

> 项目路径：`E:\project_tracking\project-pilot`
> 技术栈：Spring Boot 3.2 / Java 17 / MyBatis-Plus / Vue 3.4 / Vite / Tailwind CSS
> 当前状态：后端 mvn test ✅ 前端 npm test ✅ vite build ✅（Smoke：2026-02-24 ✅）

---

## 任务 1：通知系统持久化（P0）

**问题：** `SmartNotificationServiceImpl` 用 `ConcurrentHashMap` 存通知，重启丢失。

**目标：** 将通知存入数据库。

### 1.1 创建 notifications 表

文件：`backend/src/main/resources/sql/13_notifications.sql`

```sql
CREATE TABLE IF NOT EXISTS `notifications` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `user_id` BIGINT NOT NULL,
  `type` VARCHAR(50) NOT NULL,
  `title` VARCHAR(200) NOT NULL,
  `content` TEXT,
  `data` JSON,
  `is_read` TINYINT DEFAULT 0,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `deleted` TINYINT DEFAULT 0,
  INDEX `idx_user_read` (`user_id`, `is_read`),
  INDEX `idx_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

### 1.2 创建 Notification entity

文件：`backend/src/main/java/com/projectpilot/entity/Notification.java`

字段：`id`, `userId`, `type`, `title`, `content`, `data`(Map, JacksonTypeHandler), `isRead`(Boolean), `createdAt`, `deleted`(TableLogic)

### 1.3 创建 NotificationMapper

文件：`backend/src/main/java/com/projectpilot/mapper/NotificationMapper.java`

继承 `BaseMapper<Notification>`，额外方法：
- `countUnread(@Param("userId") Long userId)` — `SELECT COUNT(*) WHERE user_id=#{userId} AND is_read=0 AND deleted=0`

### 1.4 改造 SmartNotificationServiceImpl

文件：`backend/src/main/java/com/projectpilot/service/impl/SmartNotificationServiceImpl.java`

改动：
- 注入 `NotificationMapper notificationMapper`
- `sendNotification()` 方法：构建 `Notification` 对象并 `notificationMapper.insert()`，保留 WebSocket push 逻辑
- `getUserNotifications()` 方法：改为 `notificationMapper.selectList(LambdaQueryWrapper)` 分页查询
- `markAsRead()` / `markAllAsRead()`：改为 `notificationMapper.update()` 更新 `is_read=1`
- `getUnreadCount()`：改为 `notificationMapper.countUnread(userId)`
- 删除 `userNotifications` ConcurrentHashMap 字段

**注意：** 保持接口 `SmartNotificationService` 不变，只改实现。

---

## 任务 2：邮件通知（P1）

**问题：** `WorkflowExecutionServiceImpl` 邮件发送为 log.warn 占位符。

**目标：** 接入 Spring Mail 发送邮件。

### 2.1 添加依赖

文件：`backend/pom.xml`

在 `</dependencies>` 前添加：
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-mail</artifactId>
</dependency>
```

### 2.2 添加配置

文件：`backend/src/main/resources/application-dev.yml`

```yaml
spring:
  mail:
    host: ${MAIL_HOST:smtp.example.com}
    port: ${MAIL_PORT:587}
    username: ${MAIL_USERNAME:}
    password: ${MAIL_PASSWORD:}
    properties:
      mail.smtp.auth: true
      mail.smtp.starttls.enable: true
```

### 2.3 创建 EmailService

文件：`backend/src/main/java/com/projectpilot/service/impl/EmailServiceImpl.java`

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailServiceImpl {
    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String from;

    @Async
    public void sendSimple(String to, String subject, String text) {
        if (mailSender == null || from.isBlank()) {
            log.warn("邮件服务未配置，跳过发送: to={}, subject={}", to, subject);
            return;
        }
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(from);
        msg.setTo(to);
        msg.setSubject(subject);
        msg.setText(text);
        mailSender.send(msg);
    }
}
```

### 2.4 替换占位符

文件：`backend/src/main/java/com/projectpilot/service/impl/WorkflowExecutionServiceImpl.java`

找到 `log.warn("邮件发送功能需要配置...")` 的位置，替换为调用 `emailService.sendSimple()`。

---

## 任务 3：Redis 缓存（P0）

**问题：** 项目列表、健康分、AI建议每次都查DB，高并发下性能差。

**目标：** 关键接口加 Redis 缓存。

### 3.1 添加依赖

文件：`backend/pom.xml`

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>
```

### 3.2 添加配置

文件：`backend/src/main/resources/application-dev.yml`

```yaml
spring:
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASSWORD:}
      timeout: 3000ms
```

### 3.3 创建 CacheConfig

文件：`backend/src/main/java/com/projectpilot/config/CacheConfig.java`

```java
@Configuration
@EnableCaching
public class CacheConfig extends CachingConfigurerSupport {
    @Bean
    @Override
    public CacheManager cacheManager() { /* RedisCacheManager + JSON serializer */ }

    @Bean
    @Override
    public CacheErrorHandler errorHandler() { /* 缓存异常降级，不影响主流程 */ }
}
```

补充说明：
- `CacheErrorHandler` 需要通过 `CachingConfigurerSupport#errorHandler()`（或实现 `CachingConfigurer`）注册，**仅声明一个 `@Bean CacheErrorHandler` 不一定会被缓存切面使用**。
- Redis value serializer 使用 `GenericJackson2JsonRedisSerializer` 并注册 `JavaTimeModule`，避免 `LocalDate/LocalDateTime` 序列化问题。

### 3.4 加缓存注解

以下方法加 `@Cacheable`，对应 `@CacheEvict` 在写操作上：

| 文件 | 方法 | 缓存key |
|------|------|---------|
| `ProjectServiceImpl.getProjectDetail()` | `@Cacheable("project")` | `#id` |
| `ProjectHealthServiceImpl.computeProjectHealth()` | `@Cacheable("health")` | `#projectId` |
| `ProjectServiceImpl.updateProject()` | `@CacheEvict("project")` | `#id` |

**推荐实现：** 不要对“会落库/有副作用”的方法直接加 `@Cacheable`。可拆分为：
- `calculateProjectHealth()`：负责写入历史记录（落库）
- `computeProjectHealth()`：纯计算 + 缓存复用（不落库）

**注意：** Redis 不可用时不能影响主流程，用 `try-catch` 降级或配置 `spring.cache.type=none` 作为 fallback。

---

## 任务 4：前端虚拟滚动（P0）

**问题：** 任务列表和 SmartTable 数据量大时渲染卡顿。

**目标：** 任务列表表格视图加虚拟滚动。

### 4.1 安装依赖

```bash
cd frontend && npm install @tanstack/vue-virtual
```

### 4.2 改造任务列表表格视图

文件：`frontend/src/views/tasks/List.vue`

找到表格视图的 `v-for="task in filteredTasks"` 循环（约第 220 行附近），用 `useVirtualizer` 替换：

```js
import { useVirtualizer } from '@tanstack/vue-virtual'

const parentRef = ref(null)
const virtualizer = useVirtualizer({
  count: computed(() => filteredTasks.value.length),
  getScrollElement: () => parentRef.value,
  estimateSize: () => 48,
  overscan: 5,
})
```

模板中用 `virtualizer.getVirtualItems()` 渲染，容器设 `position: relative; height: {virtualizer.getTotalSize()}px`。

---

## 任务 5：Hocuspocus URL 配置化（P1）

**问题：** `BlockEditor.vue` 中 Hocuspocus URL 硬编码 `ws://localhost:1234`。

**目标：** 从环境变量读取。

### 5.1 添加环境变量

文件：`frontend/.env.development`（若不存在则创建）

```
VITE_HOCUSPOCUS_URL=ws://localhost:1234
```

文件：`frontend/.env.production`

```
VITE_HOCUSPOCUS_URL=wss://your-domain.com/hocuspocus
```

### 5.2 修改 BlockEditor.vue

文件：`frontend/src/components/document/BlockEditor.vue`

找到 `url: props.collaborationUrl` 或 `'ws://localhost:1234'`，改为：

```js
url: props.collaborationUrl || import.meta.env.VITE_HOCUSPOCUS_URL || 'ws://localhost:1234',
```

---

## 任务 6：前端 axios 统一（P2）

**问题：** 存在两套 axios 实例：
- `src/utils/request.js` — 解包 `{code, data}` 信封
- `src/api/index.js` — 直接返回 `response.data`

**目标：** 统一为一套，消除混乱。

### 方案

1. 在 `src/api/index.js` 顶部，将 `api` 实例改为复用 `src/utils/request.js` 的实例：

```js
import request from '@/utils/request'
const api = request
```

2. 检查 `src/api/index.js` 中所有 API 方法，确认响应处理与 `request.js` 的解包逻辑兼容（`request.js` 返回 `res.data`，即已解包的业务数据）。

3. 删除 `src/api/index.js` 中重复的 axios 配置代码。

**注意：** 改动前先运行 `npm test` 确认现有测试通过，改动后再次运行确认无回归。

---

## 任务 7：首次访问暗色模式检测（P2）

**问题：** 首次访问时忽略系统暗色模式偏好。

**目标：** 首次访问时读取 `prefers-color-scheme`。

文件：`frontend/src/components/Header.vue`

找到 `onMounted` 中的暗色模式初始化逻辑（约第 408 行），改为：

```js
onMounted(() => {
  const saved = localStorage.getItem('dark_mode')
  const prefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches
  const shouldDark = saved !== null ? saved === '1' : prefersDark
  if (shouldDark) {
    isDarkMode.value = true
    document.documentElement.classList.add('dark')
  }
  document.addEventListener('click', handleClickOutside)
})
```

---

## 验收标准

每个任务完成后必须满足：

1. `cd backend && mvn test` → `Tests run: 90+, Failures: 0`
2. `cd frontend && npm test` → 所有测试通过
3. `cd frontend && npm run build` → `✓ built`
4. 新增代码有对应单元测试（任务1、2、3需要）

---

## 当前完成情况（自动更新）

- 任务 1 ✅ 通知系统持久化：表 + Entity/Mapper + 服务实现 + 单测
- 任务 2 ✅ 邮件通知：Spring Mail 接入 + 未配置降级
- 任务 3 ✅ Redis 缓存：CacheConfig + 关键接口缓存 + 不可用降级 + 写操作驱逐覆盖
- 任务 4 ✅ 前端虚拟滚动：任务列表表格视图虚拟化
- 任务 5 ✅ Hocuspocus URL 配置化：env + 组件读取
- 任务 6 ✅ axios 统一：复用 `src/utils/request.js`，兼容非信封与下载流
- 任务 7 ✅ 首访暗色模式：优先读取系统偏好

功能冒烟测试：见 `docs/SMOKE_TESTS.md`（2026-02-23 已通过；`scripts/smoke-test.ps1` 支持自动使用云 DB 环境变量）

---

## 注意事项

- **不要修改现有测试文件**，除非测试本身有 bug
- **不要引入未在 pom.xml / package.json 中声明的依赖**
- **Redis / Mail 不可用时必须降级**，不能让主流程崩溃
- **任务1改造 SmartNotificationServiceImpl 时**，保持 `SmartNotificationService` 接口签名不变
- **任务3加缓存时**，`@CacheEvict` 必须覆盖所有写操作，避免脏数据
