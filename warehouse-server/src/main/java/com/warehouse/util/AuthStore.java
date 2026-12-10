package com.warehouse.util;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AuthStore {

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_USER  = "USER";

    public static final class Identity {
        public final String userCode;
        public final String realName;
        public final String role;

        // 构造身份，参数含代码姓名角色
        public Identity(String userCode, String realName, String role) {
            this.userCode = userCode;
            this.realName = realName;
            this.role = (role == null || role.isEmpty()) ? ROLE_USER : role;
        }

        // 判断是否管理员
        public boolean isAdmin() {
            return ROLE_ADMIN.equals(role);
        }
    }

    private static final Map<String, Identity> SESSIONS = new ConcurrentHashMap<>();

    // 私有构造，工具类不可实例化
    private AuthStore() {}

    // 签发令牌，参数含代码姓名角色
    public static String issue(String userCode, String realName, String role) {
        String token = UUID.randomUUID().toString().replace("-", "");
        SESSIONS.put(token, new Identity(userCode, realName, role));
        return token;
    }

    // 解析令牌，token为令牌
    public static Identity resolve(String token) {
        if (token == null || token.trim().isEmpty()) return null;
        return SESSIONS.get(token.trim());
    }

    // 撤销令牌，token为令牌
    public static void revoke(String token) {
        if (token != null) SESSIONS.remove(token.trim());
    }

    // 按用户撤销令牌，code为用户代码
    public static void revokeByUser(String userCode) {
        if (userCode == null || userCode.trim().isEmpty()) return;
        for (Map.Entry<String, Identity> e : SESSIONS.entrySet()) {
            if (userCode.equals(e.getValue().userCode)) SESSIONS.remove(e.getKey());
        }
    }
}
