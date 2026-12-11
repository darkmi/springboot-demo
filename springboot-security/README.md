# springboot-security

基于 Spring Security + SQLite 的登录授权示例：表单登录、菜单与页面按角色/权限控制，
并提供 JSON 登录与 `@PreAuthorize` 方法级权限 API（页面与 API 双轨并存）。
与 `springboot-shiro` 模块功能对齐，方便对比两套安全框架的实现方式。

## 功能

- 登录页（`/login`），未登录访问任何页面自动重定向到登录页
- SQLite 文件数据库（`security-demo.db`），启动自动建表并幂等初始化演示数据
- 三个菜单：**个人中心** / **用户管理** / **订单管理**
  - 个人中心：登录即可访问
  - 用户管理：需 `user:list` 权限（仅用户 a），越权访问返回 403 页
  - 订单管理：需 `order:list` 权限（仅用户 b），越权访问返回 403 页
- 菜单项按当前用户权限显隐（`MenuAdvice` 注入模板标记）
- URL 级权限规则（`SecurityFilterChain`）拦截越权请求；CSRF 默认开启
- 密码使用 BCrypt 哈希存储
- JSON API：`POST /auth/login` 手动三步认证（authenticate → SecurityContext → 保存 Session），
  `GET /auth/me` 查当前登录人，`GET /api/users`、`GET /api/orders` 演示 `@PreAuthorize`
- API 路径（`/auth/**`、`/api/**`）未登录返回 401 JSON、越权返回 403 JSON；
  页面路径保持 302 登录页 / 403 页；`/auth/**` 豁免 CSRF，页面表单仍受保护

## 演示账号

| 用户名 | 密码   | 角色        | 可访问             |
|--------|--------|-------------|--------------------|
| a      | 123456 | user_admin  | 个人中心、用户管理 |
| b      | 123456 | order_admin | 个人中心、订单管理 |

## 运行

```bash
./gradlew :springboot-security:bootRun
```

访问 <http://localhost:9096>。

## JSON API

统一返回结构 `Result<T>(code, msg, data)`，`code = 0` 成功；HTTP 状态码与 `code` 一致
（401/403 同时体现在状态码和 body 中）。认证靠 Session，curl 用 `-c` 保存 Cookie、`-b` 携带：

| 端点 | 说明 | 权限 |
|------|------|------|
| `POST /auth/login` | JSON 登录，body `{"username":"a","password":"123456"}` | 免登录（且豁免 CSRF） |
| `GET /auth/me` | 当前登录人（用户名 + 权限列表） | 已登录 |
| `GET /api/users` | 用户列表，`@PreAuthorize("hasAuthority('user:list')")` | `user:list` |
| `GET /api/orders` | 订单列表，`@PreAuthorize("hasAuthority('order:list')")` | `order:list` |

```bash
# 1. 未登录访问 API → 401 JSON
curl -i http://localhost:9096/api/users
# {"code":401,"msg":"未登录或会话已过期","data":null}

# 2. 密码错误 → 401（GlobalExceptionHandler 统一处理）
curl -i -X POST http://localhost:9096/auth/login \
     -H "Content-Type: application/json" -d '{"username":"a","password":"wrong"}'
# {"code":401,"msg":"用户名或密码错误","data":null}

# 3. a 登录（-c 把 Cookie 存下来）
curl -c a.txt -X POST http://localhost:9096/auth/login \
     -H "Content-Type: application/json" -d '{"username":"a","password":"123456"}'
# {"code":0,"msg":"登录成功","data":{"username":"a","authorities":["user:list","ROLE_user_admin"]}}

# 4. 会话恢复 + 有权限的 API
curl -b a.txt http://localhost:9096/auth/me
curl -b a.txt http://localhost:9096/api/users          # {"code":0,...} 用户列表

# 5. a 无 order:list 权限 → 403 JSON（@PreAuthorize 拒绝）
curl -i -b a.txt http://localhost:9096/api/orders
# {"code":403,"msg":"没有访问权限","data":null}

# 6. b 登录后反向验证
curl -c b.txt -X POST http://localhost:9096/auth/login \
     -H "Content-Type: application/json" -d '{"username":"b","password":"123456"}'
curl -b b.txt http://localhost:9096/api/orders          # {"code":0,...} 订单列表
curl -i -b b.txt http://localhost:9096/api/users        # 403
```

双轨行为对照：

| 场景 | 页面路径（`/`、`/users`…） | API 路径（`/auth/**`、`/api/**`） |
|------|---------------------------|-----------------------------------|
| 未登录 | 302 重定向 `/login` | 401 JSON |
| 越权 | 转发 `/403` 页 | 403 JSON |
| CSRF | 默认开启（表单带 `_csrf`） | `/auth/**` 豁免（可直接 POST 登录） |
| 登录方式 | 表单 POST `/login`（框架处理） | `POST /auth/login`（Controller 手动认证三步） |

## 数据模型

- `sys_user` / `sys_role` / `sys_user_role` / `sys_role_permission`：用户-角色-权限
- 密码存储为 BCrypt 哈希（自带随机盐；`salt` 列仅为与 shiro 模块表结构一致而保留，固定空串）
- `orders`：订单演示数据，仅订单管理页展示

## 与 shiro 模块的对应关系

| 关注点         | springboot-shiro                      | springboot-security                |
|----------------|---------------------------------------|------------------------------------|
| 认证           | `Subject.login` + 自定义 Realm        | `UserDetailsService` + BCrypt      |
| 页面拦截       | 过滤器链 authc + `@RequiresPermissions` | `SecurityFilterChain` URL 规则   |
| JSON 登录      | —（本系列笔记未涉及）                  | `AuthController` 手动认证三步 + `SecurityContextRepository` |
| 方法级权限     | `@RequiresPermissions`                | `@EnableMethodSecurity` + `@PreAuthorize` |
| 越权处理       | `AuthorizationException` → 403 页     | 页面 403 页 / API 403 JSON（按路径分流） |
| 菜单显隐       | `Subject.isPermitted`                 | `Authentication` authorities       |
