package com.warehouse.client.ui;

import com.warehouse.client.net.ApiClient;
import com.warehouse.client.net.Session;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.HashMap;
import java.util.Map;

public class  UserPanel extends JPanel {
    private static final Color DENIED_COLOR = new Color(0xA3, 0x2D, 0x2D);

    private final ApiClient api = new ApiClient();
    private final boolean canManage = Session.get().isAdmin();

    private final JTextField qF = new JTextField(16);
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"用户代码", "登录名", "姓名", "住址", "角色"}, 0) {
        // 禁止编辑，r行c列
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    private final JTextField       codeF = new JTextField(8);
    private final JTextField       userF = new JTextField(10);
    private final JPasswordField   pwdF  = new JPasswordField(10);
    private final JTextField       nameF = new JTextField(10);
    private final JTextField       addrF = new JTextField(14);
    private final JComboBox<String> roleF = new JComboBox<>(new String[]{"USER", "ADMIN"});

    // 构建用户管理界面
    public UserPanel() {
        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("模糊查询："));
        top.add(qF);
        JButton searchBtn  = new JButton("查询");
        JButton addBtn     = new JButton("新增");
        JButton deleteBtn  = new JButton("删除选中");
        JButton grantBtn   = new JButton("授权为管理员");
        JButton revokeBtn  = new JButton("撤销管理员");
        JButton clearBtn   = new JButton("清空表单");
        JButton refreshBtn = new JButton("刷新");
        top.add(searchBtn);
        top.add(addBtn);
        top.add(deleteBtn);
        top.add(grantBtn);
        top.add(revokeBtn);
        top.add(clearBtn);
        top.add(refreshBtn);
        JLabel tip = new JLabel("  仅管理员可管理人员档案；选中用户可授权或撤销管理员");
        top.add(tip);
        add(top, BorderLayout.NORTH);

        table.setRowHeight(22);
        table.getSelectionModel().addListSelectionListener(e -> fillFormFromTable());
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
        form.setBorder(BorderFactory.createTitledBorder("新增用户（用户代码留空 = 自动生成）"));
        form.add(new JLabel("用户代码")); form.add(codeF);
        form.add(new JLabel("登录名"));   form.add(userF);
        form.add(new JLabel("密码"));     form.add(pwdF);
        form.add(new JLabel("姓名"));     form.add(nameF);
        form.add(new JLabel("住址"));     form.add(addrF);
        form.add(new JLabel("角色"));     form.add(roleF);
        add(form, BorderLayout.SOUTH);

        searchBtn.addActionListener(e -> reload());
        refreshBtn.addActionListener(e -> reload());
        addBtn.addActionListener(e -> doAdd());
        deleteBtn.addActionListener(e -> doDelete());
        grantBtn.addActionListener(e -> doChangeRole("ADMIN"));
        revokeBtn.addActionListener(e -> doChangeRole("USER"));
        clearBtn.addActionListener(e -> clearForm());

        if (!canManage) {
            searchBtn.setEnabled(false);
            addBtn.setEnabled(false);
            deleteBtn.setEnabled(false);
            grantBtn.setEnabled(false);
            revokeBtn.setEnabled(false);
            refreshBtn.setEnabled(false);
            codeF.setEditable(false);
            userF.setEditable(false);
            pwdF.setEditable(false);
            nameF.setEditable(false);
            addrF.setEditable(false);
            roleF.setEnabled(false);
            tip.setText("  当前角色：操作员，无权管理人员档案");
            tip.setForeground(DENIED_COLOR);
        } else {
            reload();
        }
    }

    // 重载用户管理列表
    private void reload() {
        if (!canManage) return;
        try {
            var data = api.listUsersForManage(qF.getText().trim());
            model.setRowCount(0);
            for (Map<String, Object> u : data) {
                model.addRow(new Object[]{u.get("userCode"), u.get("username"),
                        u.get("realName"), u.get("address"), u.get("role")});
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "加载失败：" + ex.getMessage());
        }
    }

    // 选中行回填表单
    private void fillFormFromTable() {
        int r = table.getSelectedRow();
        if (r < 0) return;
        codeF.setText(String.valueOf(model.getValueAt(r, 0)));
        userF.setText(String.valueOf(model.getValueAt(r, 1)));
        nameF.setText(String.valueOf(model.getValueAt(r, 2)));
        addrF.setText(String.valueOf(model.getValueAt(r, 3)));
        roleF.setSelectedItem(String.valueOf(model.getValueAt(r, 4)));
        pwdF.setText("");
    }

    // 清空表单
    private void clearForm() {
        codeF.setText("");
        userF.setText("");
        pwdF.setText("");
        nameF.setText("");
        addrF.setText("");
        roleF.setSelectedItem("USER");
        table.clearSelection();
    }

    // 新增用户
    private void doAdd() {
        if (!canManage) {
            JOptionPane.showMessageDialog(this, "当前角色为操作员，无权管理用户");
            return;
        }
        try {
            Map<String, Object> m = new HashMap<>();
            if (!codeF.getText().trim().isEmpty()) m.put("userCode", codeF.getText().trim());
            m.put("username", userF.getText().trim());
            m.put("password", new String(pwdF.getPassword()));
            m.put("realName", nameF.getText().trim());
            m.put("address",  addrF.getText().trim());
            m.put("role",     String.valueOf(roleF.getSelectedItem()));
            Map<String, Object> r = api.addUser(m);
            JOptionPane.showMessageDialog(this, String.valueOf(r.get("msg")));
            if ("OK".equals(r.get("flag"))) { clearForm(); reload(); }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "新增失败：" + ex.getMessage());
        }
    }

    // 改选中用户角色，role为目标角色
    private void doChangeRole(String role) {
        if (!canManage) {
            JOptionPane.showMessageDialog(this, "当前角色为操作员，无权管理用户");
            return;
        }
        int r = table.getSelectedRow();
        if (r < 0) {
            JOptionPane.showMessageDialog(this, "请先在表格中选中要授权的用户");
            return;
        }
        String code = String.valueOf(model.getValueAt(r, 0));
        String cur  = String.valueOf(model.getValueAt(r, 4));
        if (role.equals(cur)) {
            JOptionPane.showMessageDialog(this, "该用户已是 " + role);
            return;
        }
        String word = "ADMIN".equals(role) ? "授权为管理员" : "撤销管理员权限";
        if (JOptionPane.showConfirmDialog(this,
                "确定将用户 " + code + " " + word + " 吗？\n该用户需重新登录才能生效。",
                "确认授权", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            Map<String, Object> res = api.changeUserRole(code, role);
            JOptionPane.showMessageDialog(this, String.valueOf(res.get("msg")));
            if ("OK".equals(res.get("flag"))) { clearForm(); reload(); }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "授权失败：" + ex.getMessage());
        }
    }

    // 删除选中用户
    private void doDelete() {
        if (!canManage) {
            JOptionPane.showMessageDialog(this, "当前角色为操作员，无权管理用户");
            return;
        }
        int r = table.getSelectedRow();
        if (r < 0) {
            JOptionPane.showMessageDialog(this, "请先在表格中选中要删除的用户");
            return;
        }
        String code = String.valueOf(model.getValueAt(r, 0));
        String name = String.valueOf(model.getValueAt(r, 2));
        if (JOptionPane.showConfirmDialog(this, "确定删除用户 " + code + "（" + name + "）吗？",
                "确认", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            Map<String, Object> res = api.deleteUser(code);
            JOptionPane.showMessageDialog(this, String.valueOf(res.get("msg")));
            if ("OK".equals(res.get("flag"))) { clearForm(); reload(); }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "删除失败：" + ex.getMessage());
        }
    }
}
