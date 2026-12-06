package com.warehouse.client.ui;

import com.warehouse.client.net.ApiClient;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class UiSupport {
    // 私有构造，工具类不可实例化
    private UiSupport() {}

    // 刷新物料下拉，参数含api与目标
    @SafeVarargs
    public static void reloadMaterials(ApiClient api, boolean withBlank, JComboBox<String>... combos) {
        try {
            List<String> items = new ArrayList<>();
            for (Map<String, Object> m : api.searchMaterials(null)) {
                items.add(m.get("matCode") + " - " + m.get("matName"));
            }
            for (JComboBox<String> combo : combos) refill(combo, items, withBlank);
        } catch (Exception ignored) {
        }
    }

    // 刷新人员下拉，参数含api与目标
    @SafeVarargs
    public static void reloadUsers(ApiClient api, boolean withBlank, JComboBox<String>... combos) {
        try {
            List<String> items = new ArrayList<>();
            for (Map<String, Object> u : api.listUsers()) {
                items.add(u.get("userCode") + " - " + u.get("realName"));
            }
            for (JComboBox<String> combo : combos) refill(combo, items, withBlank);
        } catch (Exception ignored) {
        }
    }

    // 重建下拉，参数含目标列表空白项
    private static void refill(JComboBox<String> combo, List<String> items, boolean withBlank) {
        String selected = (String) combo.getSelectedItem();
        combo.removeAllItems();
        if (withBlank) combo.addItem("");
        for (String item : items) combo.addItem(item);
        if (selected != null) combo.setSelectedItem(selected);
    }

    // 横向拼行，cs为组件
    public static JPanel row(Component... cs) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        for (Component c : cs) p.add(c);
        return p;
    }
}
