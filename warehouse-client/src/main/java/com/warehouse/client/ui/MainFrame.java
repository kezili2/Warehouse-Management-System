package com.warehouse.client.ui;

import com.warehouse.client.net.ApiClient;
import com.warehouse.client.net.Session;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class MainFrame extends JFrame {
    // 构建主窗口与功能页
    public MainFrame() {
        setTitle("仓库管理系统 — " + Session.get().getRealName()
                + "（" + Session.get().getRoleName() + "）");
        setSize(960, 640);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            // 关窗撤销令牌，e为窗口事件
            @Override public void windowClosing(WindowEvent e) {
                invalidateSession();
                dispose();
                System.exit(0);
            }
        });
        setLayout(new BorderLayout());

        JMenuBar menuBar = new JMenuBar();
        JMenu sys = new JMenu("系统");
        JMenuItem about  = new JMenuItem("关于");
        JMenuItem logout = new JMenuItem("退出登录");
        JMenuItem exit   = new JMenuItem("退出系统");
        about.addActionListener(e -> new AboutDialog(this).setVisible(true));
        logout.addActionListener(e -> doLogout());
        exit.addActionListener(e -> {
            invalidateSession();
            dispose();
            System.exit(0);
        });
        sys.add(about);
        sys.addSeparator();
        sys.add(logout);
        sys.add(exit);
        menuBar.add(sys);
        setJMenuBar(menuBar);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("物料档案管理", new MaterialPanel());
        if (Session.get().isAdmin()) {
            tabs.addTab("用户管理", new UserPanel());
        }
        tabs.addTab("单物料进出仓",   new SingleInoutPanel());
        tabs.addTab("多物料进出仓",   new MultiInoutPanel());
        tabs.addTab("进出仓记录查询", new RecordPanel());
        if (Session.get().isAdmin()) {
            tabs.addTab("统计与报表", new ReportPanel());
        }
        tabs.addChangeListener(e -> {
            Component c = tabs.getSelectedComponent();
            if (c instanceof MaterialPanel)        ((MaterialPanel) c).refreshOptions();
            else if (c instanceof SingleInoutPanel)     ((SingleInoutPanel) c).refreshOptions();
            else if (c instanceof MultiInoutPanel) ((MultiInoutPanel) c).refreshOptions();
            else if (c instanceof RecordPanel)     ((RecordPanel) c).refreshOptions();
            else if (c instanceof ReportPanel)     ((ReportPanel) c).refreshOptions();
        });
        add(tabs, BorderLayout.CENTER);

        JLabel statusBar = new JLabel(" 当前操作人员：" + Session.get().getRealName()
                + "（" + Session.get().getUserCode() + "）   角色：" + Session.get().getRoleName()
                + "   服务器：" + Session.get().getServerUrl());
        statusBar.setBorder(BorderFactory.createEtchedBorder());
        add(statusBar, BorderLayout.SOUTH);
    }

    // 退出登录并回到登录窗
    private void doLogout() {
        int opt = JOptionPane.showConfirmDialog(this,
                "确定要退出登录吗？退出后需重新输入账号密码。",
                "退出登录", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (opt != JOptionPane.YES_OPTION) return;
        invalidateSession();
        dispose();
        new LoginFrame().setVisible(true);
    }

    // 撤销令牌并清本地会话
    private void invalidateSession() {
        try {
            new ApiClient().logout();
        } catch (Exception ignored) {
        } finally {
            Session.get().clear();
        }
    }
}
