package com.warehouse.servlet;

import com.warehouse.service.MaterialService;
import com.warehouse.util.AuthFilter;
import com.warehouse.util.JsonUtil;
import com.warehouse.util.Result;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

/**
 * 物料接口：
 *   GET    /api/materials?q=keyword
 *   GET    /api/materials/{code}
 *   POST   /api/materials
 *   PUT    /api/materials/{code}
 *   DELETE /api/materials/{code}
 */
public class MaterialsServlet extends HttpServlet {
    private final MaterialService service = new MaterialService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String path = trimPath(req.getPathInfo());
            if (path.isEmpty()) {
                JsonUtil.write(resp, 200, service.search(req.getParameter("q")));
            } else {
                JsonUtil.write(resp, 200, service.findByCode(path));
            }
        } catch (Exception e) {
            JsonUtil.write(resp, 500, Result.err("服务器异常：" + e.getMessage()));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!AuthFilter.requireAdmin(req, resp)) return;   // 新增物料：仅管理员
        try {
            Map<String, Object> m = Result.parse(LoginServlet.readBody(req));
            JsonUtil.write(resp, 200, service.insert(m));
        } catch (Exception e) {
            JsonUtil.write(resp, 500, Result.err("服务器异常：" + e.getMessage()));
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!AuthFilter.requireAdmin(req, resp)) return;   // 修改物料：仅管理员
        try {
            String code = trimPath(req.getPathInfo());
            Map<String, Object> m = Result.parse(LoginServlet.readBody(req));
            JsonUtil.write(resp, 200, service.update(code, m));
        } catch (Exception e) {
            JsonUtil.write(resp, 500, Result.err("服务器异常：" + e.getMessage()));
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!AuthFilter.requireAdmin(req, resp)) return;   // 删除物料：仅管理员
        try {
            String code = trimPath(req.getPathInfo());
            JsonUtil.write(resp, 200, service.delete(code));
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
