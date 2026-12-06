package com.warehouse.client;

import com.warehouse.client.ui.LoginFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** 客户端启动入口。 */
public class App {
    public static void main(String[] args) {
        // Swing 必须在事件分发线程（EDT）中创建组件
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // 系统外观不可用时沿用默认外观，不影响功能
            }
            new LoginFrame().setVisible(true);
        });
    }
}
