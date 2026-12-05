package com.warehouse.servlet;

import com.warehouse.service.InoutService;
import com.warehouse.util.AuthFilter;
import com.warehouse.util.AuthStore;
import com.warehouse.util.JsonUtil;
import com.warehouse.util.Result;

import javax.servlet.http.*;
import java.io.IOException;

/**
 * 单号接口：
 *   GET /api/bill/next?type=I&date=2026-10-09
 *   GET /api/bill/{billNo}   按单号查明细
 *
 * 明细同样按角色隔离：ADMIN 可查任意单据，USER 只能查本人开具的单据。
 */
public class BillServlet extends HttpServlet {
    private final InoutService service = new InoutService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String path = req.getPathInfo();
            if (path == null) path = "";
            if (path.startsWith("/")) path = path.substring(1);
            if (path.endsWith("/"))   path = path.substring(0, path.length() - 1);

            if (path.equals("next")) {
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
}
