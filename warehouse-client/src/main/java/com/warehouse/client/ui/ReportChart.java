package com.warehouse.client.ui;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ReportChart extends JPanel {
    private static final Color IN_COLOR  = new Color(79, 129, 189);
    private static final Color OUT_COLOR = new Color(224, 128, 48);
    private static final Color GRID      = new Color(220, 220, 220);
    private static final Color AXIS      = new Color(110, 110, 110);
    private static final Color HIGHLIGHT = new Color(198, 40, 40);
    private static final int LEFT = 58;
    private static final int RIGHT = 18;
    private static final int TOP = 54;
    private static final int BOTTOM = 56;
    private static final int GROUP_MIN = 96;

    private List<Map<String, Object>> items = new ArrayList<>();
    private String minCode = "";

    // 构造统计图，无参数
    public ReportChart() {
        setBackground(Color.WHITE);
        setFont(new Font("宋体", Font.PLAIN, 12));
    }

    // 设置图形数据，参数含列表与最小代码
    public void setData(List<Map<String, Object>> rows, String code) {
        this.items = rows == null ? new ArrayList<>() : rows;
        this.minCode = code == null ? "" : code;
        revalidate();
        repaint();
    }

    // 计算画布首选大小，无参数
    @Override
    public Dimension getPreferredSize() {
        int w = Math.max(720, LEFT + RIGHT + items.size() * GROUP_MIN);
        return new Dimension(w, 320);
    }

    // 绘制柱状统计图，g为画笔
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setFont(getFont());
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, getWidth(), getHeight());

        g2.setColor(new Color(40, 40, 40));
        g2.setFont(getFont().deriveFont(Font.BOLD, 15f));
        g2.drawString("各物料进出仓流量统计图（流动量 = 进仓量 + 出仓量）", LEFT, 24);
        g2.setFont(getFont());
        legend(g2);

        if (items.isEmpty()) {
            g2.setColor(AXIS);
            g2.drawString("当前时间范围内没有物料流量数据", LEFT + 20, TOP + 90);
            g2.dispose();
            return;
        }

        int w = getWidth();
        int h = getHeight();
        int plotW = w - LEFT - RIGHT;
        int plotH = h - TOP - BOTTOM;
        int max = 1;
        for (Map<String, Object> m : items) {
            max = Math.max(max, num(m.get("inQty")));
            max = Math.max(max, num(m.get("outQty")));
        }
        int scaleMax = Math.max(4, (int) Math.ceil(max / 4.0) * 4);
        double groupW = (double) plotW / items.size();
        int barW = (int) Math.min(30, groupW / 3.2);

        grid(g2, plotW, plotH, scaleMax);

        for (int i = 0; i < items.size(); i++) {
            Map<String, Object> m = items.get(i);
            double cx = LEFT + groupW * (i + 0.5);
            int in = num(m.get("inQty"));
            int out = num(m.get("outQty"));
            int hIn = (int) (in * (double) plotH / scaleMax);
            int hOut = (int) (out * (double) plotH / scaleMax);
            int xIn = (int) (cx - barW - 3);
            int xOut = (int) (cx + 3);
            int base = TOP + plotH;

            g2.setColor(IN_COLOR);
            g2.fillRect(xIn, base - hIn, barW, hIn);
            g2.setColor(OUT_COLOR);
            g2.fillRect(xOut, base - hOut, barW, hOut);

            g2.setColor(new Color(70, 70, 70));
            value(g2, String.valueOf(in), xIn + barW / 2, base - hIn - 5);
            value(g2, String.valueOf(out), xOut + barW / 2, base - hOut - 5);

            String code = String.valueOf(m.get("matCode"));
            g2.setColor(AXIS);
            center(g2, code, (int) cx, base + 20);
            String name = String.valueOf(m.get("matName"));
            if (name != null && !name.isEmpty() && !"null".equals(name)) {
                center(g2, name, (int) cx, base + 37);
            }

            if (code.equals(minCode)) {
                g2.setColor(HIGHLIGHT);
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT,
                        BasicStroke.JOIN_MITER, 10f, new float[]{4f, 3f}, 0f));
                g2.drawRect((int) (cx - groupW / 2 + 3), TOP - 16,
                        (int) groupW - 6, plotH + 16);
                g2.setStroke(new BasicStroke(1f));
                g2.setFont(getFont().deriveFont(Font.BOLD));
                center(g2, "流动量最小", (int) cx, TOP - 4);
                g2.setFont(getFont());
            }
        }
        g2.dispose();
    }

    // 绘制图例，g2为画笔
    private void legend(Graphics2D g2) {
        int x = LEFT;
        int y = 38;
        g2.setColor(IN_COLOR);
        g2.fillRect(x, y - 9, 12, 10);
        g2.setColor(AXIS);
        g2.drawString("进仓量", x + 17, y);
        x += 78;
        g2.setColor(OUT_COLOR);
        g2.fillRect(x, y - 9, 12, 10);
        g2.setColor(AXIS);
        g2.drawString("出仓量", x + 17, y);
        x += 78;
        g2.setColor(HIGHLIGHT);
        g2.drawString("虚线框 = 流动量最小的物料", x + 4, y);
    }

    // 绘制网格与刻度，参数含宽高上限
    private void grid(Graphics2D g2, int plotW, int plotH, int scaleMax) {
        g2.setFont(getFont());
        for (int i = 0; i <= 4; i++) {
            int y = TOP + plotH - (int) (plotH * (double) i / 4);
            g2.setColor(GRID);
            g2.drawLine(LEFT, y, LEFT + plotW, y);
            g2.setColor(AXIS);
            String label = String.valueOf(scaleMax * i / 4);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(label, LEFT - fm.stringWidth(label) - 8, y + 4);
        }
        g2.setColor(AXIS);
        g2.drawLine(LEFT, TOP, LEFT, TOP + plotH);
        g2.drawLine(LEFT, TOP + plotH, LEFT + plotW, TOP + plotH);
    }

    // 绘制柱顶数值，参数含文本与坐标
    private void value(Graphics2D g2, String text, int cx, int y) {
        center(g2, text, cx, Math.max(TOP + 12, y));
    }

    // 居中绘制文本，参数含文本与坐标
    private void center(Graphics2D g2, String text, int cx, int y) {
        if (text == null) return;
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, cx - fm.stringWidth(text) / 2, y);
    }

    // 数值转整数，o为数值对象
    private static int num(Object o) {
        return o instanceof Number ? ((Number) o).intValue() : 0;
    }
}
