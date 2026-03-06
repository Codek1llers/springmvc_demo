# 智慧教学平台

基于 Spring Boot + Vue 3 + MySQL + Redis + MinIO 的智慧教学平台

## 📚 项目文档

所有详细文档已整理到 `docs/` 目录，按功能模块分类：

### 核心文档
1. **[项目部署指南](docs/01-项目部署指南.md)** - 环境配置、数据库设置、快速启动
2. **[作业管理模块](docs/02-作业管理模块文档.md)** - 作业功能、附件上传、批改授权
3. **[实验管理模块](docs/03-实验管理模块文档.md)** - 代码执行、Judge0集成
4. **[API接口文档](docs/04-API接口文档.md)** - 完整的后端接口说明
5. **[UI设计规范](docs/05-UI界面设计规范.md)** - 颜色、间距、组件样式标准
6. **[问题修复记录](docs/06-问题修复记录.md)** - 常见问题及解决方案

---

## ✨ 功能特性

### 已实现功能：
- 用户登录/注册
- JWT 认证
- 主框架布局
- 个人信息管理

🚧 **后端接口已就绪**（待前端实现）：
- 课程管理、班级管理、作业管理、题库管理、考试管理、知识图谱、实验管理、AI助教

## 技术栈

**后端**：Spring Boot 3.2.0 + Spring Data JPA + JWT + MySQL + Redis + MinIO  
**前端**：Vue 3 + Element Plus + Vue Router + Pinia + Axios

## 快速开始

### 方式一：在 IDEA 中启动（推荐）

1. **配置数据库**
   - 启动 MySQL 服务
   - 在 MySQL Workbench 中执行 `setup_database.sql` 创建数据库
   - 编辑 `backend/src/main/resources/application.yml`，修改数据库密码（第9行）

2. **启动后端**
   - 在 IDEA 中打开 `SmartTeachingPlatformApplication.java`
   - 点击左侧绿色三角形 ▶️ 启动按钮
   - 等待看到 "Started SmartTeachingPlatformApplication"

3. **启动前端**
   ```bash
   cd frontend
   npm install  # 首次运行需要
   npm run dev
   ```

4. **访问系统**
   - 前端：http://localhost:3000
   - 后端API：http://localhost:8080/api

### 方式二：使用 Docker

```bash
# 启动所有服务
docker-compose up -d

# 停止所有服务
docker-compose down
```

访问：http://localhost

## 数据库配置

### 1. 创建数据库

在 MySQL Workbench 中执行 `setup_database.sql`：

```sql
CREATE DATABASE IF NOT EXISTS teaching_platform 
DEFAULT CHARACTER SET utf8mb4 
COLLATE utf8mb4_unicode_ci;
```

### 2. 配置连接信息

编辑 `backend/src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://127.0.0.1:3306/teaching_platform?...
    username: root
    password: 123456  # 修改为您的MySQL密码
```

### 3. 创建管理员账号（可选）

后端启动后，表结构会自动创建。如需创建管理员账号：

```sql
USE teaching_platform;
INSERT INTO users (username, password, role, real_name, create_time, update_time) 
VALUES ('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iwK8p6/2e', 'ADMIN', '系统管理员', NOW(), NOW());
```

**默认管理员账号**：`admin` / `admin123`

## 项目结构

```
smart-teaching-platform/
├── backend/              # Spring Boot后端
│   ├── src/main/java/   # Java源码
│   └── src/main/resources/application.yml  # 配置文件
├── frontend/            # Vue前端
│   ├── src/             # 前端源码
│   └── package.json     # 依赖配置
├── setup_database.sql   # 数据库初始化脚本
├── docker-compose.yml   # Docker编排（可选）
└── README.md            # 本文件
```

## 常见问题

### 1. 数据库连接失败
- 确保 MySQL 服务已启动
- 检查数据库密码是否正确
- 确认数据库 `teaching_platform` 已创建

### 2. 端口被占用
- 后端默认端口：8080（可在 `application.yml` 中修改）
- 前端默认端口：3000（可在 `vite.config.js` 中修改）

### 3. 前端无法连接后端
- 确保后端服务已启动
- 检查 `frontend/vite.config.js` 中的代理配置

### 4. npm install 很慢
使用国内镜像：
```bash
npm config set registry https://registry.npmmirror.com
```

## 开发说明

### 添加新功能模块

1. 在 `frontend/src/router/index.js` 中添加路由
2. 在 `frontend/src/layouts/MainLayout.vue` 中添加菜单项
3. 创建对应的 Vue 页面组件
4. 调用已有的后端接口（所有接口已实现）

### 后端接口列表

- `/api/auth/login` - 登录
- `/api/auth/teacher/register` - 教师注册
- `/api/courses` - 课程管理
- `/api/classes` - 班级管理
- `/api/assignments` - 作业管理
- `/api/questions` - 题库管理
- `/api/exams` - 考试管理
- `/api/knowledge` - 知识图谱
- `/api/experiments` - 实验管理
- `/api/ai` - AI助教

## License

MIT
