package com.warehouse.util;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;

public class JsonUtil {
    // 私有构造，工具类不可实例化
    private JsonUtil() {}

    // 写JSON响应，参数含状态与结果
    public static void write(HttpServletResponse resp, int status, Result r) {
        resp.setStatus(status);
        try (PrintWriter w = resp.getWriter()) {
            w.print(r.toJson());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
