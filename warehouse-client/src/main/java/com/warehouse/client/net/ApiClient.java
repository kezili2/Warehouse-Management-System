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

public class ApiClient {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String HEADER_TOKEN = "X-Auth-Token";
    private static final String CONTENT_TYPE = "application/json; charset=UTF-8";
    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int READ_TIMEOUT_MS    = 10000;

    private final String base;

    // 默认构造，取会话服务器地址
    public ApiClient() { this(Session.get().getServerUrl()); }
    // 构造客户端，base为服务地址
    public ApiClient(String base) { this.base = base; }

    // 登录，参数为用户名与密码
    public Map<String, Object> login(String username, String password) throws Exception {
        return post("/api/login", Map.of("username", username, "password", password));
    }

    // 自助注册，m为注册信息
    public Map<String, Object> register(Map<String, Object> m) throws Exception {
        return post("/api/register", m);
    }

    // 退出登录，撤销服务端令牌
    public Map<String, Object> logout() throws Exception {
        return post("/api/logout", Map.of());
    }

    // 取经手人下拉用户列表
    public List<Map<String, Object>> listUsers() throws Exception {
        return (List<Map<String, Object>>) get("/api/users", null).get("data");
    }

    // 取管理列表，q为模糊词
    public List<Map<String, Object>> listUsersForManage(String q) throws Exception {
        return (List<Map<String, Object>>) get("/api/users/manage",
                q == null || q.isEmpty() ? null : Map.of("q", q)).get("data");
    }

    // 新增用户，m为用户信息
    public Map<String, Object> addUser(Map<String, Object> m) throws Exception {
        return post("/api/users", m);
    }

    // 删除用户，参数为代码
    public Map<String, Object> deleteUser(String userCode) throws Exception {
        return exchange("DELETE", "/api/users/" + userCode, null, null);
    }

    // 改用户角色，参数含代码与角色
    public Map<String, Object> changeUserRole(String userCode, String role) throws Exception {
        return exchange("PUT", "/api/users/" + userCode, Map.of("role", role), null);
    }

    // 查物料，q为模糊关键词
    public List<Map<String, Object>> searchMaterials(String q) throws Exception {
        return (List<Map<String, Object>>) get("/api/materials",
                q == null || q.isEmpty() ? null : Map.of("q", q)).get("data");
    }

    // 新增物料，m为物料信息
    public Map<String, Object> saveMaterial(Map<String, Object> m) throws Exception {
        return post("/api/materials", m);
    }

    // 改物料，code代码m新值
    public Map<String, Object> updateMaterial(String code, Map<String, Object> m) throws Exception {
        return exchange("PUT", "/api/materials/" + code, m, null);
    }

    // 删物料，code为代码
    public Map<String, Object> deleteMaterial(String code) throws Exception {
        return exchange("DELETE", "/api/materials/" + code, null, null);
    }

    // 取新单号，type类型date日期
    public String nextBillNo(String type, String date) throws Exception {
        Map<String, Object> r = get("/api/bill/next", Map.of("type", type, "date", date));
        return (String) ((Map<String, Object>) r.get("data")).get("billNo");
    }

    // 单物料进出，p为单据
    public Map<String, Object> inoutSingle(Map<String, Object> p) throws Exception {
        return post("/api/inout/single", p);
    }

    // 多物料进出，p含明细
    public Map<String, Object> inoutMulti(Map<String, Object> p) throws Exception {
        return post("/api/inout/multi", p);
    }

    // 查记录，q为查询条件
    public List<Map<String, Object>> searchRecords(Map<String, Object> q) throws Exception {
        return (List<Map<String, Object>>) get("/api/inout/records", q).get("data");
    }

    // 取单据明细，参数为单号
    public Map<String, Object> getBillDetail(String billNo) throws Exception {
        return get("/api/bill/" + billNo, null);
    }

    // 取物料流量统计，参数为起止日期
    public Map<String, Object> statsFlow(String from, String to) throws Exception {
        return get("/api/stats/flow", Map.of("dateFrom", from, "dateTo", to));
    }

    // 取月度进出仓单，month为年月
    public Map<String, Object> statsBills(String month) throws Exception {
        return get("/api/stats/bills", Map.of("month", month));
    }

    // 取年度物料账本，参数含年份物料
    public Map<String, Object> statsLedger(String year, String matCode) throws Exception {
        return get("/api/stats/ledger", Map.of("year", year, "matCode", matCode));
    }

    // GET封装，path路径query参数
    private Map<String, Object> get(String path, Map<String, Object> query) throws Exception {
        return exchange("GET", path, null, query);
    }

    // POST封装，path路径body数据
    private Map<String, Object> post(String path, Object body) throws Exception {
        return exchange("POST", path, body, null);
    }

    // 执行HTTP请求，参数含方法路径体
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

    // 读响应流，is为输入流
    private static byte[] readAll(InputStream is) throws IOException {
        if (is == null) return new byte[0];
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[1024];
        int n;
        while ((n = is.read(buf)) >= 0) b.write(buf, 0, n);
        return b.toByteArray();
    }
}
