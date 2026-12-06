package com.warehouse.client.net;

/** 当前会话：登录用户信息 + 服务器地址 + 登录令牌 + 角色。
 *  客户端中**绝不保存**数据库账号密码；角色只用于界面呈现与按钮可用性，
 *  真正的权限判定一律在服务端 AuthFilter 完成（客户端隐藏按钮不构成安全边界）。 */
public class Session {
    private static final Session I = new Session();

    private static final String DEFAULT_SERVER_URL = "http://localhost:8080/warehouse";
    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_USER  = "USER";

    private Session() {}

    public static Session get() { return I; }

    private String serverUrl = DEFAULT_SERVER_URL;
    private String userCode;
    private String realName;
    private String address;
    private String token;
    private String role = ROLE_USER;

    public String getServerUrl() { return serverUrl; }
    public void setServerUrl(String s) { this.serverUrl = s; }

    public String getUserCode() { return userCode; }
    public String getRealName() { return realName; }
    public String getAddress()  { return address; }
    public String getToken()    { return token; }
    public String getRole()     { return role; }

    /** 是否管理员。仅用于界面控制，服务端仍会独立校验。 */
    public boolean isAdmin() { return ROLE_ADMIN.equals(role); }

    /** 角色中文名，用于标题栏、状态栏与「关于」窗口。 */
    public String getRoleName() { return isAdmin() ? "管理员" : "操作员"; }

    public void setUser(String userCode, String realName, String address,
                        String token, String role) {
        this.userCode = userCode;
        this.realName = realName;
        this.address  = address;
        this.token    = token;
        this.role     = (role == null || role.isEmpty()) ? ROLE_USER : role;
    }

    /** 退出登录：丢弃本地身份与令牌，避免旧会话信息残留。 */
    public void clear() {
        this.userCode = null;
        this.realName = null;
        this.address  = null;
        this.token    = null;
        this.role     = ROLE_USER;
    }
}
