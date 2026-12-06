package com.warehouse.util;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class AuthFilter implements Filter {

    public static final String HEADER_TOKEN   = "X-Auth-Token";
    public static final String ATTR_IDENTITY = "auth.identity";
    public static final String ATTR_TOKEN    = "auth.token";

    private static final String PATH_LOGIN    = "/api/login";
    private static final String PATH_REGISTER = "/api/register";

    // 初始化过滤器，cfg为配置
    @Override
    public void init(FilterConfig cfg) {}

    // 销毁过滤器
    @Override
    public void destroy() {}

    // 鉴权拦截，参数含请求响应链
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String uri = req.getRequestURI();
        String ctx = req.getContextPath();
        String path = uri.startsWith(ctx) ? uri.substring(ctx.length()) : uri;

        if (PATH_LOGIN.equals(path) || PATH_REGISTER.equals(path)) {
            chain.doFilter(request, response);
            return;
        }

        String token = req.getHeader(HEADER_TOKEN);
        AuthStore.Identity id = AuthStore.resolve(token);
        if (id == null) {
            JsonUtil.write(resp, 401, Result.err("未登录或会话已失效，请重新登录"));
            return;
        }

        req.setAttribute(ATTR_IDENTITY, id);
        req.setAttribute(ATTR_TOKEN, token);
        chain.doFilter(request, response);
    }

    // 取当前身份，req为请求
    public static AuthStore.Identity identity(HttpServletRequest req) {
        return (AuthStore.Identity) req.getAttribute(ATTR_IDENTITY);
    }

    // 要求管理员，参数含请求响应
    public static boolean requireAdmin(HttpServletRequest req, HttpServletResponse resp) {
        AuthStore.Identity id = identity(req);
        if (id == null || !id.isAdmin()) {
            JsonUtil.write(resp, 403, Result.err("权限不足：仅管理员可执行此操作"));
            return false;
        }
        return true;
    }
}
