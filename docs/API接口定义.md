# API 接口定义

本文档列出了 Glosc Nutri 后端提供的核心 API 接口及其请求/响应规范。

## 1. 认证模块 (Authentication)

### 1.1 用户注册
*   **Endpoint:** `POST /api/auth/register`
*   **Body:** `{ "email": "...", "password": "...", "nickname": "..." }`
*   **Response:** `201 Created`

### 1.2 用户登录
*   **Endpoint:** `POST /api/auth/login`
*   **Body:** `{ "email": "...", "password": "..." }`
*   **Response:** `{ "token": "...", "user": { ... } }`

---

## 2. AI 饮食识别 (AI Vision)

### 2.1 图像分析
*   **Endpoint:** `POST /api/vision/analyze`
*   **Auth Required:** Yes
*   **Body:** 
    ```json
    {
      "image": "base64_string_or_url"
    }
    ```
*   **Response:** 
    ```json
    {
      "success": true,
      "data": {
        "items": [
          { "name": "蓝莓", "calories": 40, "protein": 0.5, "fat": 0.1, "carbs": 10.1 },
          { "name": "燕麦", "calories": 150, "protein": 5, "fat": 2, "carbs": 25 }
        ],
        "suggestion": "营养均衡，建议加一点蛋白质"
      }
    }
    ```

---

## 3. 饮食记录管理 (Food Logs)

### 3.1 获取今日记录
*   **Endpoint:** `GET /api/logs/daily?date=2024-05-20`
*   **Auth Required:** Yes
*   **Response:** `Array<FoodLog>`

### 3.2 提交饮食记录 (确认 AI 结果)
*   **Endpoint:** `POST /api/logs`
*   **Auth Required:** Yes
*   **Body:** `FoodLog Schema`
*   **Response:** `{ "id": "...", "healthScore": 85 }`

### 3.3 删除记录
*   **Endpoint:** `DELETE /api/logs/:id`
*   **Response:** `204 No Content`

---

## 4. 统计与仪表盘 (Dashboard & Statistics)

### 4.1 获取汇总数据 (周/月)
*   **Endpoint:** `GET /api/stats/summary`
*   **Query Params:** `period=week|month`
*   **Response:** 
    ```json
    {
      "period": "week",
      "avgCalories": 1850,
      "completionRate": 0.95,
      "trends": [ { "date": "...", "value": 1800 }, ... ]
    }
    ```

---

## 5. 身体档案管理 (Profile)

### 5.1 更新身体数据
*   **Endpoint:** `PATCH /api/user/profile`
*   **Body:** `{ "weight": 70, "activityLevel": "active" }`
*   **Response:** `200 OK`

---

## 接口规范说明
1.  **全局前缀:** 所有 API 均以 `/api` 开头。
2.  **错误处理:** 统一返回 JSON 格式错误。
    *   `400 Bad Request`: 参数校验失败。
    *   `401 Unauthorized`: 令牌无效或过期。
    *   `500 Internal Server Error`: 服务器内部错误。
    ```json
    { "error": true, "message": "详细错误信息" }
    ```
3.  **速率限制:** AI 接口对免费用户进行次数限制 (Rate Limiting)。
