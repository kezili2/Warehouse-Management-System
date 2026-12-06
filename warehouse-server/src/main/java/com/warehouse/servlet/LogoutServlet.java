package com.warehouse.servlet;

import com.warehouse.util.AuthFilter;
import com.warehouse.util.AuthStore;
import com.warehouse.util.JsonUtil;
import com.warehouse.util.Result;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class LogoutServlet extends ApiServlet {
    // 处理退出，参数含请求响应
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String token = (String) req.getAttribute(AuthFilter.ATTR_TOKEN);
        AuthStore.revoke(token);
        JsonUtil.write(resp, 200, Result.ok("已退出登录，令牌已失效"));
    }
}
