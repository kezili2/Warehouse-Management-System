package com.warehouse.client.ui;

import java.util.ArrayList;
import java.util.List;

public class ReportModel {
    private final String title;
    private final String subtitle;
    private final String[] headers;
    private final List<Object[]> rows = new ArrayList<>();
    private final List<String> notes = new ArrayList<>();

    // 构造报表，参数含标题副标题表头
    public ReportModel(String title, String subtitle, String... headers) {
        this.title = title;
        this.subtitle = subtitle;
        this.headers = headers;
    }

    // 添加数据行，cells为单元格值
    public void addRow(Object... cells) {
        rows.add(cells);
    }

    // 添加说明行，text为说明文本
    public void addNote(String text) {
        notes.add(text);
    }

    // 取报表标题
    public String getTitle() { return title; }

    // 取报表副标题
    public String getSubtitle() { return subtitle; }

    // 取表头数组
    public String[] getHeaders() { return headers; }

    // 取数据行列表
    public List<Object[]> getRows() { return rows; }

    // 取说明行列表
    public List<String> getNotes() { return notes; }
}
