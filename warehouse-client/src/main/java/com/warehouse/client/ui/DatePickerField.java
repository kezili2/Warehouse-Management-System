package com.warehouse.client.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Color;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDate;
import java.time.YearMonth;

public class DatePickerField extends JPanel {
    private static final String[] WEEK_HEADERS = {"日", "一", "二", "三", "四", "五", "六"};
    private static final Color HEADER_COLOR = new Color(120, 120, 120);
    private static final int YEAR_RANGE_BACK = 20;
    private static final int YEAR_RANGE_FORWARD = 10;

    private LocalDate date;
    private final JTextField text = new JTextField(10);
    private Runnable onDateChanged;

    // 设日期变更回调，r为回调
    public void setOnDateChanged(Runnable r) { this.onDateChanged = r; }

    // 构造日期控件，init为初值
    public DatePickerField(LocalDate init) {
        super(new FlowLayout(FlowLayout.LEFT, 2, 0));
        setOpaque(false);
        date = init;
        if (date != null) text.setText(date.toString());
        text.setEditable(false);
        JButton pick = new JButton("选");
        pick.setMargin(new Insets(1, 6, 1, 6));
        pick.addActionListener(e -> showCalendar());
        add(text);
        add(pick);
    }

    // 取日期文本
    public String getText() {
        return date == null ? "" : date.toString();
    }

    // 弹出月历选择日期
    private void showCalendar() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        LocalDate picked = new CalDialog(owner, date == null ? LocalDate.now() : date).pick();
        if (picked != null) {
            date = picked;
            text.setText(date.toString());
            if (onDateChanged != null) onDateChanged.run();
        }
    }

    private static class CalDialog extends JDialog {
        private LocalDate result;
        private YearMonth shown;
        private final JPanel days = new JPanel(new GridLayout(7, 7, 2, 2));
        private final JComboBox<Integer> yearBox = new JComboBox<>();
        private final JComboBox<Integer> monthBox = new JComboBox<>();
        private boolean syncing = false;

        // 月历弹窗，owner父窗init初值
        CalDialog(Window owner, LocalDate init) {
            super(owner, "选择日期", ModalityType.APPLICATION_MODAL);
            shown = YearMonth.from(init);
            setLayout(new BorderLayout(6, 6));
            ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

            JPanel nav = new JPanel(new BorderLayout(6, 6));
            JButton prev = new JButton("上月");
            JButton next = new JButton("下月");
            prev.setMargin(new Insets(1, 8, 1, 8));
            next.setMargin(new Insets(1, 8, 1, 8));
            prev.addActionListener(e -> shiftMonth(-1));
            next.addActionListener(e -> shiftMonth(1));
            nav.add(prev, BorderLayout.WEST);
            nav.add(buildSelectors(), BorderLayout.CENTER);
            nav.add(next, BorderLayout.EAST);
            add(nav, BorderLayout.NORTH);
            add(days, BorderLayout.CENTER);

            syncSelectors();
            refresh();
            pack();
            setLocationRelativeTo(owner);
            setVisible(true);
        }

        // 构建年月下拉选择器
        private JPanel buildSelectors() {
            int nowYear = LocalDate.now().getYear();
            for (int y = nowYear - YEAR_RANGE_BACK; y <= nowYear + YEAR_RANGE_FORWARD; y++) {
                yearBox.addItem(y);
            }
            for (int m = 1; m <= 12; m++) monthBox.addItem(m);
            yearBox.addActionListener(e -> {
                if (syncing) return;
                Integer y = (Integer) yearBox.getSelectedItem();
                if (y != null) { shown = shown.withYear(y); refresh(); }
            });
            monthBox.addActionListener(e -> {
                if (syncing) return;
                Integer m = (Integer) monthBox.getSelectedItem();
                if (m != null) { shown = shown.withMonth(m); refresh(); }
            });
            JPanel sel = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
            sel.add(yearBox);
            sel.add(new JLabel("年"));
            sel.add(monthBox);
            sel.add(new JLabel("月"));
            return sel;
        }

        // 翻月，months为月偏移
        private void shiftMonth(int months) {
            shown = shown.plusMonths(months);
            syncSelectors();
            refresh();
        }

        // 同步下拉框与当前年月
        private void syncSelectors() {
            syncing = true;
            yearBox.setSelectedItem(shown.getYear());
            monthBox.setSelectedItem(shown.getMonthValue());
            syncing = false;
        }

        // 重绘当月日历格子
        private void refresh() {
            days.removeAll();
            for (String w : WEEK_HEADERS) {
                JLabel h = new JLabel(w, SwingConstants.CENTER);
                h.setForeground(HEADER_COLOR);
                days.add(h);
            }
            int lead = shown.atDay(1).getDayOfWeek().getValue() % 7;
            for (int i = 0; i < lead; i++) days.add(new JLabel(""));
            for (int d = 1; d <= shown.lengthOfMonth(); d++) {
                final LocalDate cur = shown.atDay(d);
                JButton b = new JButton(String.valueOf(d));
                b.setMargin(new Insets(1, 4, 1, 4));
                if (cur.equals(LocalDate.now())) b.setFont(b.getFont().deriveFont(Font.BOLD));
                b.addActionListener(e -> { result = cur; dispose(); });
                days.add(b);
            }
            days.revalidate();
            days.repaint();
        }

        // 返回选中的日期
        LocalDate pick() {
            return result;
        }
    }
}
