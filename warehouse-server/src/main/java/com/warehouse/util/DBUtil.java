package com.warehouse.util;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * 数据库工具：极简实现，每次获取一个新连接。
 * 连接、语句、结果集统一由各 DAO 用 try-with-resources 关闭。
 * 报告里可写"可替换为 HikariCP / Druid 以提升并发性能"。
 */
public class DBUtil {
    private static String driver;
    private static String url;
    private static String user;
    private static String pwd;

    static {
        try (InputStream in = DBUtil.class.getClassLoader()
                .getResourceAsStream("db.properties")) {
            Properties p = new Properties();
            p.load(in);
            driver = p.getProperty("jdbc.driver");
            url    = p.getProperty("jdbc.url");
            user   = p.getProperty("jdbc.username");
            pwd    = p.getProperty("jdbc.password");
            Class.forName(driver);
        } catch (Exception e) {
            throw new RuntimeException("加载 db.properties 失败", e);
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, pwd);
    }
}
