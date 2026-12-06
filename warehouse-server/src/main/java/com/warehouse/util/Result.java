package com.warehouse.util;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.Map;

public class Result {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static final String FLAG_OK  = "OK";
    public static final String FLAG_ERR = "ERR";

    public int    code;
    public String flag;
    public String msg;
    public Object data;

    // 成功响应，data为数据
    public static Result ok(Object data) {
        Result r = new Result();
        r.code = 1; r.flag = FLAG_OK; r.msg = "成功"; r.data = data;
        return r;
    }

    // 无数据成功响应
    public static Result ok() { return ok(null); }

    // 失败响应，msg为消息
    public static Result err(String msg) {
        Result r = new Result();
        r.code = 0; r.flag = FLAG_ERR; r.msg = msg;
        return r;
    }

    // 失败响应，code码msg消息
    public static Result err(int code, String msg) {
        Result r = new Result();
        r.code = code; r.flag = FLAG_ERR; r.msg = msg;
        return r;
    }

    // 序列化为JSON字符串
    public String toJson() {
        try {
            return MAPPER.writeValueAsString(this);
        } catch (Exception e) {
            return "{\"code\":0,\"flag\":\"ERR\",\"msg\":\"serialize error\"}";
        }
    }

    // 解析请求体，body为JSON文本
    @SuppressWarnings("unchecked")
    public static Map<String, Object> parse(String body) throws Exception {
        if (body == null || body.isEmpty()) return new LinkedHashMap<>();
        return MAPPER.readValue(body, Map.class);
    }
}
