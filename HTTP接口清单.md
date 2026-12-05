# HTTP 接口清单（极简方案）

- 基础路径：`http://服务器地址:8080/warehouse`
- 数据格式：均为 **JSON**
- 鉴权：`/api/login`、`/api/register` 两个入口无需令牌；其余接口需在 HTTP 头携带 `X-Auth-Token: <登录令牌>`；令牌由登录接口返回，服务端据此解析 userCode 与 role，客户端不自报角色
- **退出登录**：`POST /api/logout` 需携带有效令牌，服务端 `AuthStore.revoke()` 主动撤销会话；撤销后旧令牌再请求任何 `/api/*` 返回 401，不再只是「客户端把令牌忘了」
- 角色：`ADMIN`（管理员，全部功能）/ `USER`（操作员，物料档案只读）；物料写接口仅 ADMIN 可调用，否则返回 403
- **用户管理**：`GET /api/users/manage`、`POST /api/users`、`DELETE /api/users/{userCode}` 仅 ADMIN 可调用，否则返回 403；`GET /api/users` 作为经手人下拉仍对两种角色开放（只返回代码+姓名）
- **自助注册**：`POST /api/register` 免令牌开放，但只创建普通操作员（USER）；角色与用户代码由服务端决定，请求体里带 `role=ADMIN` / `userCode=...` 一律被丢弃，无法自助提权
- **记录数据范围**：`GET /api/inout/records` 与 `GET /api/bill/{billNo}` 由服务端按角色强制隔离——ADMIN 可查看/筛选全部人员的记录，USER 只能查看本人（`operator` = 令牌解析出的 userCode）的记录；客户端传参无效
- 统一响应体：
```json
{ "code": 1, "flag": "OK", "msg": "成功", "data": { ... } }
```
- 错误时 `code` 为 0 或负数，`flag` 为 `ERR`，`msg` 为可向用户展示的中文说明

---

## 一、登录与自助注册（系统前置，均放行）

**1.1 登录**

| 方法 | 路径 | 入参 | 返回 data |
|---|---|---|---|
| POST | `/api/login` | `{username, password}` | `{userCode, realName, address, role, token}` |

**1.2 自助注册（登录界面的「注册新用户」按钮）**

| 方法 | 路径 | 入参 | 返回 data |
|---|---|---|---|
| POST | `/api/register` | `{username, password, confirmPassword, realName, address}` | `{userCode, username, realName, address, role}`（不含密码） |

注册请求示例：
```json
{
  "username": "user2",
  "password": "123456",
  "confirmPassword": "123456",
  "realName": "张三",
  "address": "软件工程2402"
}
```

> **注册与「管理员新增用户」是两个入口，不冲突**：`/api/register` 免令牌，但 `UserService.register()` 把 `role` 写死为 `USER`、`userCode` 留空交给 DAO 自动生成 Uxxx，客户端传 `role=ADMIN` 或 `userCode=U001` 都会被丢弃；`/api/users` 仍仅 ADMIN 可调用，可指定角色。因此「人员档案的查询 / 新增 / 删除只有管理员能做」依然成立，注册只是匿名者自助申请一个最低权限的操作员账号。
> 校验：登录名唯一、密码不少于 6 位、两次密码一致、姓名必填；密码同样用 `SHA2(?,256)` 摘要入库。
> 之所以单独建 `/api/register` 而不是对 `/api/users` 的 POST「未登录时放行」，是为了避免同一路径存在两种鉴权语义导致绕过；白名单只有 `/api/login` 与 `/api/register` 两个明确入口。

**1.3 退出登录**

| 方法 | 路径 | 入参 | 返回 data |
|---|---|---|---|
| POST | `/api/logout` | —（令牌放在 `X-Auth-Token` 头） | 文本提示「已退出登录，令牌已失效」 |

> `LogoutServlet` 从 `AuthFilter` 写入的 request 属性取令牌，调用 `AuthStore.revoke()` 从服务端会话表删除该映射。该接口**不在白名单**，必须持有效令牌；撤销后旧令牌立即失效（再请求返回 401）。
> 客户端「系统 → 退出登录 / 退出系统」以及点窗口 X 关闭程序，都会先调此接口再 `Session.clear()`；服务端不可达时不阻塞退出，异常吞掉后仍清本地会话。

---

## 二、人员档案管理（子系统1）

**2.1 经手人下拉（ADMIN / USER 均可用）**

| 方法 | 路径 | 入参 | 返回 data |
|---|---|---|---|
| GET | `/api/users` | — | `[{userCode, realName}, ...]` |

**2.2 用户管理（仅 ADMIN）**

| 方法 | 路径 | 入参 | 说明 |
|---|---|---|---|
| GET | `/api/users/manage` | `q`（按用户代码/登录名/姓名模糊，可选） | `[{userCode, username, realName, address, role}, ...]`；**仅 ADMIN** |
| POST | `/api/users` | `{userCode, username, password, realName, address, role}` | 新增用户；`userCode` 留空自动生成 `Uxxx`；**仅 ADMIN** |
| DELETE | `/api/users/{userCode}` | — | 删除用户；**仅 ADMIN** |

新增请求示例：
```json
{
  "userCode": "",
  "username": "user2",
  "password": "123456",
  "realName": "张三",
  "address": "软件工程2402",
  "role": "USER"
}
```

> 密码在服务端用 `SHA2(?,256)` 摘要后入库，登录时同样摘要比对，用户管理列表**不返回密码**；`role` 只能是 `ADMIN` / `USER`，留空默认 `USER`（最小权限）。
> 删除保护：不能删除当前登录账号、不能删除最后一个 ADMIN、用户已有进出仓记录（作为操作人员或经手人）时拒绝删除，避免历史单据失去人员信息。
> 这三个接口在 Servlet 入口统一调用 `AuthFilter.requireAdmin()`，非管理员返回 403；`GET /api/users` 作为经手人下拉仍对两种角色开放，且只返回代码+姓名。

---

## 三、物料档案（子系统1）

| 方法 | 路径 | 入参 | 说明 |
|---|---|---|---|
| GET | `/api/materials` | `q`（模糊关键字，可选） | 列表，模糊匹配代码/名称/规格 |
| GET | `/api/materials/{code}` | — | 单条详情 |
| POST | `/api/materials` | `{matCode, matName, spec, unit, stock, remark}` | 新增；代码为空时由服务器自动生成；**仅 ADMIN** |
| PUT | `/api/materials/{code}` | `{matName, spec, unit, stock, remark}` | 修改（不改代码）；**仅 ADMIN** |
| DELETE | `/api/materials/{code}` | — | 删除（有进出记录时拒绝）；**仅 ADMIN** |

**物料自动生成代码规则**（写进报告）：`M` + `yyyyMMdd` + 3 位流水，例如 `M20261009001`。

---

## 四、单号生成（子系统2/3 共用）

| 方法 | 路径 | 入参 | 返回 data |
|---|---|---|---|
| GET | `/api/bill/next` | `type`（I/O/MI/MO），`date`（yyyy-MM-dd） | `{"billNo":"I20261009001"}` |

**单号规则**（写进报告）：

| 类型 | 格式 | 示例 |
|---|---|---|
| 单物料进 | `I`+`yyyyMMdd`+3 位流水 | `I20261009001` |
| 单物料出 | `O`+`yyyyMMdd`+3 位流水 | `O20261009001` |
| 多物料进 | `MI`+`yyyyMMdd`+3 位流水 | `MI20261009001` |
| 多物料出 | `MO`+`yyyyMMdd`+3 位流水 | `MO20261009001` |

---

## 五、单物料进出仓（子系统2）

| 方法 | 路径 | 入参 | 说明 |
|---|---|---|---|
| POST | `/api/inout/single` | 见下方 JSON | 调用 `warehouse_sp_in` / `warehouse_sp_out` |

请求示例（进仓）：
```json
{
  "ioType": "I",
  "billNo": "I20261009001",
  "matCode": "M0001",
  "qty": 5,
  "opDate": "2026-10-09",
  "operator": "U001",
  "handler": "U002",
  "remark": "测试进仓"
}
```

> 请求中 `operator` 必须与**令牌解析出的登录用户**一致，否则服务端返回 401（保证操作人员=当前登录用户，且无法冒名）。身份取自服务端会话，不再信任客户端请求头。

---

## 六、多物料进出仓（子系统3）

| 方法 | 路径 | 入参 | 说明 |
|---|---|---|---|
| POST | `/api/inout/multi` | 见下方 JSON | 调用 `warehouse_sp_inout_multi` |

请求示例（多物料进仓）：
```json
{
  "ioType": "I",
  "billNo": "MI20261009001",
  "opDate": "2026-10-09",
  "operator": "U001",
  "handler": "U002",
  "remark": "批量进仓",
  "items": [
    {"matCode": "M0001", "qty": 2},
    {"matCode": "M0003", "qty": 10}
  ]
}
```

---

## 七、进出仓记录查询（子系统2/3 共用）

| 方法 | 路径 | 入参 | 说明 |
|---|---|---|---|
| GET | `/api/inout/records` | `dateFrom`, `dateTo`, `matCode`, `operator`, `remark`（全可选） | 组合条件查询；**ADMIN 全部 / USER 仅本人** |
| GET | `/api/bill/{billNo}` | — | 按单号查全部明细（多物料单据用）；**ADMIN 任意 / USER 仅本人单据** |

> **数据隔离规则（服务端强制）**：`InoutServlet` 从令牌解析身份，非 ADMIN 时无条件把 `operator` 覆盖为登录用户代码再拼 SQL，即使请求里带 `?operator=U001` 也只看得到自己的记录；ADMIN 保留该参数用于按人员筛选。`BillServlet` 查明细前先读单据归属，非本人返回 `403 权限不足：只能查看本人的单据`。客户端的「操作人员」下拉只对管理员可见，属于体验优化，不构成安全边界。

返回 data 元素结构：
```json
{
  "billNo":"MI20261009001",
  "ioType":"I",
  "opDate":"2026-10-09",
  "operator":"U001",
  "handler":"U002",
  "remark":"批量进仓",
  "details":[
    {"matCode":"M0001","matName":"螺丝刀","qty":2},
    {"matCode":"M0003","matName":"螺栓","qty":10}
  ]
}
```

---

## 总览（共 17 个接口）

| # | 方法 | 路径 | 用途 | 所需角色 |
|---|---|---|---|---|
| 1 | POST | `/api/login` | 登录 | 无（放行） |
| 2 | GET | `/api/users` | 经手人下拉 | ADMIN / USER |
| 3 | GET | `/api/materials` | 物料模糊查询 | ADMIN / USER |
| 4 | GET | `/api/materials/{code}` | 物料详情 | ADMIN / USER |
| 5 | POST | `/api/materials` | 新增物料 | 仅 ADMIN |
| 6 | PUT | `/api/materials/{code}` | 修改物料 | 仅 ADMIN |
| 7 | DELETE | `/api/materials/{code}` | 删除物料 | 仅 ADMIN |
| 8 | GET | `/api/bill/next` | 生成新单号 | ADMIN / USER |
| 9 | POST | `/api/inout/single` | 单物料进出仓 | ADMIN / USER |
| 10 | POST | `/api/inout/multi` | 多物料进出仓 | ADMIN / USER |
| 11 | GET | `/api/inout/records` | 进出仓记录查询 | ADMIN / USER（范围不同） |
| 12 | GET | `/api/bill/{billNo}` | 按单号查明细 | ADMIN / USER（范围不同） |
| 13 | GET | `/api/users/manage` | 用户管理列表 | 仅 ADMIN |
| 14 | POST | `/api/users` | 新增用户 | 仅 ADMIN |
| 15 | DELETE | `/api/users/{userCode}` | 删除用户 | 仅 ADMIN |
| 16 | POST | `/api/register` | 自助注册（固定 USER） | 无（放行） |
| 17 | POST | `/api/logout` | 退出登录（撤销令牌） | ADMIN / USER（需有效令牌） |

---

## 写报告可引用的设计说明

1. **为什么选 JSON 不选 XML/字符串**：JSON 体量小、解析快（Java 有 `jackson`/内置库），且与"封装效率"评分点对应。字符串最差（易错），XML 解析开销大。
2. **为什么把单号生成放在服务端**：避免多客户端同时生成导致流水号冲突；服务端用 `t_billseq(日期, 类型, 流水)` 维护原子自增。
3. **为什么角色判定放在服务端**：客户端是分发出去的程序，按钮置灰只能改善体验，用户可以直接构造 HTTP 请求绕过；所以 `AuthFilter` 在服务端对每个请求解析令牌并校验角色，客户端的 `Session.role` 仅用于界面呈现。
4. **为什么记录查询的数据范围也在服务端判定**：`operator` 若由客户端决定，操作员只要改一下 URL 查询串就能看到别人的单据。因此 Servlet 一律从令牌取身份，非 ADMIN 直接覆盖 `operator`，按单号查明细时再校验单据归属。这与「防冒名填写操作人员」是同一条原则在读侧的延伸。
5. **为什么把「经手人下拉」和「用户管理列表」拆成两个接口**：进出仓面板两种角色都要选经手人，因此 `GET /api/users` 保持开放且只返回代码+姓名；而完整的人员档案（登录名、住址、角色）属于敏感信息，单独放到 `/api/users/manage` 并限定 ADMIN。既不影响操作员开票，又满足最小权限。
6. **为什么注册接口单独开且角色写死 USER**：注册对匿名访问者开放，若复用 `POST /api/users` 就要为同一路径写两套鉴权分支，极易被构造请求绕过。`POST /api/register` 独立后白名单只有两个明确入口，且 `UserService.register()` 只从请求体取业务字段、丢弃 `role` 与 `userCode`，角色由服务端写死 `USER`、代码由 DAO 自动生成，从根上杜绝「注册即管理员」的提权漏洞。
7. **为什么退出登录必须由服务端撤销令牌**：若只在客户端 `Session.clear()`，令牌字符串仍留在服务端会话表里，抓包保存下来的旧令牌可以继续调用接口，形成「人已退出、权限还在」的窗口。`POST /api/logout` 让 `AuthStore.revoke()` 删除映射，旧令牌立刻变成 401；该接口本身需要有效令牌，不能被匿名调用来恶意注销他人会话。
