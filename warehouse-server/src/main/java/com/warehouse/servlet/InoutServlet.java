package com.warehouse.servlet;

import com.warehouse.service.InoutService;
import com.warehouse.util.AuthFilter;
import com.warehouse.util.AuthStore;
import com.warehouse.util.JsonUtil;
import com.warehouse.util.Result;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class InoutServlet extends ApiServlet {
    private final InoutService service = new InoutService();

    // 提交进出仓，参数含请求响应
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            String path = subPath(req.getPathInfo());
            Map<String, Object> m = readJson(req);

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
        });
    }

    // 查记录，参数含请求响应
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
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

            AuthStore.Identity id = AuthFilter.identity(req);
            q.put("operator", id.isAdmin()
                    ? req.getParameter("operator")
                    : id.userCode);

            JsonUtil.write(resp, 200, service.searchRecords(q));
        });
    }

    // 去首部斜杠，p为路径
    private static String subPath(String p) {
        if (p == null) return "";
        return p.startsWith("/") ? p.substring(1) : p;
    }
}
