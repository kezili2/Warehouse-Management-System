package com.warehouse.servlet;

import com.warehouse.service.StatsService;
import com.warehouse.util.AuthFilter;
import com.warehouse.util.JsonUtil;
import com.warehouse.util.Result;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class StatsServlet extends ApiServlet {
    private final StatsService service = new StatsService();

    // 取统计报表，参数含请求响应
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!AuthFilter.requireAdmin(req, resp)) return;
        handle(resp, () -> {
            String path = trimPath(req.getPathInfo());
            switch (path) {
                case "flow":
                    JsonUtil.write(resp, 200, service.flow(
                            req.getParameter("dateFrom"), req.getParameter("dateTo")));
                    break;
                case "bills":
                    JsonUtil.write(resp, 200, service.bills(req.getParameter("month")));
                    break;
                case "ledger":
                    JsonUtil.write(resp, 200, service.ledger(
                            req.getParameter("year"), req.getParameter("matCode")));
                    break;
                default:
                    JsonUtil.write(resp, 404, Result.err("未知子路径：" + path));
            }
        });
    }
}
