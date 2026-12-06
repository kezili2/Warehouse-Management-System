package com.warehouse.servlet;

import com.warehouse.service.UserService;
import com.warehouse.util.JsonUtil;
import com.warehouse.util.Result;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

public class LoginServlet extends ApiServlet {
    private final UserService service = new UserService();

    // 处理登录，参数含请求响应
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            Map<String, Object> m = readJson(req);
            String username = (String) m.get("username");
            String password = (String) m.get("password");
            Result r = service.login(username, password);
            JsonUtil.write(resp, 200, r);
        });
    }
}
