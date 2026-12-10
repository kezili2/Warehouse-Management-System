package com.warehouse.service;

import com.warehouse.dao.StatsDao;
import com.warehouse.util.Result;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class StatsService {
    private static final int MIN_YEAR = 1970;
    private static final int MAX_YEAR = 2100;

    private final StatsDao dao = new StatsDao();

    // 统计物料流量，from起to止
    public Result flow(String from, String to) throws Exception {
        try {
            LocalDate f = date(from, "dateFrom");
            LocalDate t = date(to, "dateTo");
            if (f.isAfter(t)) return Result.err("起始日期不能晚于截止日期");
            List<Map<String, Object>> items = dao.flow(f, t);
            Map<String, Object> min = null;
            for (Map<String, Object> m : items) {
                if (min == null || num(m.get("totalQty")) < num(min.get("totalQty"))) min = m;
            }
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("dateFrom", f.toString());
            data.put("dateTo",   t.toString());
            data.put("items",    items);
            data.put("minFlow",  min);
            return Result.ok(data);
        } catch (IllegalArgumentException e) {
            return Result.err(e.getMessage());
        }
    }

    // 按月取单据，month为年月
    public Result bills(String month) throws Exception {
        try {
            YearMonth ym = yearMonth(month);
            LocalDate f = ym.atDay(1);
            LocalDate t = ym.atEndOfMonth();
            Map<String, Map<String, Object>> groups = new LinkedHashMap<>();
            int totalQty = 0;
            int totalIn = 0;
            int totalOut = 0;
            for (Map<String, Object> r : dao.bills(f, t)) {
                String no = String.valueOf(r.get("billNo"));
                Map<String, Object> head = groups.get(no);
                if (head == null) {
                    head = new LinkedHashMap<>();
                    head.put("billNo",   no);
                    head.put("ioType",   r.get("ioType"));
                    head.put("opDate",   r.get("opDate"));
                    head.put("operator", r.get("operator"));
                    head.put("handler",  r.get("handler"));
                    head.put("remark",   r.get("remark"));
                    head.put("details",  new ArrayList<Map<String, Object>>());
                    groups.put(no, head);
                }
                Map<String, Object> d = new LinkedHashMap<>();
                d.put("matCode", r.get("matCode"));
                d.put("matName", r.get("matName"));
                d.put("qty",     r.get("qty"));
                details(head).add(d);
                int q = num(r.get("qty"));
                totalQty += q;
                if ("I".equals(r.get("ioType"))) totalIn += q;
                else totalOut += q;
            }
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("month",      ym.toString());
            data.put("dateFrom",   f.toString());
            data.put("dateTo",     t.toString());
            data.put("bills",      new ArrayList<>(groups.values()));
            data.put("totalBills", groups.size());
            data.put("totalQty",   totalQty);
            data.put("totalIn",    totalIn);
            data.put("totalOut",   totalOut);
            return Result.ok(data);
        } catch (IllegalArgumentException e) {
            return Result.err(e.getMessage());
        }
    }

    // 取年度账本，year年code物料
    public Result ledger(String year, String code) throws Exception {
        try {
            int y = parseYear(year);
            String matCode = code == null ? "" : code.trim();
            if (matCode.isEmpty()) return Result.err("matCode 不能为空");
            Map<String, Object> material = dao.material(matCode);
            if (material == null) return Result.err("物料不存在：" + matCode);
            LocalDate f = LocalDate.of(y, 1, 1);
            LocalDate t = LocalDate.of(y, 12, 31);
            int opening = dao.openingStock(matCode, f);
            List<Map<String, Object>> rows = new ArrayList<>();
            int balance = opening;
            int totalIn = 0;
            int totalOut = 0;
            for (Map<String, Object> r : dao.ledgerRows(matCode, f, t)) {
                int in = num(r.get("inQty"));
                int out = num(r.get("outQty"));
                balance += in - out;
                totalIn += in;
                totalOut += out;
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("opDate",  r.get("opDate"));
                row.put("inQty",   in);
                row.put("outQty",  out);
                row.put("balance", balance);
                rows.add(row);
            }
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("year",     y);
            data.put("material", material);
            data.put("opening",  opening);
            data.put("rows",     rows);
            data.put("totalIn",  totalIn);
            data.put("totalOut", totalOut);
            data.put("closing",  balance);
            return Result.ok(data);
        } catch (IllegalArgumentException e) {
            return Result.err(e.getMessage());
        }
    }

    // 取单据明细列表，head为表头
    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> details(Map<String, Object> head) {
        return (List<Map<String, Object>>) head.get("details");
    }

    // 解析日期，s文本name字段名
    private static LocalDate date(String s, String name) {
        if (s == null || s.trim().isEmpty()) throw new IllegalArgumentException(name + " 不能为空");
        try {
            return LocalDate.parse(s.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(name + " 格式应为 yyyy-MM-dd");
        }
    }

    // 解析年月，s为文本
    private static YearMonth yearMonth(String s) {
        if (s == null || s.trim().isEmpty()) throw new IllegalArgumentException("month 不能为空");
        try {
            return YearMonth.parse(s.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("month 格式应为 yyyy-MM");
        }
    }

    // 解析年份，s为文本
    private static int parseYear(String s) {
        if (s == null || !s.trim().matches("\\d{4}")) {
            throw new IllegalArgumentException("year 应为 4 位数字");
        }
        int y = Integer.parseInt(s.trim());
        if (y < MIN_YEAR || y > MAX_YEAR) {
            throw new IllegalArgumentException("year 超出允许范围 " + MIN_YEAR + "~" + MAX_YEAR);
        }
        return y;
    }

    // 数值转整数，o为数值对象
    private static int num(Object o) {
        return o instanceof Number ? ((Number) o).intValue() : 0;
    }
}
