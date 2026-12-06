package com.warehouse.servlet;

import com.warehouse.util.JsonUtil;
import com.warehouse.util.Result;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.util.Map;

public abstract class ApiServlet extends HttpServlet {

    @FunctionalInterface
    protected interface Action {
        // 业务动作，无参数
        void run() throws Exception;
    }

    // 执行动作并包装异常，参数含响应
    protected void handle(HttpServletResponse resp, Action action) {
        try {
            action.run();
        } catch (Exception e) {
            JsonUtil.write(resp, 500, Result.err("服务器异常：" + e.getMessage()));
        }
    }

    // 读请求体转Map，req为请求
    protected static Map<String, Object> readJson(HttpServletRequest req) throws Exception {
        BufferedReader br = req.getReader();
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        return Result.parse(sb.toString());
    }

    // 去首尾斜杠，p为路径
    protected static String trimPath(String p) {
        if (p == null) return "";
        if (p.startsWith("/")) p = p.substring(1);
        if (p.endsWith("/"))   p = p.substring(0, p.length() - 1);
        return p;
    }
}
