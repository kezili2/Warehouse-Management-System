package com.warehouse.client.ui;

import com.warehouse.client.net.ApiClient;
import com.warehouse.client.net.Session;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class ReportPanel extends JPanel {
    private static final String P_FLOW_CN   = "物料统计程序";
    private static final String P_FLOW_EN   = "MaterialFlowStatistics";
    private static final String P_BILL_CN   = "打印进出仓单程序";
    private static final String P_BILL_EN   = "MonthlyInoutBillPrint";
    private static final String P_LEDGER_CN = "打印仓库账本程序";
    private static final String P_LEDGER_EN = "MaterialLedgerPrint";

    private final ApiClient api = new ApiClient();
    private final JTextField classF = new JTextField("软件工程2402", 12);
    private final JTextField seatF = new JTextField("01", 4);
    private final JTabbedPane sub = new JTabbedPane();
    private final boolean[] loaded = {false, false, false};
    private final FlowPage flowPage = new FlowPage();
    private final BillPage billPage = new BillPage();
    private final LedgerPage ledgerPage = new LedgerPage();

    // 构建统计与报表界面
    public ReportPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        add(namingPanel(), BorderLayout.NORTH);
        sub.addTab("物料流量统计 MaterialFlowStatistics", flowPage);
        sub.addTab("月度进出仓单 MonthlyInoutBillPrint", billPage);
        sub.addTab("仓库账本 MaterialLedgerPrint", ledgerPage);
        sub.addChangeListener(e -> loadIfNeeded(sub.getSelectedIndex()));
        add(sub, BorderLayout.CENTER);
    }

    // 刷新下拉并按需加载
    public void refreshOptions() {
        ledgerPage.reloadMaterials();
        loadIfNeeded(sub.getSelectedIndex());
    }

    // 构建程序命名栏，无参数
    private JPanel namingPanel() {
        JPanel fields = UiSupport.row(new JLabel("班级"), classF, new JLabel("座号"), seatF);
        fields.setBorder(BorderFactory.createTitledBorder(
                "程序命名（班级＋座号＋中英文程序名）"));
        JLabel tip = new JLabel("导出文件名 = 班级_座号_程序中文名(英文名)_日期；三个程序对应下方三个子页");
        JPanel box = new JPanel(new BorderLayout(4, 4));
        box.add(fields, BorderLayout.CENTER);
        box.add(tip, BorderLayout.SOUTH);
        return box;
    }

    // 首次显示子页时静默查询，idx为页号
    private void loadIfNeeded(int idx) {
        if (idx < 0 || idx >= loaded.length || loaded[idx]) return;
        loaded[idx] = true;
        if (idx == 0) flowPage.query(true);
        else if (idx == 1) billPage.query(true);
        else ledgerPage.query(true);
    }

    // 构建导出按钮栏，参数含程序名与模型
    private JPanel exportBar(String cn, String en, Supplier<ReportModel> supplier) {
        JButton word = new JButton("导出 Word");
        JButton excel = new JButton("导出 Excel");
        JButton pdf = new JButton("导出 PDF");
        JButton print = new JButton("打印");
        word.addActionListener(e -> export(supplier.get(), cn, en, "docx", 0));
        excel.addActionListener(e -> export(supplier.get(), cn, en, "xlsx", 1));
        pdf.addActionListener(e -> export(supplier.get(), cn, en, "pdf", 2));
        print.addActionListener(e -> doPrint(supplier.get()));
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        p.add(word);
        p.add(excel);
        p.add(pdf);
        p.add(print);
        return p;
    }

    // 导出报表，参数含模型程序名与格式
    private void export(ReportModel model, String cn, String en, String ext, int kind) {
        if (model.getRows().isEmpty()) {
            JOptionPane.showMessageDialog(this, "请先查询出数据再导出报表");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("保存报表");
        chooser.setSelectedFile(new File(chooser.getCurrentDirectory(), fileName(cn, en, ext)));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = chooser.getSelectedFile();
        try {
            String msg;
            if (kind == 0) {
                ReportExporter.exportDocx(model, f);
                msg = "已导出 Word 文档：" + f.getAbsolutePath();
            } else if (kind == 1) {
                ReportExporter.exportXlsx(model, f);
                msg = "已导出 Excel 工作簿：" + f.getAbsolutePath();
            } else {
                msg = ReportExporter.exportPdf(model, f);
            }
            JOptionPane.showMessageDialog(this, msg);
        } catch (Exception ex) {
            error(ex);
        }
    }

    // 打印报表，model为报表模型
    private void doPrint(ReportModel model) {
        if (model.getRows().isEmpty()) {
            JOptionPane.showMessageDialog(this, "请先查询出数据再打印");
            return;
        }
        try {
            JOptionPane.showMessageDialog(this, ReportExporter.print(model));
        } catch (Exception ex) {
            error(ex);
        }
    }

    // 生成导出文件名，参数含程序名与扩展名
    private String fileName(String cn, String en, String ext) {
        String cls = classF.getText().trim().isEmpty() ? "班级" : classF.getText().trim();
        String seat = seatF.getText().trim().isEmpty() ? "座号" : seatF.getText().trim();
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        return safe(cls) + "_" + safe(seat) + "_" + safe(cn) + "(" + safe(en) + ")_"
                + date + "." + ext;
    }

    // 清洗文件名片段，s为原文
    private static String safe(String s) {
        return s.replaceAll("[\\\\/:*?\"<>|]", "");
    }

    // 取响应数据，resp为响应体
    @SuppressWarnings("unchecked")
    private static Map<String, Object> data(Map<String, Object> resp) {
        if (!"OK".equals(resp.get("flag"))) {
            throw new IllegalStateException(String.valueOf(resp.get("msg")));
        }
        return (Map<String, Object>) resp.get("data");
    }

    // 取列表字段，m数据key键名
    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> rows(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v instanceof List ? (List<Map<String, Object>>) v : new ArrayList<>();
    }

    // 显示错误，ex为异常
    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, "操作失败：" + ex.getMessage());
    }

    private class FlowPage extends JPanel {
        private final DatePickerField fromF = new DatePickerField(LocalDate.now().withDayOfMonth(1));
        private final DatePickerField toF = new DatePickerField(LocalDate.now());
        private final ReportChart chart = new ReportChart();
        private final JLabel minLabel = new JLabel("流动量最小的物料：请点击【统计】");
        private final DefaultTableModel model = new DefaultTableModel(
                new Object[]{"物料代码", "物料名称", "规格", "计量单位",
                             "进仓量", "出仓量", "流动量"}, 0) {
            // 禁止编辑，r行c列
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        private Map<String, Object> result;

        // 构建物料统计页
        FlowPage() {
            setLayout(new BorderLayout(8, 8));
            setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            JButton qBtn = new JButton("统计");
            qBtn.addActionListener(e -> query(false));
            JPanel q = UiSupport.row(new JLabel("起始日期"), fromF,
                    new JLabel("截止日期"), toF, qBtn);
            q.setBorder(BorderFactory.createTitledBorder("统计时间范围"));
            add(q, BorderLayout.NORTH);

            JTable table = new JTable(model);
            JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                    new JScrollPane(chart), new JScrollPane(table));
            split.setResizeWeight(0.55);
            split.setDividerLocation(240);
            add(split, BorderLayout.CENTER);

            JPanel south = new JPanel(new BorderLayout(4, 4));
            south.add(minLabel, BorderLayout.NORTH);
            south.add(exportBar(P_FLOW_CN, P_FLOW_EN, this::buildModel), BorderLayout.SOUTH);
            add(south, BorderLayout.SOUTH);
        }

        // 查询流量数据，silent静默失败
        @SuppressWarnings("unchecked")
        private void query(boolean silent) {
            try {
                Map<String, Object> d = data(api.statsFlow(
                        fromF.getText().trim(), toF.getText().trim()));
                this.result = d;
                List<Map<String, Object>> items = rows(d, "items");
                model.setRowCount(0);
                for (Map<String, Object> r : items) {
                    model.addRow(new Object[]{r.get("matCode"), r.get("matName"),
                            r.get("spec"), r.get("unit"), r.get("inQty"),
                            r.get("outQty"), r.get("totalQty")});
                }
                Map<String, Object> min = (Map<String, Object>) d.get("minFlow");
                chart.setData(items, min == null ? "" : String.valueOf(min.get("matCode")));
                minLabel.setText(min == null ? "流动量最小的物料：无" :
                        "流动量最小的物料：" + min.get("matCode") + " " + min.get("matName")
                        + "（进仓 " + min.get("inQty") + " + 出仓 " + min.get("outQty")
                        + " = " + min.get("totalQty") + " " + min.get("unit") + "）");
            } catch (Exception ex) {
                if (!silent) error(ex);
            }
        }

        // 构建流量报表，无参数
        @SuppressWarnings("unchecked")
        private ReportModel buildModel() {
            Map<String, Object> d = result == null ? new HashMap<>() : result;
            ReportModel m = new ReportModel("物料进出仓流量统计表",
                    "统计期间：" + d.get("dateFrom") + " 至 " + d.get("dateTo")
                            + "    制表人：" + Session.get().getRealName(),
                    "物料代码", "物料名称", "规格", "计量单位",
                    "进仓量", "出仓量", "流动量");
            for (Map<String, Object> r : rows(d, "items")) {
                m.addRow(r.get("matCode"), r.get("matName"), r.get("spec"), r.get("unit"),
                        r.get("inQty"), r.get("outQty"), r.get("totalQty"));
            }
            Map<String, Object> min = (Map<String, Object>) d.get("minFlow");
            m.addNote("流动量 = 进仓量 + 出仓量；流动量最小的物料："
                    + (min == null ? "无" : min.get("matCode") + " " + min.get("matName")
                    + "，流动量 " + min.get("totalQty") + " " + min.get("unit")));
            m.addNote("制表时间：" + LocalDate.now()
                    + "    制表人：" + Session.get().getRealName());
            return m;
        }
    }

    private class BillPage extends JPanel {
        private final JComboBox<Integer> yearF = new JComboBox<>();
        private final JComboBox<Integer> monthF = new JComboBox<>();
        private final JLabel sumLabel = new JLabel("单据数：请点击【查询单据】");
        private final DefaultTableModel model = new DefaultTableModel(
                new Object[]{"单号", "日期", "类型", "物料代码", "物料名称",
                             "数量", "操作人员", "经手人", "备注"}, 0) {
            // 禁止编辑，r行c列
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        private Map<String, Object> result;

        // 构建月度单据页
        BillPage() {
            setLayout(new BorderLayout(8, 8));
            setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            int now = LocalDate.now().getYear();
            for (int y = now - 5; y <= now + 1; y++) yearF.addItem(y);
            for (int m = 1; m <= 12; m++) monthF.addItem(m);
            yearF.setSelectedItem(now);
            monthF.setSelectedItem(LocalDate.now().getMonthValue());
            JButton qBtn = new JButton("查询单据");
            qBtn.addActionListener(e -> query(false));
            JPanel q = UiSupport.row(new JLabel("年份"), yearF,
                    new JLabel("月份"), monthF, qBtn);
            q.setBorder(BorderFactory.createTitledBorder("选择月份（按单号顺序打印）"));
            add(q, BorderLayout.NORTH);
            add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);

            JPanel south = new JPanel(new BorderLayout(4, 4));
            south.add(sumLabel, BorderLayout.NORTH);
            south.add(exportBar(P_BILL_CN, P_BILL_EN, this::buildModel), BorderLayout.SOUTH);
            add(south, BorderLayout.SOUTH);
        }

        // 查询月度单据，silent静默失败
        private void query(boolean silent) {
            try {
                int y = (Integer) yearF.getSelectedItem();
                int mo = (Integer) monthF.getSelectedItem();
                Map<String, Object> d = data(api.statsBills(String.format("%d-%02d", y, mo)));
                this.result = d;
                model.setRowCount(0);
                for (Map<String, Object> b : rows(d, "bills")) {
                    String no = String.valueOf(b.get("billNo"));
                    String type = "I".equals(b.get("ioType")) ? "进仓" : "出仓";
                    for (Map<String, Object> it : rows(b, "details")) {
                        model.addRow(new Object[]{no, b.get("opDate"), type,
                                it.get("matCode"), it.get("matName"), it.get("qty"),
                                b.get("operator"), b.get("handler"), b.get("remark")});
                    }
                }
                sumLabel.setText("单据数：" + d.get("totalBills")
                        + "    进仓合计：" + d.get("totalIn")
                        + "    出仓合计：" + d.get("totalOut")
                        + "    数量合计：" + d.get("totalQty"));
            } catch (Exception ex) {
                if (!silent) error(ex);
            }
        }

        // 构建月度单据报表，无参数
        private ReportModel buildModel() {
            Map<String, Object> d = result == null ? new HashMap<>() : result;
            ReportModel m = new ReportModel(d.get("month") + " 进出仓单表",
                    "按单号顺序排列    制表人：" + Session.get().getRealName(),
                    "单号", "日期", "类型", "物料代码", "物料名称",
                    "数量", "操作人员", "经手人", "备注");
            for (Map<String, Object> b : rows(d, "bills")) {
                String no = String.valueOf(b.get("billNo"));
                String type = "I".equals(b.get("ioType")) ? "进仓" : "出仓";
                for (Map<String, Object> it : rows(b, "details")) {
                    m.addRow(no, b.get("opDate"), type, it.get("matCode"),
                            it.get("matName"), it.get("qty"), b.get("operator"),
                            b.get("handler"), b.get("remark"));
                }
            }
            m.addNote("共 " + d.get("totalBills") + " 张单据；进仓合计 "
                    + d.get("totalIn") + "，出仓合计 " + d.get("totalOut")
                    + "，数量合计 " + d.get("totalQty"));
            m.addNote("制表时间：" + LocalDate.now()
                    + "    制表人：" + Session.get().getRealName());
            return m;
        }
    }

    private class LedgerPage extends JPanel {
        private final JComboBox<Integer> yearF = new JComboBox<>();
        private final JComboBox<String> matF = new JComboBox<>();
        private final JLabel sumLabel = new JLabel("请选择年份与物料后点击【查询账本】");
        private final DefaultTableModel model = new DefaultTableModel(
                new Object[]{"日期", "进仓量", "出仓量", "库存量"}, 0) {
            // 禁止编辑，r行c列
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        private Map<String, Object> result;

        // 构建仓库账本页
        LedgerPage() {
            setLayout(new BorderLayout(8, 8));
            setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            int now = LocalDate.now().getYear();
            for (int y = now - 5; y <= now + 1; y++) yearF.addItem(y);
            yearF.setSelectedItem(now);
            matF.setEditable(false);
            UiSupport.reloadMaterials(api, false, matF);
            JButton qBtn = new JButton("查询账本");
            qBtn.addActionListener(e -> query(false));
            JPanel q = UiSupport.row(new JLabel("年份"), yearF,
                    new JLabel("物料"), matF, qBtn);
            q.setBorder(BorderFactory.createTitledBorder("选择年份与物料"));
            add(q, BorderLayout.NORTH);
            add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);

            JPanel south = new JPanel(new BorderLayout(4, 4));
            south.add(sumLabel, BorderLayout.NORTH);
            south.add(exportBar(P_LEDGER_CN, P_LEDGER_EN, this::buildModel), BorderLayout.SOUTH);
            add(south, BorderLayout.SOUTH);
        }

        // 刷新物料下拉，无参数
        private void reloadMaterials() {
            UiSupport.reloadMaterials(api, false, matF);
        }

        // 取选中物料代码，无参数
        private String matCode() {
            Object v = matF.getSelectedItem();
            String s = v == null ? "" : v.toString();
            return s.contains(" - ") ? s.split(" - ", 2)[0] : s;
        }

        // 查询年度账本，silent静默失败
        @SuppressWarnings("unchecked")
        private void query(boolean silent) {
            try {
                String code = matCode();
                if (code.isEmpty()) {
                    if (!silent) JOptionPane.showMessageDialog(ReportPanel.this, "请先选择物料");
                    return;
                }
                Map<String, Object> d = data(api.statsLedger(
                        String.valueOf(yearF.getSelectedItem()), code));
                this.result = d;
                Map<String, Object> mat = (Map<String, Object>) d.get("material");
                model.setRowCount(0);
                model.addRow(new Object[]{"年初", 0, 0, d.get("opening")});
                for (Map<String, Object> r : rows(d, "rows")) {
                    model.addRow(new Object[]{r.get("opDate"), r.get("inQty"),
                            r.get("outQty"), r.get("balance")});
                }
                sumLabel.setText("物料：" + mat.get("matCode") + " " + mat.get("matName")
                        + "  规格：" + mat.get("spec") + "  单位：" + mat.get("unit")
                        + "    年初库存：" + d.get("opening")
                        + "  进仓合计：" + d.get("totalIn")
                        + "  出仓合计：" + d.get("totalOut")
                        + "  年末结存：" + d.get("closing"));
            } catch (Exception ex) {
                if (!silent) error(ex);
            }
        }

        // 构建仓库账本报表，无参数
        @SuppressWarnings("unchecked")
        private ReportModel buildModel() {
            Map<String, Object> d = result == null ? new HashMap<>() : result;
            Map<String, Object> mat = d.get("material") instanceof Map
                    ? (Map<String, Object>) d.get("material") : new HashMap<>();
            ReportModel m = new ReportModel(d.get("year") + " 年物料仓库账本",
                    "物料代码：" + mat.get("matCode") + "  名称：" + mat.get("matName")
                            + "  规格：" + mat.get("spec") + "  计量单位：" + mat.get("unit")
                            + "    制表人：" + Session.get().getRealName(),
                    "日期", "进仓量", "出仓量", "库存量");
            m.addRow("年初", 0, 0, d.get("opening"));
            for (Map<String, Object> r : rows(d, "rows")) {
                m.addRow(r.get("opDate"), r.get("inQty"), r.get("outQty"), r.get("balance"));
            }
            m.addNote("年初库存 " + d.get("opening") + "；进仓合计 " + d.get("totalIn")
                    + "；出仓合计 " + d.get("totalOut")
                    + "；年末结存 " + d.get("closing"));
            m.addNote("说明：库存量 = 年初库存 + 累计进仓 - 累计出仓；年初库存由当前库存倒推。");
            m.addNote("制表时间：" + LocalDate.now()
                    + "    制表人：" + Session.get().getRealName());
            return m;
        }
    }
}
