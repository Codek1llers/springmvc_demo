# 智慧教学平台 - API接口文档

本文档提供完整的后端API接口说明，包括请求格式、响应格式和使用示例。

---

## 📋 基础信息

- **基础URL**: `http://localhost:8080/api`
- **认证方式**: JWT Token（在请求头中添加 `Authorization: Bearer {token}`）
- **数据格式**: JSON
- **字符编码**: UTF-8

---

## 🔐 通用响应格式

### 成功响应
```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

### 失败响应
```json
{
  "code": 400,
  "message": "错误描述",
  "data": null
}
```

### 常见状态码
- **200**: 操作成功
- **400**: 请求参数错误
- **401**: 未登录或Token失效
- **403**: 无权限访问
- **404**: 资源不存在
- **500**: 服务器内部错误

---

## 1️⃣ 认证模块 (AuthController)

### 1.1 用户登录
- **接口**: `POST /auth/login`
- **权限**: 无需认证
- **请求体**:
```json
{
  "username": "admin",
  "password": "admin123"
}
```
- **响应**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "user": {
      "id": 1,
      "username": "admin",
      "role": "ADMIN",
      "realName": "系统管理员"
    }
  }
}
```

### 1.2 教师注册
- **接口**: `POST /auth/teacher/register`
- **权限**: 无需认证
- **请求体**:
```json
{
  "username": "teacher01",
  "password": "123456",
  "realName": "张老师",
  "email": "teacher@example.com",
  "phone": "13800138000",
  "teacherId": "T001"
}
```

### 1.3 学生注册
- **接口**: `POST /auth/student/register`
- **权限**: 无需认证
- **请求体**:
```json
{
  "username": "student01",
  "password": "123456",
  "realName": "张三",
  "studentId": "20240001"
}
```

---

## 2️⃣ 用户管理 (UserController)

### 2.1 获取用户列表
- **接口**: `GET /users`
- **权限**: 需要认证
- **参数**: 
  - `role` (可选): ADMIN/TEACHER/STUDENT
- **响应**: 用户列表

### 2.2 获取用户详情
- **接口**: `GET /users/{id}`
- **权限**: 需要认证

### 2.3 更新用户信息
- **接口**: `PUT /users/{id}`
- **权限**: 需要认证
- **请求体**: 用户信息对象

### 2.4 修改密码
- **接口**: `POST /users/change-password`
- **权限**: 需要认证
- **请求体**:
```json
{
  "oldPassword": "123456",
  "newPassword": "654321"
}
```

### 2.5 批量创建学生
- **接口**: `POST /users/batch-create-students`
- **权限**: 需要认证（教师/管理员）
- **请求体**: 学生信息数组

---

## 3️⃣ 课程管理 (CourseController)

### 3.1 获取课程列表
- **接口**: `GET /courses`
- **权限**: 需要认证
- **参数**:
  - `name` (可选): 课程名称（模糊搜索）
  - `teacherId` (可选): 教师ID
- **响应**: 课程列表

### 3.2 获取课程详情
- **接口**: `GET /courses/{id}`
- **权限**: 需要认证

### 3.3 创建课程
- **接口**: `POST /courses`
- **权限**: 需要认证（教师）
- **请求体**:
```json
{
  "name": "Java程序设计",
  "description": "课程介绍（富文本）",
  "syllabus": "课程大纲（富文本）",
  "teacher": {
    "id": 1
  },
  "status": "PUBLISHED"
}
```

### 3.4 更新课程
- **接口**: `PUT /courses/{id}`
- **权限**: 需要认证（教师）

### 3.5 删除课程
- **接口**: `DELETE /courses/{id}`
- **权限**: 需要认证（教师）

---

## 4️⃣ 班级管理 (ClassController)

### 4.1 获取班级列表
- **接口**: `GET /classes`
- **权限**: 需要认证

### 4.2 获取班级详情
- **接口**: `GET /classes/{id}`
- **权限**: 需要认证

### 4.3 创建班级
- **接口**: `POST /classes`
- **权限**: 需要认证（教师）
- **请求体**:
```json
{
  "name": "2024级计算机1班",
  "grade": "2024",
  "major": "计算机科学",
  "teacher": {
    "id": 1
  }
}
```

### 4.4 添加学生到班级
- **接口**: `POST /classes/{id}/students`
- **权限**: 需要认证（教师）
- **请求体**: 
```json
{
  "studentId": 1
}
```

### 4.5 从班级移除学生
- **接口**: `DELETE /classes/{id}/students/{studentId}`
- **权限**: 需要认证（教师）

---

## 5️⃣ 作业管理 (AssignmentController)

### 5.1 获取作业列表
- **接口**: `GET /assignments`
- **权限**: 需要认证
- **参数**:
  - `courseId` (可选): 课程ID
  - `classId` (可选): 班级ID

### 5.2 获取作业详情
- **接口**: `GET /assignments/{id}`
- **权限**: 需要认证

### 5.3 创建作业
- **接口**: `POST /assignments`
- **权限**: 需要认证（教师）
- **请求体**:
```json
{
  "title": "Java基础作业1",
  "description": "作业要求（富文本）",
  "course": { "id": 1 },
  "classEntity": { "id": 1 },
  "deadline": "2024-12-31T23:59:59"
}
```

### 5.4 提交作业
- **接口**: `POST /assignments/{id}/submit`
- **权限**: 需要认证（学生）
- **请求体**:
```json
{
  "content": "作业内容",
  "attachments": "[\"文件URL1\", \"文件URL2\"]"
}
```

### 5.5 批改作业
- **接口**: `PUT /assignments/submissions/{submissionId}/grade`
- **权限**: 需要认证（教师）
- **请求体**:
```json
{
  "score": 85,
  "comment": "完成得很好"
}
```

### 5.6 授权批改
- **接口**: `POST /assignments/{id}/authorize-grading`
- **权限**: 需要认证（作业创建者）
- **请求体**:
```json
{
  "teacherId": 2
}
```

### 5.7 取消授权
- **接口**: `DELETE /assignments/{id}/authorize-grading/{teacherId}`
- **权限**: 需要认证（作业创建者）

### 5.8 文件上传
- **接口**: `POST /assignments/upload`
- **权限**: 需要认证
- **请求**: multipart/form-data
- **响应**:
```json
{
  "code": 200,
  "data": {
    "url": "http://localhost:8080/uploads/files/xxx.pdf"
  }
}
```

---

## 6️⃣ 题库管理 (QuestionController)

### 6.1 获取题目列表
- **接口**: `GET /questions`
- **权限**: 需要认证
- **参数**:
  - `courseId` (可选): 课程ID
  - `type` (可选): SINGLE_CHOICE/MULTIPLE_CHOICE/TRUE_FALSE/FILL_BLANK/SHORT_ANSWER
  - `difficulty` (可选): EASY/MEDIUM/HARD

### 6.2 创建题目
- **接口**: `POST /questions`
- **权限**: 需要认证（教师）
- **请求体**:
```json
{
  "course": { "id": 1 },
  "type": "SINGLE_CHOICE",
  "content": "题目内容",
  "options": "[\"选项A\", \"选项B\", \"选项C\", \"选项D\"]",
  "answer": "A",
  "explanation": "解析内容",
  "difficulty": "MEDIUM"
}
```

---

## 7️⃣ 考试管理 (ExamController)

### 7.1 获取考试列表
- **接口**: `GET /exams`
- **权限**: 需要认证

### 7.2 创建考试
- **接口**: `POST /exams`
- **权限**: 需要认证（教师）
- **请求体**:
```json
{
  "name": "Java期中考试",
  "course": { "id": 1 },
  "classEntity": { "id": 1 },
  "duration": 120,
  "startTime": "2024-12-01T09:00:00",
  "endTime": "2024-12-01T11:00:00"
}
```

### 7.3 提交考试
- **接口**: `POST /exams/{id}/submit`
- **权限**: 需要认证（学生）
- **请求体**:
```json
{
  "answers": "{\"1\": \"A\", \"2\": \"B\"}",
  "obtainedScore": 85
}
```

---

## 8️⃣ 实验管理 (ExperimentController)

### 8.1 获取实验列表
- **接口**: `GET /experiments`
- **权限**: 需要认证

### 8.2 创建实验
- **接口**: `POST /experiments`
- **权限**: 需要认证（教师）
- **请求体**:
```json
{
  "title": "Java编程实验",
  "description": "实验描述",
  "requirement": "实验要求",
  "course": { "id": 1 },
  "classEntity": { "id": 1 },
  "testCases": "[{\"input\":\"5\",\"expectedOutput\":\"120\"}]"
}
```

### 8.3 提交实验
- **接口**: `POST /experiments/{id}/submit`
- **权限**: 需要认证（学生）
- **请求体**:
```json
{
  "code": "public class Main { ... }",
  "language": "java"
}
```

### 8.4 获取提交记录
- **接口**: `GET /experiments/{id}/my-submission`
- **权限**: 需要认证（学生）

---

## 9️⃣ 知识图谱 (KnowledgeController)

### 9.1 获取章节列表
- **接口**: `GET /knowledge/chapters?courseId={courseId}`
- **权限**: 需要认证

### 9.2 创建章节
- **接口**: `POST /knowledge/chapters`
- **权限**: 需要认证（教师）

### 9.3 获取知识点列表
- **接口**: `GET /knowledge/points?courseId={courseId}`
- **权限**: 需要认证

### 9.4 创建知识点
- **接口**: `POST /knowledge/points`
- **权限**: 需要认证（教师）

---

## 🔟 AI助教 (AIController)

### 10.1 AI对话
- **接口**: `POST /ai/chat`
- **权限**: 需要认证（学生）
- **请求体**:
```json
{
  "message": "请帮我解释一下这个问题",
  "conversationId": 1
}
```

### 10.2 作业解析
- **接口**: `POST /ai/analyze-assignment`
- **权限**: 需要认证（学生）
- **请求体**:
```json
{
  "assignmentId": 1
}
```

---

## 📝 注意事项

1. **认证要求**：
   - 所有需要认证的接口都要在请求头中添加Token
   - Token格式：`Authorization: Bearer {token}`

2. **时间格式**：
   - 使用ISO 8601格式：`2024-12-01T09:00:00`
   - 时区：Asia/Shanghai

3. **富文本内容**：
   - 使用HTML格式存储
   - 前端使用富文本编辑器展示

4. **文件上传**：
   - 支持multipart/form-data格式
   - 单个文件限制：50MB
   - 文件存储：MinIO或本地

5. **JSON字符串字段**：
   - `options`（题目选项）
   - `answers`（考试答案）
   - `testCases`（测试用例）
   - `attachments`（附件列表）

---

## 🔧 接口测试工具推荐

- **Postman**: https://www.postman.com/
- **Apifox**: https://www.apifox.com/
- **浏览器**: 直接访问GET接口

---

**文档版本**：v1.0  
**更新时间**：2026-01-20
