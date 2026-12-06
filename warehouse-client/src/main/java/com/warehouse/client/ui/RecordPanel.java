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
import java.util.List;
import java.util.Map;

/** 进出仓记录查询：独立 Tab，与三大功能并列。
 *  可见范围由服务端按角色强制：ADMIN 全部人员，USER 仅本人。 */
public class RecordPanel extends JPanel {
    private final ApiClient api = new ApiClient();
    private final boolean canViewAll = Session.get().isAdmin();

    private final DatePickerField fromF = new DatePickerField(LocalDate.now().withDayOfMonth(1));
    private final DatePickerField toF   = new DatePickerField(LocalDate.now());
    private final JComboBox<String> matF = new JComboBox<>();
    private final JComboBox<String> opF  = new JComboBox<>();   // 管理员按人员筛选
    private final JTextField rkF   = new JTextField(12);

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"单号", "类型", "物料", "数量", "日期", "操作人员", "经手人", "备注"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    public RecordPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        // 顶部：查询条件 + 数据范围提示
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
            q.add(opF);   // 仅管理员可按人员筛选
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

        // 中部：结果表格
        JScrollPane sp = new JScrollPane(new JTable(model));
        sp.setBorder(BorderFactory.createTitledBorder("查询结果"));
        add(sp, BorderLayout.CENTER);

        // 初始化
        matF.setEditable(true);
        loadMaterials();
        if (canViewAll) {
            opF.setEditable(false);
            loadUsers();
        }

        // 事件
        qBtn.addActionListener(e -> reload(false));
        // 面板首次显示时静默查一遍当月记录（构造期不要弹窗，否则登录后会误以为报错）
        reload(true);
    }

    /** 切到本 Tab 时由 MainFrame 调用：重新拉取物料（及管理员的人员）下拉，保留当前选择。 */
    public void refreshOptions() {
        loadMaterials();
        if (canViewAll) loadUsers();
    }

    private void loadMaterials() {
        try {
            List<Map<String, Object>> data = api.searchMaterials(null);
            String selected = (String) matF.getSelectedItem();
            matF.removeAllItems();
            matF.addItem("");
            for (Map<String, Object> m : data) {
                matF.addItem(m.get("matCode") + " - " + m.get("matName"));
            }
            if (selected != null) matF.setSelectedItem(selected);
        } catch (Exception ignored) {
            // 物料下拉加载失败时保留已有选项，不阻断查询
        }
    }

    /** 管理员专用：加载人员下拉，空项表示「全部人员」。 */
    private void loadUsers() {
        try {
            List<Map<String, Object>> data = api.listUsers();
            String selected = (String) opF.getSelectedItem();
            opF.removeAllItems();
            opF.addItem("");
            for (Map<String, Object> u : data) {
                opF.addItem(u.get("userCode") + " - " + u.get("realName"));
            }
            if (selected != null) opF.setSelectedItem(selected);
        } catch (Exception ignored) {
            // 人员下拉加载失败时保留已有选项，不阻断查询
        }
    }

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
            // 只有管理员传 operator（按人员筛选）；操作员不传，
            // 由服务端无条件锁定为本人，客户端无法篡改越权。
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
