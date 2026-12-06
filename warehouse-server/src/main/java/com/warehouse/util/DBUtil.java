package com.warehouse.util;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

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

    // 获取新数据库连接
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, pwd);
    }
}
