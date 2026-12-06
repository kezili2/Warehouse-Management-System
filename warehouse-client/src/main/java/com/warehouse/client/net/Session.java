package com.warehouse.client.net;

public class Session {
    private static final Session I = new Session();

    private static final String DEFAULT_SERVER_URL = "http://localhost:8080/warehouse";
    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_USER  = "USER";

    // 私有构造，实现单例
    private Session() {}

    // 取唯一会话实例
    public static Session get() { return I; }

    private String serverUrl = DEFAULT_SERVER_URL;
    private String userCode;
    private String realName;
    private String address;
    private String token;
    private String role = ROLE_USER;

    // 取服务器地址
    public String getServerUrl() { return serverUrl; }
    // 设服务器地址，s为URL
    public void setServerUrl(String s) { this.serverUrl = s; }

    // 取用户代码
    public String getUserCode() { return userCode; }
    // 取真实姓名
    public String getRealName() { return realName; }
    // 取家庭住址
    public String getAddress()  { return address; }
    // 取登录令牌
    public String getToken()    { return token; }
    // 取角色
    public String getRole()     { return role; }

    // 判断是否管理员
    public boolean isAdmin() { return ROLE_ADMIN.equals(role); }

    // 取角色中文名
    public String getRoleName() { return isAdmin() ? "管理员" : "操作员"; }

    // 设置登录用户，参数含代码姓名令牌角色
    public void setUser(String userCode, String realName, String address,
                        String token, String role) {
        this.userCode = userCode;
        this.realName = realName;
        this.address  = address;
        this.token    = token;
        this.role     = (role == null || role.isEmpty()) ? ROLE_USER : role;
    }

    // 清除本地会话信息
    public void clear() {
        this.userCode = null;
        this.realName = null;
        this.address  = null;
        this.token    = null;
        this.role     = ROLE_USER;
    }
}
