package com.warehouse.service;

import com.warehouse.dao.MaterialDao;
import com.warehouse.util.Result;

import java.util.Map;

public class MaterialService {
    private final MaterialDao dao = new MaterialDao();

    // 查物料，q为关键词
    public Result search(String q) throws Exception {
        return Result.ok(dao.search(q));
    }

    // 按码查物料，code为代码
    public Result findByCode(String code) throws Exception {
        Map<String, Object> m = dao.findByCode(code);
        return m == null ? Result.err("物料不存在") : Result.ok(m);
    }

    // 新增物料并校验，m为字段
    public Result insert(Map<String, Object> m) throws Exception {
        if (isEmpty(m.get("matName"))) return Result.err("物料名称不能为空");
        if (isEmpty(m.get("matCode"))) {
            m.put("matCode", dao.nextCode());
        } else if (dao.findByCode((String) m.get("matCode")) != null) {
            return Result.err("物料代码已存在");
        }
        dao.insert(m);
        return Result.ok(m);
    }

    // 修改物料，code码m字段
    public Result update(String code, Map<String, Object> m) throws Exception {
        if (dao.findByCode(code) == null) return Result.err("物料不存在");
        dao.update(code, m);
        return Result.ok("修改成功");
    }

    // 删除物料，code为代码
    public Result delete(String code) throws Exception {
        dao.delete(code);
        return Result.ok("删除成功");
    }

    // 判空，v为值
    private static boolean isEmpty(Object v) {
        return v == null || v.toString().isEmpty();
    }
}
