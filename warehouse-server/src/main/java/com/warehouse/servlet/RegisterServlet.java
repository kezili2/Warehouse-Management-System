package com.warehouse.servlet;

import com.warehouse.service.UserService;
import com.warehouse.util.JsonUtil;
import com.warehouse.util.Result;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

/**
 * POST /api/register —— 登录界面自助注册（AuthFilter 白名单放行，无需令牌）。
 *
 * 与 POST /api/users（管理员新增用户）的区别：
 *   · /api/users    仅 ADMIN 可调用，可指定 role 与 userCode；
 *   · /api/register 匿名可调用，但 UserService.register() 把角色写死为 USER、
 *     用户代码交由 DAO 自动生成，客户端传 role=ADMIN 也不会生效。
 *
 * 之所以单独开一个接口，而不是复用 /api/users 并「对未登录放行」，
 * 是因为同一路径两种鉴权语义极易被绕过；分开后白名单只有两个明确的入口。
 */
public class RegisterServlet extends HttpServlet {
    private final UserService service = new UserService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Map<String, Object> m = Result.parse(LoginServlet.readBody(req));
            JsonUtil.write(resp, 200, service.register(m));
        } catch (Exception e) {
            JsonUtil.write(resp, 500, Result.err("服务器异常：" + e.getMessage()));
        }
    }
}
