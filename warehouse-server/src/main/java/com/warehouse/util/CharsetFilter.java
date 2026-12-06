package com.warehouse.util;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class CharsetFilter implements Filter {
    private static final String UTF8_JSON = "application/json;charset=UTF-8";

    // 设UTF8与跨域，参数含请求响应链
    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        req.setCharacterEncoding("UTF-8");
        HttpServletResponse r = (HttpServletResponse) resp;
        r.setCharacterEncoding("UTF-8");
        r.setContentType(UTF8_JSON);
        r.setHeader("Access-Control-Allow-Origin", "*");
        r.setHeader("Access-Control-Allow-Headers", "Content-Type,X-Auth-Token");
        r.setHeader("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS");
        chain.doFilter(req, resp);
    }
}
