package com.warehouse.servlet;

import com.warehouse.service.InoutService;
import com.warehouse.util.AuthFilter;
import com.warehouse.util.AuthStore;
import com.warehouse.util.JsonUtil;
import com.warehouse.util.Result;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * 进出仓接口：
 *   POST /api/inout/single  单物料
 *   POST /api/inout/multi   多物料
 *   GET  /api/inout/records?dateFrom=&dateTo=&matCode=&operator=&remark=
 *
 * 身份由 AuthFilter 从令牌解析，body.operator 必须与登录用户一致（防冒名）。
 * 记录查询按角色隔离：ADMIN 可查全部人员，USER 由服务端强制限定为本人。
 */
public class InoutServlet extends HttpServlet {
    private final InoutService service = new InoutService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String path = subPath(req.getPathInfo());
            Map<String, Object> m = Result.parse(LoginServlet.readBody(req));

            // 身份取自服务端会话（令牌解析结果），不再信任客户端自报的身份头
            String loginUser = AuthFilter.identity(req).userCode;
            String bodyUser  = (String) m.get("operator");
            if (bodyUser == null || !loginUser.equals(bodyUser)) {
                JsonUtil.write(resp, 401, Result.err("操作人员与登录用户不一致"));
                return;
            }

            if (path.equals("single")) {
                JsonUtil.write(resp, 200, service.single(m));
            } else if (path.equals("multi")) {
                JsonUtil.write(resp, 200, service.multi(m));
            } else {
                JsonUtil.write(resp, 400, Result.err("未知子路径：" + path));
            }
        } catch (Exception e) {
            JsonUtil.write(resp, 500, Result.err("服务器异常：" + e.getMessage()));
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String path = subPath(req.getPathInfo());
            if (!path.equals("records")) {
                JsonUtil.write(resp, 400, Result.err("未知子路径：" + path));
                return;
            }

            Map<String, Object> q = new HashMap<>();
            q.put("dateFrom", req.getParameter("dateFrom"));
            q.put("dateTo",   req.getParameter("dateTo"));
            q.put("matCode",  req.getParameter("matCode"));
            q.put("remark",   req.getParameter("remark"));

            // 数据范围由服务端按角色强制决定，不采信客户端自报的 operator：
            // ADMIN 可按人员筛选（不传即全部）；USER 无条件锁定为本人，
            // 即便请求里带上别人的 userCode 也会被覆盖，无法越权查看。
            AuthStore.Identity id = AuthFilter.identity(req);
            q.put("operator", id.isAdmin()
                    ? req.getParameter("operator")
                    : id.userCode);

            JsonUtil.write(resp, 200, service.searchRecords(q));
        } catch (Exception e) {
            JsonUtil.write(resp, 500, Result.err("服务器异常：" + e.getMessage()));
        }
    }

    /** 去掉 pathInfo 开头的斜杠；null 视为空串（与原有解析规则一致）。 */
    private static String subPath(String p) {
        if (p == null) return "";
        return p.startsWith("/") ? p.substring(1) : p;
    }
}
