package com.warehouse.servlet;

import com.warehouse.service.UserService;
import com.warehouse.util.AuthFilter;
import com.warehouse.util.JsonUtil;
import com.warehouse.util.Result;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

/**
 * 人员档案接口：
 *   GET    /api/users              经手人下拉（ADMIN / USER 均可，仅返回代码+姓名）
 *   GET    /api/users/manage?q=    用户管理列表（仅 ADMIN，含角色等信息）
 *   POST   /api/users              新增用户（仅 ADMIN）
 *   DELETE /api/users/{userCode}   删除用户（仅 ADMIN）
 *
 * 用户管理的「查询 / 新增 / 删除」全部在入口调用 requireAdmin()，
 * 非管理员返回 403；身份一律取 AuthFilter 从令牌解析出的结果。
 */
public class UsersServlet extends HttpServlet {
    private static final String PATH_MANAGE = "manage";

    private final UserService service = new UserService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String path = trimPath(req.getPathInfo());
            if (path.equals(PATH_MANAGE)) {
                if (!AuthFilter.requireAdmin(req, resp)) return;   // 查询用户档案：仅管理员
                JsonUtil.write(resp, 200, service.listForManage(req.getParameter("q")));
            } else if (path.isEmpty()) {
                // 经手人下拉：进出仓面板两种角色都要用，保持精简字段、不暴露角色与住址
                JsonUtil.write(resp, 200, service.list());
            } else {
                JsonUtil.write(resp, 400, Result.err("未知子路径：" + path));
            }
        } catch (Exception e) {
            JsonUtil.write(resp, 500, Result.err("服务器异常：" + e.getMessage()));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!AuthFilter.requireAdmin(req, resp)) return;           // 新增用户：仅管理员
        try {
            Map<String, Object> m = Result.parse(LoginServlet.readBody(req));
            JsonUtil.write(resp, 200, service.insert(m));
        } catch (Exception e) {
            JsonUtil.write(resp, 500, Result.err("服务器异常：" + e.getMessage()));
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!AuthFilter.requireAdmin(req, resp)) return;           // 删除用户：仅管理员
        try {
            String code = trimPath(req.getPathInfo());
            String loginUser = AuthFilter.identity(req).userCode;
            JsonUtil.write(resp, 200, service.delete(code, loginUser));
        } catch (Exception e) {
            JsonUtil.write(resp, 500, Result.err("服务器异常：" + e.getMessage()));
        }
    }

    /** 去掉 pathInfo 首尾的斜杠；null 视为空串。 */
    private static String trimPath(String p) {
        if (p == null) return "";
        if (p.startsWith("/")) p = p.substring(1);
        if (p.endsWith("/"))   p = p.substring(0, p.length() - 1);
        return p;
    }
}
