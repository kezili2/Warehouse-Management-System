# 仓库管理系统（客户机/服务器版） — Swing 客户端

> 课题3 极简方案：Java Swing + Jackson + HttpURLConnection。
> **客户端不包含任何数据库账号密码**，仅保存服务器地址。

## 项目结构

```
warehouse-client/
├── pom.xml                                   Maven + maven-shade-plugin（fat jar）
├── README.md
└── src/main/java/com/warehouse/client/
    ├── App.java                              启动入口
    ├── net/
    │   ├── Session.java                      登录用户 + 服务器地址 + 令牌 + 角色
    │   └── ApiClient.java                    全部 HTTP 接口封装（自动带 X-Auth-Token）
    └── ui/
        ├── LoginFrame.java                   登录窗口（含「注册新用户」入口）
        ├── RegisterDialog.java               自助注册对话框（固定 USER，无角色选择）
        ├── MainFrame.java                    主窗口（4~5 个 Tab + 系统菜单 + 状态栏，含退出登录）
        ├── AboutDialog.java                  关于（姓名 + 住址 + 角色）
        ├── DatePickerField.java              日期选择控件（选完自动重取单号）
        ├── RecordPanel.java                  进出仓记录查询 Tab（按角色显示范围）
        ├── UserPanel.java                    子系统1：人员档案（仅管理员 Tab）
        ├── MaterialPanel.java                子系统1：物料档案（操作员只读）
        ├── SingleInoutPanel.java             子系统2：单物料进出仓
        └── MultiInoutPanel.java              子系统3：多物料进出仓
```

## 环境要求

- **JDK 11 及以上**（源码使用了 `var` 和 `Map.of`；pom.xml 中 `maven.compiler.release=11`）
- Maven 3.6+

## 启动步骤

```bash
# 1. 确认服务端已启动（参见 warehouse-server/README.md）
# 2. 在 warehouse-client 目录：
mvn clean package
# 3. 运行
java -jar target/warehouse-client.jar
# 4. 登录窗口填入：
#    - 服务器地址：http://localhost:8080/warehouse
#    - 管理员：admin / admin        （全部功能）
#    - 操作员：user1 / 123456       （物料档案只读，可开票与查询）
#    - 也可点「注册新用户」自助注册，得到的是操作员账号（不含管理员权限）
```

## 功能 Tab（操作员 4 个 / 管理员 5 个）

| Tab | 可见角色 | 关键控件 | 题目要求对应 |
|---|---|---|---|
| 物料档案管理 | 全部 | 模糊搜索 + 表格 + 表单；单位下拉可编辑 | 代码不空不重复、单位下拉+可自输、默认库存0 |
| **用户管理** | **仅 ADMIN** | 表格 + 模糊查询 + 新增表单 + 删除选中 | 人员档案增删查；代码留空自动生成、密码 SHA2 摘要、删除保护 |
| 单物料进出仓 | 全部 | 单号自动生成（只读框）+ 提交 | 操作人员=当前用户、经手人下拉、库存判断 |
| 多物料进出仓 | 全部 | 单号 + 明细表格（物料下拉+数量）+ 提交 | 同一单号只能同进或同出、失败全部回滚 |
| 进出仓记录查询 | 全部 | 日期区间 / 物料 / 备注（+ 管理员的操作人员筛选） | 组合查询；数据范围按角色隔离 |

## 角色与权限（两级 RBAC）

| 角色 | 账号 | 物料档案 | 用户管理 | 进出仓 | 记录查询可见范围 |
|---|---|---|---|---|---|
| 管理员 ADMIN | `admin / admin` | 增删改查 | ✅ 独立 Tab | ✅ | **全部人员**（有「操作人员」筛选框） |
| 操作员 USER | `user1 / 123456` | **只读**（写按钮置灰、表单不可编辑） | ❌ 无此 Tab，接口 403 | ✅ | **仅本人**（服务端强制，无筛选框） |

- 登录成功后服务端签发 `X-Auth-Token`，客户端存入 `Session`；`ApiClient` 让所有请求自动携带该令牌。
- 角色由服务端从数据库读出并登记在会话表里，客户端无法自报角色提权；物料写接口在服务端由 `AuthFilter.requireAdmin()` 二次校验（非管理员返回 403）。
- 主窗口标题、状态栏与「关于」窗口会显示当前角色。
- **退出登录**：「系统 → 退出登录」确认后先调 `POST /api/logout` 撤销服务端令牌，再 `Session.clear()` 并回到登录窗口重新认证；「退出系统」与点窗口 X 关闭程序也会撤销令牌。服务端不可达时不阻塞退出，仍清本地会话。
- 记录查询的数据范围由服务端按角色强制：非管理员请求中的 `operator` 会被覆盖为登录用户代码，按单号查他人单据返回 403；客户端隐藏「操作人员」下拉只是界面提示，不是安全边界。
- 用户管理（人员档案的查询 / 新增 / 删除）仅管理员：客户端不显示该 Tab，服务端 `GET /api/users/manage`、`POST /api/users`、`DELETE /api/users/{code}` 均由 `requireAdmin()` 独立校验，非管理员 403；`GET /api/users` 经手人下拉仍对两种角色开放。
- 登录窗口的「注册新用户」无需登录，但服务端把角色写死为 `USER`、代码自动生成；客户端不提供角色选择，也不能通过注册获得管理员权限。管理员账号仍只能由管理员在「用户管理」中创建。

## 客户端安全红线（自检清单）

- ✅ 客户端工程中**不包含** `db.properties`、数据库用户名/密码
- ✅ 所有数据库操作通过 HTTP 接口（/api/...）间接完成
- ✅ 所有请求携带 `X-Auth-Token`；操作人员由服务端从令牌解析，并与请求体 `operator` 比对，防止冒名
- ✅ 单号、库存判断、并发安全等全部由服务端保证
- ✅ 角色只用于界面置灰；真正的权限判定在服务端 `AuthFilter`，客户端无法绕过
- ✅ 记录查询的数据范围由服务端决定；操作员不传也不自报 `operator`，管理员的 `operator` 仅用于筛选
- ✅ 用户管理接口全部由服务端 `requireAdmin()` 判定；客户端隐藏 Tab 只是体验优化
- ✅ 注册接口不带令牌也可调用，但角色由服务端写死 `USER`；客户端不传 `role` / `userCode`，无法自助提权
- ✅ 三条退出路径都先撤销服务端令牌；退出后旧令牌再请求返回 401，不是只清本地 `Session`
