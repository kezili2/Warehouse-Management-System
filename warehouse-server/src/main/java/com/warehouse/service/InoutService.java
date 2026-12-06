package com.warehouse.service;

import com.warehouse.dao.InoutDao;
import com.warehouse.util.Result;

import java.sql.Date;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class InoutService {
    private static final String TYPE_IN  = "I";
    private static final String TYPE_OUT = "O";

    private final InoutDao dao = new InoutDao();

    // 校验并提交单物料，p为单据
    public Result single(Map<String, Object> p) throws Exception {
        String type = (String) p.get("ioType");
        if (!isIoType(type)) return Result.err("ioType 必须是 I 或 O");
        String missing = firstMissing(p, "billNo", "matCode", "qty", "opDate", "operator", "handler");
        if (missing != null) return Result.err(missing + " 不能为空");
        return dao.callSingle(type, p);
    }

    // 校验并提交多物料，p为单据
    @SuppressWarnings("unchecked")
    public Result multi(Map<String, Object> p) throws Exception {
        String type = (String) p.get("ioType");
        if (!isIoType(type)) return Result.err("ioType 必须是 I 或 O");
        String missing = firstMissing(p, "billNo", "opDate", "operator", "handler");
        if (missing != null) return Result.err(missing + " 不能为空");
        List<Map<String, Object>> items = (List<Map<String, Object>>) p.get("items");
        if (items == null || items.isEmpty()) return Result.err("物料明细不能为空");
        return dao.callMulti(type, p, items);
    }

    // 取新单号，type类型date日期
    public Result nextBillNo(String type, String date) throws Exception {
        if (type == null || date == null) return Result.err("type 和 date 不能为空");
        String billNo = dao.nextBillNo(type, Date.valueOf(date));
        return Result.ok(Collections.singletonMap("billNo", billNo));
    }

    // 查记录，q为条件
    public Result searchRecords(Map<String, Object> q) throws Exception {
        return Result.ok(dao.searchRecords(q));
    }

    // 取单据明细，billNo单号
    public Result getBillDetail(String billNo) throws Exception {
        Map<String, Object> m = dao.getBillDetail(billNo);
        return m == null ? Result.err("单据不存在") : Result.ok(m);
    }

    // 取单据归属，billNo单号
    public String getBillOperator(String billNo) throws Exception {
        return dao.getBillOperator(billNo);
    }

    // 判进出类型，type为类型
    private static boolean isIoType(String type) {
        return TYPE_IN.equals(type) || TYPE_OUT.equals(type);
    }

    // 找首个空字段，keys为键名
    private static String firstMissing(Map<String, Object> p, String... keys) {
        for (String key : keys) {
            if (p.get(key) == null) return key;
        }
        return null;
    }
}
