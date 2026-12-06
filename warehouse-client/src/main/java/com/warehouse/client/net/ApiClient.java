package com.warehouse.client.net;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** HTTP 客户端：基于 HttpURLConnection，无需第三方 HTTP 库。
 *  统一返回 {code, flag, msg, data} 解析后的 Map。
 *  登录后所有请求自动携带 X-Auth-Token，令牌由 Session 保管。 */
public class ApiClient {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String HEADER_TOKEN = "X-Auth-Token";
    private static final String CONTENT_TYPE = "application/json; charset=UTF-8";
    /** 切 Tab 会触发同步的下拉刷新请求，设超时以免服务端不可用时卡住界面线程。 */
    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int READ_TIMEOUT_MS    = 10000;

    private final String base;

    public ApiClient() { this(Session.get().getServerUrl()); }
    public ApiClient(String base) { this.base = base; }

    public Map<String, Object> login(String username, String password) throws Exception {
        return post("/api/login", Map.of("username", username, "password", password));
    }

    /** 自助注册（无需令牌）：服务端固定创建 USER 账号，不传 role / userCode。 */
    public Map<String, Object> register(Map<String, Object> m) throws Exception {
        return post("/api/register", m);
    }

    /** 退出登录：通知服务端撤销当前令牌（需携带有效令牌）。 */
    public Map<String, Object> logout() throws Exception {
        return post("/api/logout", Map.of());
    }

    public List<Map<String, Object>> listUsers() throws Exception {
        return (List<Map<String, Object>>) get("/api/users", null).get("data");
    }

    /** 用户管理列表（仅 ADMIN）：含角色，支持模糊查询。 */
    public List<Map<String, Object>> listUsersForManage(String q) throws Exception {
        return (List<Map<String, Object>>) get("/api/users/manage",
                q == null || q.isEmpty() ? null : Map.of("q", q)).get("data");
    }

    public Map<String, Object> addUser(Map<String, Object> m) throws Exception {
        return post("/api/users", m);
    }

    public Map<String, Object> deleteUser(String userCode) throws Exception {
        return exchange("DELETE", "/api/users/" + userCode, null, null);
    }

    public List<Map<String, Object>> searchMaterials(String q) throws Exception {
        return (List<Map<String, Object>>) get("/api/materials",
                q == null || q.isEmpty() ? null : Map.of("q", q)).get("data");
    }

    public Map<String, Object> saveMaterial(Map<String, Object> m) throws Exception {
        return post("/api/materials", m);
    }

    public Map<String, Object> updateMaterial(String code, Map<String, Object> m) throws Exception {
        return exchange("PUT", "/api/materials/" + code, m, null);
    }

    public Map<String, Object> deleteMaterial(String code) throws Exception {
        return exchange("DELETE", "/api/materials/" + code, null, null);
    }

    public String nextBillNo(String type, String date) throws Exception {
        Map<String, Object> r = get("/api/bill/next", Map.of("type", type, "date", date));
        return (String) ((Map<String, Object>) r.get("data")).get("billNo");
    }

    public Map<String, Object> inoutSingle(Map<String, Object> p) throws Exception {
        return post("/api/inout/single", p);
    }

    public Map<String, Object> inoutMulti(Map<String, Object> p) throws Exception {
        return post("/api/inout/multi", p);
    }

    public List<Map<String, Object>> searchRecords(Map<String, Object> q) throws Exception {
        return (List<Map<String, Object>>) get("/api/inout/records", q).get("data");
    }

    public Map<String, Object> getBillDetail(String billNo) throws Exception {
        return get("/api/bill/" + billNo, null);
    }

    // ---------- 底层 HTTP ----------
    private Map<String, Object> get(String path, Map<String, Object> query) throws Exception {
        return exchange("GET", path, null, query);
    }

    private Map<String, Object> post(String path, Object body) throws Exception {
        return exchange("POST", path, body, null);
    }

    private Map<String, Object> exchange(String method, String path, Object body,
                                         Map<String, Object> query) throws Exception {
        StringBuilder url = new StringBuilder(base).append(path);
        if (query != null && !query.isEmpty()) {
            url.append("?");
            boolean first = true;
            for (Map.Entry<String, Object> e : query.entrySet()) {
                if (e.getValue() == null) continue;
                if (!first) url.append("&");
                url.append(e.getKey()).append("=")
                   .append(URLEncoder.encode(e.getValue().toString(), StandardCharsets.UTF_8.name()));
                first = false;
            }
        }
        HttpURLConnection c = (HttpURLConnection) new URL(url.toString()).openConnection();
        c.setConnectTimeout(CONNECT_TIMEOUT_MS);
        c.setReadTimeout(READ_TIMEOUT_MS);
        c.setRequestMethod(method);
        c.setRequestProperty("Content-Type", CONTENT_TYPE);
        // 统一携带登录令牌；身份由服务端从令牌解析，客户端不自报角色或用户代码
        String token = Session.get().getToken();
        if (token != null && !token.isEmpty()) c.setRequestProperty(HEADER_TOKEN, token);
        if (body != null) {
            c.setDoOutput(true);
            try (OutputStream os = c.getOutputStream()) {
                os.write(MAPPER.writeValueAsBytes(body));
            }
        }
        int status = c.getResponseCode();
        InputStream is = status >= 400 ? c.getErrorStream() : c.getInputStream();
        String text = new String(readAll(is), StandardCharsets.UTF_8);
        if (text.isEmpty()) return Map.of("code", 0, "flag", "ERR", "msg", "空响应");
        @SuppressWarnings("unchecked")
        Map<String, Object> r = MAPPER.readValue(text, Map.class);
        return r;
    }

    private static byte[] readAll(InputStream is) throws IOException {
        if (is == null) return new byte[0];
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[1024];
        int n;
        while ((n = is.read(buf)) >= 0) b.write(buf, 0, n);
        return b.toByteArray();
    }
}
