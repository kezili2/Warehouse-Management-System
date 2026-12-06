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

/** 主窗口：菜单 + 功能 Tab + 底部状态栏（管理员额外多一个「用户管理」Tab）。 */
public class MainFrame extends JFrame {
    public MainFrame() {
        setTitle("仓库管理系统 — " + Session.get().getRealName()
                + "（" + Session.get().getRoleName() + "）");
        setSize(960, 640);
        setLocationRelativeTo(null);
        // 点窗口 X 关闭程序时，同样先撤销服务端令牌，避免旧会话残留
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                invalidateSession();
                dispose();
                System.exit(0);
            }
        });
        setLayout(new BorderLayout());

        // ---- 菜单 ----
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

        // ---- 功能 Tab：操作员 4 个，管理员额外多一个「用户管理」----
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("物料档案管理", new MaterialPanel());
        if (Session.get().isAdmin()) {
            tabs.addTab("用户管理", new UserPanel());   // 人员档案管理：仅管理员
        }
        tabs.addTab("单物料进出仓",   new SingleInoutPanel());
        tabs.addTab("多物料进出仓",   new MultiInoutPanel());
        tabs.addTab("进出仓记录查询", new RecordPanel());
        // 各面板在构造时就缓存了下拉选项，物料档案/用户管理里增删后不会自动同步。
        // 每次切到需要选择物料/人员的 Tab 时重新拉取，避免必须重启客户端才能看到新增项。
        tabs.addChangeListener(e -> {
            Component c = tabs.getSelectedComponent();
            if (c instanceof SingleInoutPanel)     ((SingleInoutPanel) c).refreshOptions();
            else if (c instanceof MultiInoutPanel) ((MultiInoutPanel) c).refreshOptions();
            else if (c instanceof RecordPanel)     ((RecordPanel) c).refreshOptions();
        });
        add(tabs, BorderLayout.CENTER);

        // ---- 状态栏 ----
        JLabel statusBar = new JLabel(" 当前操作人员：" + Session.get().getRealName()
                + "（" + Session.get().getUserCode() + "）   角色：" + Session.get().getRoleName()
                + "   服务器：" + Session.get().getServerUrl());
        statusBar.setBorder(BorderFactory.createEtchedBorder());
        add(statusBar, BorderLayout.SOUTH);
    }

    /** 退出登录：确认 → 撤销服务端令牌 → 清本地会话 → 回到登录窗口重新认证。 */
    private void doLogout() {
        int opt = JOptionPane.showConfirmDialog(this,
                "确定要退出登录吗？退出后需重新输入账号密码。",
                "退出登录", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (opt != JOptionPane.YES_OPTION) return;
        invalidateSession();
        dispose();
        new LoginFrame().setVisible(true);   // Session 保留服务器地址，回到登录窗口
    }

    /**
     * 先通知服务端撤销令牌，再丢弃本地身份。
     * 服务端不可达或令牌已失效时不阻塞退出：异常一律吞掉，finally 里仍然 clear()；
     * 客户端清掉令牌后无法再发起带令牌的请求，残留会话也会随 Tomcat 重启失效。
     */
    private void invalidateSession() {
        try {
            new ApiClient().logout();
        } catch (Exception ignored) {
            // 离线退出：以本地会话清除为准
        } finally {
            Session.get().clear();
        }
    }
}
