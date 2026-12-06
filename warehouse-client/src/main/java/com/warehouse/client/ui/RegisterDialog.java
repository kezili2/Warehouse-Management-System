package com.warehouse.client.ui;

import com.warehouse.client.net.ApiClient;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 登录界面的「注册」对话框：匿名自助开通一个普通操作员账号。
 *
 * 只收集业务字段（登录名 / 密码 / 确认密码 / 姓名 / 住址），
 * 不提供角色选择——角色由服务端写死 USER，避免自助提权。
 */
public class RegisterDialog extends JDialog {
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final Color ERROR_COLOR = new Color(0xA3, 0x2D, 0x2D);

    private final JTextField     userF    = new JTextField(16);
    private final JPasswordField passF    = new JPasswordField(16);
    private final JPasswordField confirmF = new JPasswordField(16);
    private final JTextField     nameF    = new JTextField(16);
    private final JTextField     addrF    = new JTextField(16);
    private final JLabel         status   = new JLabel(" ");
    private final ApiClient      api;
    private String registeredName = null;

    public RegisterDialog(Frame owner, String serverUrl) {
        super(owner, "新用户注册", true);
        this.api = new ApiClient(serverUrl);

        JLabel tip = new JLabel("注册后为「操作员」权限，如需管理员权限请联系管理员",
                                SwingConstants.CENTER);
        tip.setForeground(new Color(0x55, 0x55, 0x55));
        tip.setBorder(BorderFactory.createEmptyBorder(10, 12, 0, 12));
        add(tip, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(5, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(12, 16, 8, 16));
        form.add(new JLabel("登录名 *："));    form.add(userF);
        form.add(new JLabel("密码 *："));      form.add(passF);
        form.add(new JLabel("确认密码 *："));  form.add(confirmF);
        form.add(new JLabel("姓名 *："));      form.add(nameF);
        form.add(new JLabel("家庭住址："));    form.add(addrF);
        add(form, BorderLayout.CENTER);

        status.setForeground(ERROR_COLOR);
        status.setHorizontalAlignment(SwingConstants.CENTER);
        JButton okBtn     = new JButton("注 册");
        JButton cancelBtn = new JButton("取 消");
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        btns.add(okBtn);
        btns.add(cancelBtn);
        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.setBorder(BorderFactory.createEmptyBorder(0, 16, 12, 16));
        bottom.add(status, BorderLayout.NORTH);
        bottom.add(btns,   BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        okBtn.addActionListener(e -> doRegister());
        cancelBtn.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(okBtn);

        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private void doRegister() {
        String u = userF.getText().trim();
        String p = new String(passF.getPassword());
        String c = new String(confirmF.getPassword());
        String n = nameF.getText().trim();
        String a = addrF.getText().trim();

        if (u.isEmpty() || p.isEmpty() || c.isEmpty() || n.isEmpty()) {
            status.setText("带 * 的字段不能为空");
            return;
        }
        if (p.length() < MIN_PASSWORD_LENGTH) {
            status.setText("密码长度不能少于 " + MIN_PASSWORD_LENGTH + " 位");
            return;
        }
        if (!p.equals(c)) {
            status.setText("两次输入的密码不一致");
            return;
        }

        status.setText("注册中...");
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("username",        u);
            body.put("password",        p);
            body.put("confirmPassword", c);
            body.put("realName",        n);
            body.put("address",         a);
            Map<String, Object> r = api.register(body);
            if (!"OK".equals(r.get("flag"))) {
                status.setText(r.get("msg") == null ? "注册失败" : String.valueOf(r.get("msg")));
                return;
            }
            registeredName = u;
            JOptionPane.showMessageDialog(this,
                    "注册成功！请使用刚注册的账号登录。\n新账号为「操作员」权限。",
                    "注册成功", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (Exception ex) {
            status.setText("注册异常：" + ex.getMessage());
        }
    }

    /** 注册成功时返回登录名，供登录窗口回填；未成功返回 null。 */
    public String getRegisteredName() {
        return registeredName;
    }
}
