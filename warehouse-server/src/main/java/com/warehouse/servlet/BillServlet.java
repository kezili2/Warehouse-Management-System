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

/**
 * 单号接口：
 *   GET /api/bill/next?type=I&date=2026-10-09
 *   GET /api/bill/{billNo}   按单号查明细
 *
 * 明细同样按角色隔离：ADMIN 可查任意单据，USER 只能查本人开具的单据。
 */
public class BillServlet extends HttpServlet {
    private static final String PATH_NEXT = "next";

    private final InoutService service = new InoutService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String path = trimPath(req.getPathInfo());
            if (path.equals(PATH_NEXT)) {
                String type = req.getParameter("type");
                String date = req.getParameter("date");
                JsonUtil.write(resp, 200, service.nextBillNo(type, date));
            } else if (!path.isEmpty()) {
                // 记录明细按角色隔离：ADMIN 可查任意单据；USER 只能查本人开的单，
                // 用他人单号越权读取时返回 403，避免通过猜单号拿到别人记录。
                AuthStore.Identity id = AuthFilter.identity(req);
                if (!id.isAdmin()) {
                    String owner = service.getBillOperator(path);
                    if (owner == null) {
                        JsonUtil.write(resp, 200, Result.err("单据不存在"));
                    } else if (!id.userCode.equals(owner)) {
                        JsonUtil.write(resp, 403, Result.err("权限不足：只能查看本人的单据"));
                    } else {
                        JsonUtil.write(resp, 200, service.getBillDetail(path));
                    }
                } else {
                    JsonUtil.write(resp, 200, service.getBillDetail(path));
                }
            } else {
                JsonUtil.write(resp, 400, Result.err("缺少路径参数"));
            }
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
