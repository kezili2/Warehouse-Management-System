package com.warehouse.service;

import com.warehouse.dao.UserDao;
import com.warehouse.util.AuthStore;
import com.warehouse.util.Result;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class UserService {
    private static final int MIN_PASSWORD_LENGTH = 6;

    private final UserDao dao = new UserDao();

    // 登录并签令牌，参数账号密码
    public Result login(String username, String password) throws Exception {
        if (username == null || username.isEmpty() || password == null || password.isEmpty()) {
            return Result.err("用户名或密码不能为空");
        }
        Map<String, Object> u = dao.login(username, password);
        if (u == null) return Result.err("用户名或密码错误");
        String token = AuthStore.issue((String) u.get("userCode"),
                                       (String) u.get("realName"),
                                       (String) u.get("role"));
        u.put("token", token);
        return Result.ok(u);
    }

    // 取用户简表
    public Result list() throws Exception {
        List<Map<String, Object>> data = dao.list();
        return Result.ok(data);
    }

    // 查管理列表，q为模糊词
    public Result listForManage(String q) throws Exception {
        return Result.ok(dao.listForManage(q));
    }

    // 新增用户并校验，m为字段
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
        if (role.isEmpty()) role = AuthStore.ROLE_USER;
        if (!AuthStore.ROLE_ADMIN.equals(role) && !AuthStore.ROLE_USER.equals(role)) {
            return Result.err("角色只能是 ADMIN 或 USER");
        }
        if (dao.usernameExists(username)) return Result.err("登录名已存在：" + username);

        if (userCode.isEmpty()) {
            userCode = dao.nextUserCode();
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
        out.remove("password");
        return Result.ok(out);
    }

    // 自助注册，m为注册字段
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

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("username",  username);
        row.put("password",  password);
        row.put("realName",  realName);
        row.put("address",   address);
        row.put("role",      AuthStore.ROLE_USER);
        row.put("userCode",  "");
        Result r = insert(row);
        if (Result.FLAG_OK.equals(r.flag)) r.msg = "注册成功，请返回登录";
        return r;
    }

    // 删用户，参数含目标与登录者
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

    // 改用户角色，参数含目标与登录者
    public Result changeRole(String userCode, String role, String loginUserCode) throws Exception {
        if (userCode == null || userCode.trim().isEmpty()) return Result.err("用户代码不能为空");
        String code = userCode.trim();
        Map<String, Object> u = dao.findByUserCode(code);
        if (u == null) return Result.err("用户不存在：" + code);
        if (code.equals(loginUserCode)) return Result.err("不能修改当前登录账号的角色");
        String target = role == null ? "" : role.trim();
        if (!AuthStore.ROLE_ADMIN.equals(target) && !AuthStore.ROLE_USER.equals(target)) {
            return Result.err("角色只能是 ADMIN 或 USER");
        }
        String old = String.valueOf(u.get("role"));
        if (AuthStore.ROLE_ADMIN.equals(old) && AuthStore.ROLE_USER.equals(target)
                && dao.countAdmins() <= 1) {
            return Result.err("必须保留至少一名管理员，不能撤销最后一个 ADMIN");
        }
        if (target.equals(old)) {
            Result same = Result.ok();
            same.msg = "角色未变化：" + code + " 已是 " + target;
            return same;
        }
        dao.updateRole(code, target);
        AuthStore.revokeByUser(code);
        Result r = Result.ok();
        r.msg = "已将用户 " + code + " 改为 " + target + "，该用户需重新登录生效";
        return r;
    }

    // 取字符串字段，key为键名
    private static String str(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v == null ? "" : v.toString().trim();
    }
}
