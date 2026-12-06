package com.warehouse.service;

import com.warehouse.dao.UserDao;
import com.warehouse.util.AuthStore;
import com.warehouse.util.Result;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 业务逻辑层：UserService（登录 + 用户列表 + 用户管理 + 自助注册）。 */
public class UserService {
    private static final int MIN_PASSWORD_LENGTH = 6;

    private final UserDao dao = new UserDao();

    public Result login(String username, String password) throws Exception {
        if (username == null || username.isEmpty() || password == null || password.isEmpty()) {
            return Result.err("用户名或密码不能为空");
        }
        Map<String, Object> u = dao.login(username, password);
        if (u == null) return Result.err("用户名或密码错误");
        // 签发会话令牌：角色由服务端从数据库读出并登记，客户端无法自报角色提权
        String token = AuthStore.issue((String) u.get("userCode"),
                                       (String) u.get("realName"),
                                       (String) u.get("role"));
        u.put("token", token);
        return Result.ok(u);
    }

    public Result list() throws Exception {
        List<Map<String, Object>> data = dao.list();
        return Result.ok(data);
    }

    /** 用户管理列表（仅 ADMIN 调用）：含角色，支持模糊查询。 */
    public Result listForManage(String q) throws Exception {
        return Result.ok(dao.listForManage(q));
    }

    /** 新增用户（仅 ADMIN 调用）：校验必填、唯一性与角色取值；密码由 DAO 做 SHA2 摘要。 */
    public Result insert(Map<String, Object> m) throws Exception {
        String userCode = str(m, "userCode");
        String username = str(m, "username");
        String password = str(m, "password");
        String realName = str(m, "realName");
        String address  = str(m, "address");
        String role     = str(m, "role");

        if (username.isEmpty()) return Result.err("登录名不能为空");
        if (password.isEmpty()) return Result.err("密码不能为空");
        if (realName.isEmpty()) return Result.err("姓名不能为空");
        if (role.isEmpty()) role = AuthStore.ROLE_USER;              // 最小权限：默认操作员
        if (!AuthStore.ROLE_ADMIN.equals(role) && !AuthStore.ROLE_USER.equals(role)) {
            return Result.err("角色只能是 ADMIN 或 USER");
        }
        if (dao.usernameExists(username)) return Result.err("登录名已存在：" + username);

        if (userCode.isEmpty()) {
            userCode = dao.nextUserCode();                           // 留空则自动生成 Uxxx
        } else if (dao.findByUserCode(userCode) != null) {
            return Result.err("用户代码已存在：" + userCode);
        }

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("userCode", userCode);
        row.put("username", username);
        row.put("password", password);
        row.put("realName", realName);
        row.put("address",  address);
        row.put("role",     role);
        dao.insert(row);

        Map<String, Object> out = new LinkedHashMap<>(row);
        out.remove("password");                                     // 响应不回传密码
        return Result.ok(out);
    }

    /**
     * 自助注册（登录界面调用，无需令牌）：只允许创建普通操作员 USER。
     *
     * 安全红线：注册接口对匿名访问者开放，因此角色与用户代码一律由服务端决定，
     * 客户端传入的 role / userCode 被完全丢弃——即使构造请求体带上 role=ADMIN
     * 或 userCode=U001，落库仍是 USER 且代码由 DAO 自动生成 Uxxx，无法自助提权。
     * 管理员新增用户走 insert()（可指定角色），两者是不同入口，互不影响。
     */
    public Result register(Map<String, Object> m) throws Exception {
        String username = str(m, "username");
        String password = str(m, "password");
        String confirm  = str(m, "confirmPassword");
        String realName = str(m, "realName");
        String address  = str(m, "address");

        if (username.isEmpty()) return Result.err("登录名不能为空");
        if (password.isEmpty()) return Result.err("密码不能为空");
        if (password.length() < MIN_PASSWORD_LENGTH) {
            return Result.err("密码长度不能少于 " + MIN_PASSWORD_LENGTH + " 位");
        }
        if (confirm.isEmpty())     return Result.err("请再次输入密码");
        if (!password.equals(confirm)) return Result.err("两次输入的密码不一致");
        if (realName.isEmpty()) return Result.err("姓名不能为空");
        if (dao.usernameExists(username)) return Result.err("登录名已存在：" + username);

        // 只保留业务字段，显式写死角色与代码来源
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("username",  username);
        row.put("password",  password);
        row.put("realName",  realName);
        row.put("address",   address);
        row.put("role",      AuthStore.ROLE_USER);   // 自助注册只能成为操作员
        row.put("userCode",  "");                   // 由 DAO 按 U+3 位流水自动生成
        Result r = insert(row);                     // 复用唯一性校验、代码生成与 SHA2 摘要入库
        if (Result.FLAG_OK.equals(r.flag)) r.msg = "注册成功，请返回登录";
        return r;
    }

    /** 删除用户（仅 ADMIN 调用）：三条保护规则，避免系统失去管理员或产生孤儿单据。 */
    public Result delete(String userCode, String loginUserCode) throws Exception {
        if (userCode == null || userCode.trim().isEmpty()) return Result.err("用户代码不能为空");
        String code = userCode.trim();
        Map<String, Object> u = dao.findByUserCode(code);
        if (u == null) return Result.err("用户不存在：" + code);
        if (code.equals(loginUserCode))
            return Result.err("不能删除当前登录账号");
        if (AuthStore.ROLE_ADMIN.equals(u.get("role")) && dao.countAdmins() <= 1)
            return Result.err("必须保留至少一名管理员，不能删除最后一个 ADMIN");
        if (dao.countInoutRefs(code) > 0)
            return Result.err("该用户已有进出仓记录，不能删除（避免历史单据失去人员信息）");
        dao.delete(code);
        return Result.ok("删除成功：" + code);
    }

    private static String str(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v == null ? "" : v.toString().trim();
    }
}
