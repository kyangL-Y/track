# ProjectPilot 宝塔内测部署（旁路不影响现网）

适用场景：服务器上已经有现网后端（例如 `http://152.136.232.58`），本次只做内测旁路部署，避免端口/站点冲突。

内测访问目标：

- 前端：`http://<server-ip>:18000`
- 后端：仅本机回环 `http://127.0.0.1:18080`（由 Nginx 反代，不对公网暴露）

本仓库已生成本次发布产物（推荐直接上传目录，无需压缩）：

- 前端：`release/2026-02-14/upload/frontend-dist/`
- 后端：`release/2026-02-14/upload/backend/project-pilot-backend-1.0.0.jar`

可选：压缩包版本（如你更习惯上传 zip 再解压）：

- 前端：`release/2026-02-14/projectpilot-frontend-dist-2026-02-14.zip`
- 后端：`release/2026-02-14/projectpilot-backend-jar-2026-02-14.zip`

## 1. 放通安全组/防火墙

- 云厂商安全组：放通 `18000/TCP`
- 宝塔面板安全：放通 `18000`（如有）
- 不要放通 `18080`（后端仅监听 `127.0.0.1`）

建议：安全组只允许内测同事出口 IP 访问 `18000`。

## 2. 上传发布产物（两种方式任选其一）

在宝塔「文件」里操作即可（或用 scp/ftp）。

推荐目录：

- 前端站点目录：`/www/wwwroot/projectpilot-test-frontend/dist/`
- 后端目录：`/www/wwwroot/projectpilot-test-backend/`

方式 A：直接上传目录/文件（推荐）

1. 将本地 `release/2026-02-14/upload/frontend-dist/` 的内容上传到服务器目录：`/www/wwwroot/projectpilot-test-frontend/dist/`
2. 将本地 `release/2026-02-14/upload/backend/project-pilot-backend-1.0.0.jar` 上传到服务器目录：`/www/wwwroot/projectpilot-test-backend/`

方式 B：上传 zip 后解压

1. 上传 `projectpilot-frontend-dist-2026-02-14.zip` 到 `/www/wwwroot/projectpilot-test-frontend/` 并解压得到 `dist/`
2. 上传 `projectpilot-backend-jar-2026-02-14.zip` 到 `/www/wwwroot/projectpilot-test-backend/` 并解压得到 jar

最终你需要看到：

- 前端：`/www/wwwroot/projectpilot-test-frontend/dist/index.html`、`assets/` 等
- 后端：`/www/wwwroot/projectpilot-test-backend/project-pilot-backend-1.0.0.jar`

## 3. 后端（宝塔「Java 项目」）

### 3.0 JDK 版本要求（重要）

本后端基于 Spring Boot 3（Java 17+）。服务器若仍在用 Java 7/8，会出现类似错误：

`java.lang.UnsupportedClassVersionError ... class file version 61.0`

解决：为该 Java 项目安装并使用 Java 17（不要用系统默认的 Java 7/8 去启动）。

如果你当前看到的是：

```bash
java -version
# java version "1.7.0_80"
```

那就必须先装 Java 17。

### 3.0.1 OpenCloudOS 安装 Java 17（在服务器宝塔终端执行）

先确认系统与包管理器：

```bash
cat /etc/os-release
command -v dnf || command -v yum
```

安装 OpenJDK 17（优先 dnf，没有就 yum）：

```bash
dnf install -y java-17-openjdk java-17-openjdk-devel || yum install -y java-17-openjdk java-17-openjdk-devel
```

确认 Java 17 可用（常见路径在 `/usr/lib/jvm`）：

```bash
ls -1 /usr/lib/jvm
/usr/lib/jvm/java-17-openjdk/bin/java -version
```

如果上面的路径不存在，用以下命令定位 Java 17 的 `java`：

```bash
find /usr/lib/jvm -type f -name java 2>/dev/null
```

### 3.1 新建 Java 项目

- 项目类型：Jar
- JDK：17（Spring Boot 3 要求 Java 17）
- Jar 路径：`/www/wwwroot/projectpilot-test-backend/project-pilot-backend-1.0.0.jar`
- 启动参数（建议）：

```bash
--spring.profiles.active=prod --server.address=127.0.0.1 --server.port=18080
```

说明：

- `--server.address=127.0.0.1`：避免把后端端口暴露到公网
- `--server.port=18080`：避免与现网 `8080` 或其他服务冲突

### 3.2 环境变量（生产 profile 必填）

后端 `application-prod.yml` 要求敏感配置通过环境变量注入。至少需要：

- 数据库：
  - `DB_URL`
  - `DB_USERNAME`
  - `DB_PASSWORD`
- JWT：
  - `JWT_SECRET`（建议 >= 32 字符）
- AI（要测 AI 建议则必填）：
  - `DASHSCOPE_API_KEY`
- COS（如用到附件上传下载则必填）：
  - `COS_SECRET_ID`
  - `COS_SECRET_KEY`
  - `COS_BUCKET`

可选：

- `SERVER_PORT`（本方案用启动参数覆盖为 18080，可不填）
- `CORS_ALLOWED_ORIGINS`（本方案前后端同源 + Nginx 反代，一般不需要改）

重要：

- 若你的 MySQL 有 IP 白名单，必须把服务器公网 IP（如 `152.136.232.58`）加到白名单，否则后端会启动失败或运行时报错。

## 4. 前端（Nginx 新端口 18000）

在宝塔「网站」中新建一个站点（用于内测），然后修改 Nginx 配置，确保监听 `18000`。

核心 Nginx 配置（把 root 改成你的实际路径）：

```nginx
server {
  listen 18000;
  server_name _;

  root /www/wwwroot/projectpilot-test-frontend/dist;
  index index.html;

  client_max_body_size 25m;

  # Vue Router history 模式
  location / {
    try_files $uri $uri/ /index.html;
  }

  # API 反代到本机后端
  location /api/ {
    proxy_pass http://127.0.0.1:18080;
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_set_header X-Forwarded-Proto $scheme;
  }
}
```

修改后重载 Nginx。

## 5. 验证

### 5.1 浏览器验证

访问：`http://<server-ip>:18000`

### 5.2 服务器本机验证（宝塔终端）

后端存活（未带 token 返回 401/403 也算在线）：

```bash
curl -i http://127.0.0.1:18080/api/auth/me
```

前端资源：

```bash
curl -I http://127.0.0.1:18000/
```

## 6. 回滚（旁路方案）

旁路部署的回滚最简单：

1. 宝塔 Java 项目里停止该测试后端（18080）
2. 删除/下线 Nginx `18000` 的站点或移除对应 server 块

现网 `152.136.232.58` 的原后端与站点不受影响。
