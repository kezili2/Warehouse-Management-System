package com.warehouse.client.ui;

import com.warehouse.client.net.ApiClient;
import com.warehouse.client.net.Session;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Map;

/** 登录窗口：登录 + 注册新用户（自助注册只能得到操作员账号）。 */
public class LoginFrame extends JFrame {
    private static final Color ERROR_COLOR = new Color(0xA3, 0x2D, 0x2D);
    private static final Color SUCCESS_COLOR = new Color(0x1B, 0x6B, 0x2F);

    private final JTextField     userF   = new JTextField("admin");
    private final JPasswordField passF   = new JPasswordField("admin");
    private final JTextField     serverF = new JTextField("http://localhost:8080/warehouse");
    private final JLabel         status  = new JLabel(" ");

    public LoginFrame() {
        setTitle("仓库管理系统 — 登录");
        setSize(400, 240);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        JPanel form = new JPanel(new GridLayout(4, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(20, 20, 10, 20));
        form.add(new JLabel("服务器地址："));
        form.add(serverF);
        form.add(new JLabel("用户名："));
        form.add(userF);
        form.add(new JLabel("密  码："));
        form.add(passF);
        form.add(new JLabel(""));
        JButton loginBtn = new JButton("登 录");
        JButton regBtn   = new JButton("注册新用户");
        JPanel btnPanel  = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        btnPanel.add(loginBtn);
        btnPanel.add(regBtn);
        form.add(btnPanel);
        add(form, BorderLayout.CENTER);

        status.setForeground(ERROR_COLOR);
        status.setHorizontalAlignment(SwingConstants.CENTER);
        add(status, BorderLayout.SOUTH);

        loginBtn.addActionListener(e -> doLogin());
        regBtn.addActionListener(e -> openRegister());
        getRootPane().setDefaultButton(loginBtn);
    }

    /** 打开注册对话框（模态）；成功后回填登录名，方便直接输密码登录。 */
    private void openRegister() {
        String url = serverF.getText().trim();
        Session.get().setServerUrl(url);
        RegisterDialog d = new RegisterDialog(this, url);
        d.setVisible(true);                       // 模态，关闭后才继续
        String u = d.getRegisteredName();
        if (u != null) {
            userF.setText(u);
            passF.setText("");
            status.setForeground(SUCCESS_COLOR);
            status.setText("注册成功，请输入密码登录（操作员权限）");
        }
    }

    private void doLogin() {
        status.setForeground(ERROR_COLOR);
        status.setText("登录中...");
        Session.get().setServerUrl(serverF.getText().trim());
        try {
            Map<String, Object> r = new ApiClient().login(userF.getText().trim(),
                                                          new String(passF.getPassword()));
            if (!"OK".equals(r.get("flag"))) {
                status.setText("登录失败：" + r.get("msg"));
                return;
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> user = (Map<String, Object>) r.get("data");
            Session.get().setUser((String) user.get("userCode"),
                                  (String) user.get("realName"),
                                  (String) user.get("address"),
                                  (String) user.get("token"),
                                  (String) user.get("role"));
            dispose();
            new MainFrame().setVisible(true);
        } catch (Exception ex) {
            status.setText("登录异常：" + ex.getMessage());
        }
    }
}
