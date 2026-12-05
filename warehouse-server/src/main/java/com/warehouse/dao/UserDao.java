package com.warehouse.dao;

import com.warehouse.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 人员档案 / 登录 DAO */
public class UserDao {

    /** 根据用户名+密码查询用户（含真实姓名、家庭住址与角色）。 */
    public Map<String, Object> login(String username, String password) throws Exception {
        String sql = "SELECT user_code, real_name, address, role FROM warehouse_user " +
                     "WHERE username=? AND password=SHA2(?,256)";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> m = new HashMap<>();
                    m.put("userCode", rs.getString(1));
                    m.put("realName", rs.getString(2));
                    m.put("address",  rs.getString(3));
                    m.put("role",     rs.getString(4));
                    return m;
                }
                return null;
            }
        }
    }

    /** 全部用户（用于"经手人"下拉）。 */
    public List<Map<String, Object>> list() throws Exception {
        String sql = "SELECT user_code, real_name FROM warehouse_user ORDER BY user_code";
        List<Map<String, Object>> out = new ArrayList<>();
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> m = new HashMap<>();
                m.put("userCode", rs.getString(1));
                m.put("realName", rs.getString(2));
                out.add(m);
            }
        }
        return out;
    }

    /** 用户管理列表（含角色，不返回密码摘要），支持代码/登录名/姓名模糊查询。 */
    public List<Map<String, Object>> listForManage(String q) throws Exception {
        String sql = "SELECT user_code, username, real_name, address, role FROM warehouse_user " +
                     "WHERE (? IS NULL OR user_code LIKE CONCAT('%',?,'%') " +
                     "    OR username  LIKE CONCAT('%',?,'%') " +
                     "    OR real_name LIKE CONCAT('%',?,'%')) " +
                     "ORDER BY user_code";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            String kw = (q == null || q.trim().isEmpty()) ? null : q.trim();
            for (int i = 0; i < 4; i++) ps.setString(i + 1, kw);
            try (ResultSet rs = ps.executeQuery()) {
                List<Map<String, Object>> out = new ArrayList<>();
                while (rs.next()) {
                    Map<String, Object> m = new HashMap<>();
                    m.put("userCode", rs.getString(1));
                    m.put("username", rs.getString(2));
                    m.put("realName", rs.getString(3));
                    m.put("address",  rs.getString(4));
                    m.put("role",     rs.getString(5));
                    out.add(m);
                }
                return out;
            }
        }
    }

    public Map<String, Object> findByUserCode(String userCode) throws Exception {
        String sql = "SELECT user_code, username, real_name, address, role " +
                     "FROM warehouse_user WHERE user_code=?";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userCode);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Map<String, Object> m = new HashMap<>();
                m.put("userCode", rs.getString(1));
                m.put("username", rs.getString(2));
                m.put("realName", rs.getString(3));
                m.put("address",  rs.getString(4));
                m.put("role",     rs.getString(5));
                return m;
            }
        }
    }

    public boolean usernameExists(String username) throws Exception {
        String sql = "SELECT COUNT(*) FROM warehouse_user WHERE username=?";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /** 生成下一个用户代码：U + 3 位流水，如 U003。 */
    public String nextUserCode() throws Exception {
        String sql = "SELECT MAX(CAST(SUBSTRING(user_code,2) AS UNSIGNED)) " +
                     "FROM warehouse_user WHERE user_code LIKE 'U%'";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int seq = 1;
            if (rs.next()) seq = rs.getInt(1) + 1;
            return "U" + String.format("%03d", seq);
        }
    }

    /** 新增用户；密码在 SQL 中用 SHA2(?,256) 摘要后入库，不保存明文。 */
    public void insert(Map<String, Object> m) throws Exception {
        String sql = "INSERT INTO warehouse_user(user_code,username,password,real_name,address,role) " +
                     "VALUES(?,?,SHA2(?,256),?,?,?)";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, (String) m.get("userCode"));
            ps.setString(2, (String) m.get("username"));
            ps.setString(3, (String) m.get("password"));
            ps.setString(4, (String) m.get("realName"));
            ps.setString(5, (String) m.get("address"));
            ps.setString(6, (String) m.get("role"));
            ps.executeUpdate();
        }
    }

    public int countAdmins() throws Exception {
        String sql = "SELECT COUNT(*) FROM warehouse_user WHERE role='ADMIN'";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /** 该用户是否已被进出仓记录引用（作为操作人员或经手人）。 */
    public int countInoutRefs(String userCode) throws Exception {
        String sql = "SELECT COUNT(*) FROM warehouse_inout WHERE operator=? OR handler=?";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userCode);
            ps.setString(2, userCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public void delete(String userCode) throws Exception {
        String sql = "DELETE FROM warehouse_user WHERE user_code=?";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userCode);
            ps.executeUpdate();
        }
    }
}
