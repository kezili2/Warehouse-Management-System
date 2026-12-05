package com.warehouse.servlet;

import com.warehouse.util.AuthFilter;
import com.warehouse.util.AuthStore;
import com.warehouse.util.JsonUtil;
import com.warehouse.util.Result;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * POST /api/logout —— 退出登录，主动撤销服务端会话令牌。
 *
 * 该接口**不在** AuthFilter 白名单里：必须携带有效令牌才能调用，
 * 过滤器把校验过的令牌写入 request 属性，这里取出后从 AuthStore 删除。
 * 撤销后同一令牌再访问任何 /api/* 接口都会返回 401，
 * 避免「客户端已经退出、旧令牌却还能继续使用」的越权窗口。
 */
public class LogoutServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String token = (String) req.getAttribute(AuthFilter.ATTR_TOKEN);
        AuthStore.revoke(token);
        JsonUtil.write(resp, 200, Result.ok("已退出登录，令牌已失效"));
    }
}
