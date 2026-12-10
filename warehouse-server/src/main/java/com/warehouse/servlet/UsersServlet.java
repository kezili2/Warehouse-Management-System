package com.warehouse.servlet;

import com.warehouse.service.UserService;
import com.warehouse.util.AuthFilter;
import com.warehouse.util.JsonUtil;
import com.warehouse.util.Result;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

public class UsersServlet extends ApiServlet {
    private static final String PATH_MANAGE = "manage";

    private final UserService service = new UserService();

    // 查用户，参数含请求响应
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            String path = trimPath(req.getPathInfo());
            if (path.equals(PATH_MANAGE)) {
                if (!AuthFilter.requireAdmin(req, resp)) return;
                JsonUtil.write(resp, 200, service.listForManage(req.getParameter("q")));
            } else if (path.isEmpty()) {
                JsonUtil.write(resp, 200, service.list());
            } else {
                JsonUtil.write(resp, 400, Result.err("未知子路径：" + path));
            }
        });
    }

    // 新增用户，参数含请求响应
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!AuthFilter.requireAdmin(req, resp)) return;
        handle(resp, () -> JsonUtil.write(resp, 200, service.insert(readJson(req))));
    }

    // 改用户角色，参数含请求响应
    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!AuthFilter.requireAdmin(req, resp)) return;
        handle(resp, () -> {
            String code = trimPath(req.getPathInfo());
            if (code.isEmpty()) {
                JsonUtil.write(resp, 400, Result.err("缺少用户代码"));
                return;
            }
            Map<String, Object> m = readJson(req);
            String loginUser = AuthFilter.identity(req).userCode;
            JsonUtil.write(resp, 200, service.changeRole(code, (String) m.get("role"), loginUser));
        });
    }

    // 删除用户，参数含请求响应
    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!AuthFilter.requireAdmin(req, resp)) return;
        handle(resp, () -> {
            String code = trimPath(req.getPathInfo());
            String loginUser = AuthFilter.identity(req).userCode;
            JsonUtil.write(resp, 200, service.delete(code, loginUser));
        });
    }
}
