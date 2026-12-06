package com.warehouse.servlet;

import com.warehouse.service.UserService;
import com.warehouse.util.JsonUtil;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class RegisterServlet extends ApiServlet {
    private final UserService service = new UserService();

    // 处理注册，参数含请求响应
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> JsonUtil.write(resp, 200, service.register(readJson(req))));
    }
}
