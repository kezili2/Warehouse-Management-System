package com.warehouse.servlet;

import com.warehouse.service.InoutService;
import com.warehouse.util.AuthFilter;
import com.warehouse.util.AuthStore;
import com.warehouse.util.JsonUtil;
import com.warehouse.util.Result;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class BillServlet extends ApiServlet {
    private static final String PATH_NEXT = "next";

    private final InoutService service = new InoutService();

    // 取单号或明细，参数含请求响应
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            String path = trimPath(req.getPathInfo());
            if (path.equals(PATH_NEXT)) {
                String type = req.getParameter("type");
                String date = req.getParameter("date");
                JsonUtil.write(resp, 200, service.nextBillNo(type, date));
            } else if (!path.isEmpty()) {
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
        });
    }
}
