package com.warehouse.util;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 服务端会话仓库（RBAC 的身份来源）。
 * 登录成功后签发随机令牌，令牌到身份的映射只保存在服务端内存；
 * 客户端只持有令牌字符串，无法通过自行声明角色来提权。
 */
public final class AuthStore {

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_USER  = "USER";

    /** 一次登录会话对应的身份，创建后不可修改。 */
    public static final class Identity {
        public final String userCode;
        public final String realName;
        public final String role;

        public Identity(String userCode, String realName, String role) {
            this.userCode = userCode;
            this.realName = realName;
            this.role = (role == null || role.isEmpty()) ? ROLE_USER : role;
        }

        public boolean isAdmin() {
            return ROLE_ADMIN.equals(this.role);
        }
    }

    private static final Map<String, Identity> SESSIONS = new ConcurrentHashMap<String, Identity>();

    private AuthStore() {}

    /** 签发令牌并登记身份。 */
    public static String issue(String userCode, String realName, String role) {
        String token = UUID.randomUUID().toString().replace("-", "");
        SESSIONS.put(token, new Identity(userCode, realName, role));
        return token;
    }

    /** 解析令牌；未登录或会话失效返回 null。 */
    public static Identity resolve(String token) {
        if (token == null || token.trim().isEmpty()) return null;
        return SESSIONS.get(token.trim());
    }

    /** 撤销令牌（退出登录）。 */
    public static void revoke(String token) {
        if (token != null) SESSIONS.remove(token.trim());
    }
}
