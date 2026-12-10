package com.warehouse.dao;

import com.warehouse.util.DBUtil;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class StatsDao {

    // 汇总物料进出流量，from起to止
    public List<Map<String, Object>> flow(LocalDate from, LocalDate to) throws Exception {
        String sql = "SELECT m.mat_code, m.mat_name, m.spec, m.unit, " +
                     "IFNULL(SUM(IF(i.io_type='I', i.qty, 0)), 0) AS in_qty, " +
                     "IFNULL(SUM(IF(i.io_type='O', i.qty, 0)), 0) AS out_qty " +
                     "FROM warehouse_material m " +
                     "LEFT JOIN warehouse_inout i ON i.mat_code = m.mat_code " +
                     "AND i.op_date BETWEEN ? AND ? " +
                     "GROUP BY m.mat_code, m.mat_name, m.spec, m.unit " +
                     "ORDER BY m.mat_code";
        List<Map<String, Object>> out = new ArrayList<>();
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("matCode",  rs.getString(1));
                    m.put("matName",  rs.getString(2));
                    m.put("spec",     rs.getString(3));
                    m.put("unit",     rs.getString(4));
                    m.put("inQty",    rs.getInt(5));
                    m.put("outQty",   rs.getInt(6));
                    m.put("totalQty", rs.getInt(5) + rs.getInt(6));
                    out.add(m);
                }
            }
        }
        return out;
    }

    // 查月度单据明细，from起to止
    public List<Map<String, Object>> bills(LocalDate from, LocalDate to) throws Exception {
        String sql = "SELECT i.bill_no, i.io_type, i.op_date, i.operator, i.handler, i.remark, " +
                     "i.mat_code, m.mat_name, i.qty " +
                     "FROM warehouse_inout i " +
                     "LEFT JOIN warehouse_material m ON m.mat_code = i.mat_code " +
                     "WHERE i.op_date BETWEEN ? AND ? " +
                     "ORDER BY i.bill_no, i.mat_code";
        List<Map<String, Object>> out = new ArrayList<>();
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("billNo",  rs.getString(1));
                    m.put("ioType",  rs.getString(2));
                    m.put("opDate",  rs.getDate(3).toString());
                    m.put("operator", rs.getString(4));
                    m.put("handler", rs.getString(5));
                    m.put("remark",  rs.getString(6));
                    m.put("matCode", rs.getString(7));
                    m.put("matName", rs.getString(8));
                    m.put("qty",     rs.getInt(9));
                    out.add(m);
                }
            }
        }
        return out;
    }

    // 查物料档案，code为物料代码
    public Map<String, Object> material(String code) throws Exception {
        String sql = "SELECT mat_code, mat_name, spec, unit, stock FROM warehouse_material WHERE mat_code=?";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("matCode", rs.getString(1));
                m.put("matName", rs.getString(2));
                m.put("spec",    rs.getString(3));
                m.put("unit",    rs.getString(4));
                m.put("stock",   rs.getInt(5));
                return m;
            }
        }
    }

    // 倒推年初库存，code代码from年初
    public int openingStock(String code, LocalDate from) throws Exception {
        String sql = "SELECT m.stock - IFNULL((SELECT SUM(IF(i.io_type='I', i.qty, -i.qty)) " +
                     "FROM warehouse_inout i WHERE i.mat_code = m.mat_code AND i.op_date >= ?), 0) " +
                     "FROM warehouse_material m WHERE m.mat_code = ?";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setString(2, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    // 按日汇总进出，参数含代码起止
    public List<Map<String, Object>> ledgerRows(String code, LocalDate from, LocalDate to) throws Exception {
        String sql = "SELECT op_date, " +
                     "SUM(IF(io_type='I', qty, 0)) AS in_qty, " +
                     "SUM(IF(io_type='O', qty, 0)) AS out_qty " +
                     "FROM warehouse_inout " +
                     "WHERE mat_code=? AND op_date BETWEEN ? AND ? " +
                     "GROUP BY op_date ORDER BY op_date";
        List<Map<String, Object>> out = new ArrayList<>();
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setDate(2, Date.valueOf(from));
            ps.setDate(3, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("opDate", rs.getDate(1).toString());
                    m.put("inQty",  rs.getInt(2));
                    m.put("outQty", rs.getInt(3));
                    out.add(m);
                }
            }
        }
        return out;
    }
}
