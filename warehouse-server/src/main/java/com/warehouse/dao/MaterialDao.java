package com.warehouse.dao;

import com.warehouse.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MaterialDao {

    // 模糊查物料，q为关键词
    public List<Map<String, Object>> search(String q) throws Exception {
        String sql = "SELECT mat_code, mat_name, spec, unit, stock, remark " +
                     "FROM warehouse_material " +
                     "WHERE (? IS NULL OR mat_code LIKE CONCAT('%',?,'%') " +
                     "    OR mat_name LIKE CONCAT('%',?,'%') " +
                     "    OR spec     LIKE CONCAT('%',?,'%')) " +
                     "ORDER BY mat_code";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            String kw = (q == null || q.trim().isEmpty()) ? null : q.trim();
            for (int i = 0; i < 4; i++) ps.setString(i + 1, kw);
            return rows(ps);
        }
    }

    // 按码查物料，code为代码
    public Map<String, Object> findByCode(String code) throws Exception {
        String sql = "SELECT mat_code, mat_name, spec, unit, stock, remark " +
                     "FROM warehouse_material WHERE mat_code=?";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, code);
            List<Map<String, Object>> rs = rows(ps);
            return rs.isEmpty() ? null : rs.get(0);
        }
    }

    // 生成下一个物料代码
    public String nextCode() throws Exception {
        String prefix = "M" + new SimpleDateFormat("yyyyMMdd").format(new Date());
        String sql = "SELECT MAX(mat_code) FROM warehouse_material WHERE mat_code LIKE CONCAT(?, '%')";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, prefix);
            try (ResultSet rs = ps.executeQuery()) {
                int seq = 1;
                if (rs.next() && rs.getString(1) != null) {
                    seq = Integer.parseInt(rs.getString(1).substring(prefix.length())) + 1;
                }
                return prefix + String.format("%03d", seq);
            }
        }
    }

    // 插入物料，m为字段
    public void insert(Map<String, Object> m) throws Exception {
        String sql = "INSERT INTO warehouse_material(mat_code,mat_name,spec,unit,stock,remark) " +
                     "VALUES(?,?,?,?,?,?)";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, (String) m.get("matCode"));
            ps.setString(2, (String) m.get("matName"));
            ps.setString(3, (String) m.get("spec"));
            ps.setString(4, (String) m.getOrDefault("unit", "个"));
            ps.setInt   (5, (Integer) m.getOrDefault("stock", 0));
            ps.setString(6, (String) m.get("remark"));
            ps.executeUpdate();
        }
    }

    // 更新物料，code码m新值
    public void update(String code, Map<String, Object> m) throws Exception {
        String sql = "UPDATE warehouse_material SET mat_name=?, spec=?, unit=?, stock=?, remark=? " +
                     "WHERE mat_code=?";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, (String) m.get("matName"));
            ps.setString(2, (String) m.get("spec"));
            ps.setString(3, (String) m.getOrDefault("unit", "个"));
            ps.setInt   (4, (Integer) m.getOrDefault("stock", 0));
            ps.setString(5, (String) m.get("remark"));
            ps.setString(6, code);
            ps.executeUpdate();
        }
    }

    // 删除物料，code为代码
    public void delete(String code) throws Exception {
        String sql = "DELETE FROM warehouse_material WHERE mat_code=?";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, code);
            ps.executeUpdate();
        }
    }

    // 结果集转列表，ps为语句
    private List<Map<String, Object>> rows(PreparedStatement ps) throws SQLException {
        List<Map<String, Object>> out = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> m = new HashMap<>();
                m.put("matCode", rs.getString("mat_code"));
                m.put("matName", rs.getString("mat_name"));
                m.put("spec",    rs.getString("spec"));
                m.put("unit",    rs.getString("unit"));
                m.put("stock",   rs.getInt("stock"));
                m.put("remark",  rs.getString("remark"));
                out.add(m);
            }
        }
        return out;
    }
}
