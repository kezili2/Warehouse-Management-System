package com.warehouse.servlet;

import com.warehouse.service.MaterialService;
import com.warehouse.util.AuthFilter;
import com.warehouse.util.JsonUtil;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class MaterialsServlet extends ApiServlet {
    private final MaterialService service = new MaterialService();

    // 查物料，参数含请求响应
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            String path = trimPath(req.getPathInfo());
            if (path.isEmpty()) {
                JsonUtil.write(resp, 200, service.search(req.getParameter("q")));
            } else {
                JsonUtil.write(resp, 200, service.findByCode(path));
            }
        });
    }

    // 新增物料，参数含请求响应
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!AuthFilter.requireAdmin(req, resp)) return;
        handle(resp, () -> JsonUtil.write(resp, 200, service.insert(readJson(req))));
    }

    // 修改物料，参数含请求响应
    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!AuthFilter.requireAdmin(req, resp)) return;
        handle(resp, () -> {
            String code = trimPath(req.getPathInfo());
            JsonUtil.write(resp, 200, service.update(code, readJson(req)));
        });
    }

    // 删除物料，参数含请求响应
    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!AuthFilter.requireAdmin(req, resp)) return;
        handle(resp, () -> JsonUtil.write(resp, 200, service.delete(trimPath(req.getPathInfo()))));
    }
}
