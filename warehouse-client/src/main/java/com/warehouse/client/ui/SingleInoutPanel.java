package com.warehouse.client.ui;

import com.warehouse.client.net.ApiClient;
import com.warehouse.client.net.Session;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

public class SingleInoutPanel extends JPanel {
    private final ApiClient api = new ApiClient();

    private final JTextField billF   = new JTextField(15);
    private final DatePickerField dateF = new DatePickerField(LocalDate.now());
    private final JRadioButton inR  = new JRadioButton("进仓", true);
    private final JRadioButton outR = new JRadioButton("出仓");
    private final JComboBox<String> matF     = new JComboBox<>();
    private final JTextField qtyF            = new JTextField(20);
    private final JComboBox<String> handF    = new JComboBox<>();
    private final JTextField remarkF         = new JTextField(20);
    private final JLabel   curOp             = new JLabel();

    private final JComboBox<String> matFilterQ = new JComboBox<>();

    private final DefaultTableModel recModel = new DefaultTableModel(
            new Object[]{"单号", "类型", "物料", "数量", "日期", "操作人员", "经手人", "备注"}, 0) {
        // 禁止编辑，r行c列
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    // 构建单物料进出界面
    public SingleInoutPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("单据录入"));
        ButtonGroup bg = new ButtonGroup();
        bg.add(inR);
        bg.add(outR);
        JButton genBtn = new JButton("刷新单号");
        JButton okBtn  = new JButton("提交");

        addRow(form, 0, "单据类型", UiSupport.row(inR, outR), "单    号", UiSupport.row(billF, genBtn));
        addRow(form, 1, "日    期", dateF,                     "操 作 员", curOp);
        addRow(form, 2, "物    料", matF,                      "数    量", UiSupport.row(qtyF));
        addRow(form, 3, "经 手 人", handF,                     "备    注", UiSupport.row(remarkF, okBtn));

        add(form, BorderLayout.NORTH);

        JPanel mid = new JPanel(new BorderLayout(4, 4));
        mid.setBorder(BorderFactory.createTitledBorder("进出仓记录"));
        JPanel q = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JTextField fromF = new JTextField(12);
        JTextField toF   = new JTextField(12);
        JTextField rkF   = new JTextField(9);
        fromF.setText(LocalDate.now().withDayOfMonth(1).toString());
        toF.setText(LocalDate.now().toString());
        JButton qBtn = new JButton("查询");
        q.add(new JLabel("起"));
        q.add(fromF);
        q.add(new JLabel("止"));
        q.add(toF);
        q.add(new JLabel("物料"));
        q.add(matFilterQ);
        q.add(new JLabel("备注"));
        q.add(rkF);
        q.add(qBtn);
        mid.add(q, BorderLayout.NORTH);
        mid.add(new JScrollPane(new JTable(recModel)), BorderLayout.CENTER);
        add(mid, BorderLayout.CENTER);

        curOp.setText(Session.get().getRealName() + "（" + Session.get().getUserCode() + "）");
        matF.setEditable(true);
        matFilterQ.setEditable(true);
        UiSupport.reloadMaterials(api, true, matF, matFilterQ);
        UiSupport.reloadUsers(api, false, handF);

        billF.setEditable(false);
        billF.setToolTipText("单号由服务端自动生成：进/出标记 + 日期 + 三位流水号");
        genBill();

        dateF.setOnDateChanged(this::genBill);
        genBtn.addActionListener(e -> genBill());
        okBtn.addActionListener(e -> submit());
        inR.addActionListener(e -> genBill());
        outR.addActionListener(e -> genBill());
        qBtn.addActionListener(e -> reloadRecords(fromF.getText(), toF.getText(),
                String.valueOf(matFilterQ.getSelectedItem()), rkF.getText()));
    }

    // 加表单行，参数含行列标签组件
    private void addRow(JPanel form, int row, String l1, JComponent c1, String l2, JComponent c2) {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 8, 4, 4);
        g.anchor = GridBagConstraints.EAST;
        g.gridx = 0; g.gridy = row; form.add(new JLabel(l1), g);
        g.anchor = GridBagConstraints.WEST;
        g.fill  = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;
        g.gridx = 1; form.add(c1, g);
        g.anchor = GridBagConstraints.EAST;
        g.fill  = GridBagConstraints.NONE;
        g.weightx = 0;
        g.gridx = 2; form.add(new JLabel(l2), g);
        g.anchor = GridBagConstraints.WEST;
        g.fill  = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;
        g.gridx = 3; form.add(c2, g);
    }

    // 按类型日期生成单号
    private void genBill() {
        try {
            String type = inR.isSelected() ? "I" : "O";
            billF.setText(api.nextBillNo(type, dateF.getText().trim()));
        } catch (Exception ex) {
            billF.setText("");
            JOptionPane.showMessageDialog(this, "生成单号失败：" + ex.getMessage());
        }
    }

    // 刷新物料与经手人下拉
    public void refreshOptions() {
        UiSupport.reloadMaterials(api, true, matF, matFilterQ);
        UiSupport.reloadUsers(api, false, handF);
    }

    // 提交单物料进出单据
    private void submit() {
        if (billF.getText().trim().isEmpty()) genBill();
        if (billF.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "单号生成失败，请检查服务端连接后重试");
            return;
        }
        try {
            String type = inR.isSelected() ? "I" : "O";
            Map<String, Object> p = new HashMap<>();
            p.put("ioType",   type);
            p.put("billNo",   billF.getText().trim());
            p.put("matCode",  String.valueOf(matF.getSelectedItem()).split(" - ")[0].trim());
            p.put("qty",      Integer.parseInt(qtyF.getText().trim()));
            p.put("opDate",   dateF.getText().trim());
            p.put("operator", Session.get().getUserCode());
            p.put("handler",  String.valueOf(handF.getSelectedItem()).split(" - ")[0].trim());
            p.put("remark",   remarkF.getText().trim());
            Map<String, Object> r = api.inoutSingle(p);
            JOptionPane.showMessageDialog(this, r.get("msg"));
            if ("OK".equals(r.get("flag"))) {
                remarkF.setText("");
                qtyF.setText("");
                UiSupport.reloadMaterials(api, true, matF, matFilterQ);
                genBill();
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "数量必须是整数");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "提交失败：" + ex.getMessage());
        }
    }

    // 查记录，参数含起止物料备注
    private void reloadRecords(String from, String to, String mat, String remark) {
        try {
            Map<String, Object> q = new HashMap<>();
            q.put("dateFrom", from);
            q.put("dateTo",   to);
            if (mat != null && !mat.isEmpty() && mat.contains(" - ")) {
                mat = mat.split(" - ")[0];
            }
            q.put("matCode",  mat);
            q.put("remark",   remark);
            recModel.setRowCount(0);
            for (Map<String, Object> r : api.searchRecords(q)) {
                recModel.addRow(new Object[]{r.get("billNo"), "I".equals(r.get("ioType")) ? "进" : "出",
                        r.get("matCode"), r.get("qty"), r.get("opDate"),
                        r.get("operator"), r.get("handler"), r.get("remark")});
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "查询失败：" + ex.getMessage());
        }
    }
}
