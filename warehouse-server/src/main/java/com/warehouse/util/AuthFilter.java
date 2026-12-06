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

/**
 * 统一鉴权过滤器：拦截 /api/*，仅 /api/login 与 /api/register 放行。
 * 这两个接口是「尚未持有令牌」时的入口：登录换取令牌，注册自助开通普通操作员账号。
 * 其余请求必须携带 X-Auth-Token；过滤器把解析出的身份写入 request 属性，
 * 业务 Servlet 一律从该属性取身份，不信任客户端自报的角色或用户代码。
 */
public class AuthFilter implements Filter {

    public static final String HEADER_TOKEN   = "X-Auth-Token";
    public static final String ATTR_IDENTITY = "auth.identity";
    public static final String ATTR_TOKEN    = "auth.token";

    private static final String PATH_LOGIN    = "/api/login";
    private static final String PATH_REGISTER = "/api/register";

    @Override
    public void init(FilterConfig cfg) {}

    @Override
    public void destroy() {}

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String uri = req.getRequestURI();
        String ctx = req.getContextPath();
        String path = uri.startsWith(ctx) ? uri.substring(ctx.length()) : uri;

        // 登录 / 注册不能要求令牌，否则用户永远拿不到第一个令牌
        // 注册接口的安全边界在 UserService：角色写死 USER，不接受客户端自报 role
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

    /** 取当前请求的身份；过滤器已保证非 null。 */
    public static AuthStore.Identity identity(HttpServletRequest req) {
        return (AuthStore.Identity) req.getAttribute(ATTR_IDENTITY);
    }

    /** 要求管理员角色；不满足时已写出 403，调用方直接 return 即可。 */
    public static boolean requireAdmin(HttpServletRequest req, HttpServletResponse resp) {
        AuthStore.Identity id = identity(req);
        if (id == null || !id.isAdmin()) {
            JsonUtil.write(resp, 403, Result.err("权限不足：仅管理员可执行此操作"));
            return false;
        }
        return true;
    }
}
