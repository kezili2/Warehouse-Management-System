package com.warehouse.service;

import com.warehouse.dao.InoutDao;
import com.warehouse.util.Result;

import java.sql.Date;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** 业务逻辑层：进出仓（子系统2/3）。 */
public class InoutService {
    private static final String TYPE_IN  = "I";
    private static final String TYPE_OUT = "O";

    private final InoutDao dao = new InoutDao();

    public Result single(Map<String, Object> p) throws Exception {
        String type = (String) p.get("ioType");
        if (!isIoType(type)) return Result.err("ioType 必须是 I 或 O");
        String missing = firstMissing(p, "billNo", "matCode", "qty", "opDate", "operator", "handler");
        if (missing != null) return Result.err(missing + " 不能为空");
        return dao.callSingle(type, p);
    }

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

    public Result nextBillNo(String type, String date) throws Exception {
        if (type == null || date == null) return Result.err("type 和 date 不能为空");
        String billNo = dao.nextBillNo(type, Date.valueOf(date));
        return Result.ok(Collections.singletonMap("billNo", billNo));
    }

    public Result searchRecords(Map<String, Object> q) throws Exception {
        return Result.ok(dao.searchRecords(q));
    }

    public Result getBillDetail(String billNo) throws Exception {
        Map<String, Object> m = dao.getBillDetail(billNo);
        return m == null ? Result.err("单据不存在") : Result.ok(m);
    }

    /** 单据归属的操作人员代码；单据不存在返回 null。供 Servlet 做数据隔离校验。 */
    public String getBillOperator(String billNo) throws Exception {
        return dao.getBillOperator(billNo);
    }

    private static boolean isIoType(String type) {
        return TYPE_IN.equals(type) || TYPE_OUT.equals(type);
    }

    /** 返回第一个值为 null 的字段名；全部存在时返回 null。保持原有校验顺序。 */
    private static String firstMissing(Map<String, Object> p, String... keys) {
        for (String key : keys) {
            if (p.get(key) == null) return key;
        }
        return null;
    }
}
