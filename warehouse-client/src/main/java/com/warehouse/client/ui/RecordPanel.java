package com.warehouse.client.ui;

import com.warehouse.client.net.ApiClient;
import com.warehouse.client.net.Session;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

public class RecordPanel extends JPanel {
    private final ApiClient api = new ApiClient();
    private final boolean canViewAll = Session.get().isAdmin();

    private final DatePickerField fromF = new DatePickerField(LocalDate.now().withDayOfMonth(1));
    private final DatePickerField toF   = new DatePickerField(LocalDate.now());
    private final JComboBox<String> matF = new JComboBox<>();
    private final JComboBox<String> opF  = new JComboBox<>();
    private final JTextField rkF   = new JTextField(12);

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"单号", "类型", "物料", "数量", "日期", "操作人员", "经手人", "备注"}, 0) {
        // 禁止编辑，r行c列
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    // 构建记录查询界面
    public RecordPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel q = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        q.setBorder(BorderFactory.createTitledBorder("查询条件"));
        JButton qBtn = new JButton("查询");
        q.add(new JLabel("起"));
        q.add(fromF);
        q.add(new JLabel("止"));
        q.add(toF);
        q.add(new JLabel("物料"));
        q.add(matF);
        if (canViewAll) {
            q.add(new JLabel("操作人员"));
            q.add(opF);
        }
        q.add(new JLabel("备注"));
        q.add(rkF);
        q.add(qBtn);

        String tip = canViewAll
                ? "当前角色：管理员（可查看全部人员的进出仓记录）"
                : "当前角色：操作员（仅显示本人 " + Session.get().getUserCode() + " 的进出仓记录）";
        JLabel scopeTip = new JLabel(tip);
        scopeTip.setBorder(BorderFactory.createEmptyBorder(0, 6, 2, 0));

        JPanel top = new JPanel(new BorderLayout(4, 4));
        top.add(q, BorderLayout.CENTER);
        top.add(scopeTip, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        JScrollPane sp = new JScrollPane(new JTable(model));
        sp.setBorder(BorderFactory.createTitledBorder("查询结果"));
        add(sp, BorderLayout.CENTER);

        matF.setEditable(true);
        UiSupport.reloadMaterials(api, true, matF);
        if (canViewAll) {
            opF.setEditable(false);
            UiSupport.reloadUsers(api, true, opF);
        }

        qBtn.addActionListener(e -> reload(false));
        reload(true);
    }

    // 刷新物料与人员下拉
    public void refreshOptions() {
        UiSupport.reloadMaterials(api, true, matF);
        if (canViewAll) UiSupport.reloadUsers(api, true, opF);
    }

    // 查记录，silent控制空结果弹窗
    private void reload(boolean silentOnEmpty) {
        try {
            Object matSel = matF.getSelectedItem();
            String mat = matSel == null ? "" : matSel.toString();
            if (mat.contains(" - ")) mat = mat.split(" - ", 2)[0];

            Map<String, Object> p = new HashMap<>();
            p.put("dateFrom", fromF.getText().trim());
            p.put("dateTo",   toF.getText().trim());
            p.put("matCode",  mat.trim());
            p.put("remark",   rkF.getText().trim());
            if (canViewAll) {
                Object opSel = opF.getSelectedItem();
                String op = opSel == null ? "" : opSel.toString();
                if (op.contains(" - ")) op = op.split(" - ", 2)[0];
                p.put("operator", op.trim());
            }
            model.setRowCount(0);
            for (Map<String, Object> r : api.searchRecords(p)) {
                model.addRow(new Object[]{r.get("billNo"), "I".equals(r.get("ioType")) ? "进" : "出",
                        r.get("matCode"), r.get("qty"), r.get("opDate"),
                        r.get("operator"), r.get("handler"), r.get("remark")});
            }
            if (model.getRowCount() == 0 && !silentOnEmpty) {
                JOptionPane.showMessageDialog(this, "该条件下没有记录");
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "查询失败：" + ex.getMessage());
        }
    }
}
