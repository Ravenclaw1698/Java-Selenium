package com.slmsbot;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

public class CourseBot {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(CourseSelectorUI::new);
    }
}

class CourseSelectorUI extends JFrame {

    private final DefaultListModel<String> availableModel = new DefaultListModel<>();
    private final DefaultListModel<String> selectedModel  = new DefaultListModel<>();
    private final JList<String> availableList  = new JList<>(availableModel);
    private final JList<String> selectedList   = new JList<>(selectedModel);
    private final JTextField courseCodeField   = new JTextField();
    private final JTextField slmsUrlField      = new JTextField("https://slms.nstu.edu.bd");
    private final JTextArea  logArea           = new JTextArea();
    private final JButton    runButton         = new JButton("▶  Start Adding Courses");
    private final JButton    stopButton        = new JButton("■  Stop");
    private BotRunner        currentRunner;

    CourseSelectorUI() {
        setTitle("SLMS Course Auto-Adder");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(860, 680);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(new Color(15, 17, 26));

        add(buildHeader(),  BorderLayout.NORTH);
        add(buildCenter(),  BorderLayout.CENTER);
        add(buildFooter(),  BorderLayout.SOUTH);

        loadDefaultCourses();
        setVisible(true);
    }

    // ── Header ────────────────────────────────────────────────────────────────
    private JPanel buildHeader() {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setBackground(new Color(22, 25, 40));
        p.setBorder(new EmptyBorder(18, 24, 18, 24));

        JLabel title = new JLabel("SLMS Course Auto-Adder");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(new Color(99, 179, 237));

        JLabel sub = new JLabel("Selenium-powered · Add courses at maximum speed");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(new Color(120, 130, 160));

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        titles.add(title);
        titles.add(sub);

        JPanel urlPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        urlPanel.setOpaque(false);
        JLabel urlLabel = new JLabel("SLMS URL:");
        urlLabel.setForeground(new Color(160, 170, 200));
        urlLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        slmsUrlField.setPreferredSize(new Dimension(260, 30));
        slmsUrlField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        styleTextField(slmsUrlField);
        urlPanel.add(urlLabel);
        urlPanel.add(slmsUrlField);

        p.add(titles,   BorderLayout.WEST);
        p.add(urlPanel, BorderLayout.EAST);
        return p;
    }

    // ── Center ────────────────────────────────────────────────────────────────
    private JSplitPane buildCenter() {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildCoursePanel(), buildLogPanel());
        split.setDividerLocation(480);
        split.setBackground(new Color(15, 17, 26));
        split.setBorder(new EmptyBorder(0, 10, 0, 10));
        return split;
    }

    private JPanel buildCoursePanel() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 0, 0, 6));

        // Add new course row
        JPanel addRow = new JPanel(new BorderLayout(6, 0));
        addRow.setOpaque(false);
        courseCodeField.setToolTipText("Enter course code, e.g. CSE-401");
        styleTextField(courseCodeField);
        courseCodeField.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        JButton addBtn = styledButton("+ Add", new Color(56, 189, 118));
        addBtn.addActionListener(e -> addCustomCourse());
        courseCodeField.addActionListener(e -> addCustomCourse());
        addRow.add(courseCodeField, BorderLayout.CENTER);
        addRow.add(addBtn, BorderLayout.EAST);

        // Lists
        JSplitPane lists = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                buildListPanel("Available Courses", availableList, new Color(60,80,130)),
                buildListPanel("Selected to Add ✓", selectedList, new Color(40,100,70)));
        lists.setDividerLocation(200);
        lists.setOpaque(false);
        lists.setBackground(new Color(15,17,26));

        // Transfer buttons
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        btnRow.setOpaque(false);
        JButton selectBtn  = styledButton("Add →",     new Color(56, 189, 118));
        JButton removeBtn  = styledButton("← Remove",  new Color(220, 80, 80));
        JButton clearBtn   = styledButton("Clear All", new Color(100, 110, 140));
        selectBtn.addActionListener(e -> transferSelected(availableList, availableModel, selectedModel));
        removeBtn.addActionListener(e -> transferSelected(selectedList,  selectedModel,  availableModel));
        clearBtn.addActionListener(e  -> { selectedModel.clear(); });
        btnRow.add(selectBtn);
        btnRow.add(removeBtn);
        btnRow.add(clearBtn);

        p.add(sectionLabel("Course Selection"), BorderLayout.NORTH);
        p.add(lists,   BorderLayout.CENTER);
        p.add(stacked(addRow, btnRow), BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildLogPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 6, 0, 0));

        logArea.setEditable(false);
        logArea.setFont(new Font("JetBrains Mono", Font.PLAIN, 12));
        logArea.setBackground(new Color(10, 12, 20));
        logArea.setForeground(new Color(160, 220, 160));
        logArea.setCaretColor(Color.GREEN);
        logArea.setBorder(new EmptyBorder(8, 10, 8, 10));
        logArea.setText("[ SLMS Bot ready. Select courses and press Start. ]\n");

        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(40, 50, 80), 1));
        scroll.setBackground(new Color(10, 12, 20));

        JButton clearLog = styledButton("Clear Log", new Color(60, 70, 100));
        clearLog.addActionListener(e -> logArea.setText(""));

        p.add(sectionLabel("Bot Log"), BorderLayout.NORTH);
        p.add(scroll, BorderLayout.CENTER);
        p.add(clearLog, BorderLayout.SOUTH);
        return p;
    }

    // ── Footer (Run / Stop) ───────────────────────────────────────────────────
    private JPanel buildFooter() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 12));
        p.setBackground(new Color(22, 25, 40));
        p.setBorder(new MatteBorder(1, 0, 0, 0, new Color(40, 50, 80)));

        runButton.setPreferredSize(new Dimension(230, 44));
        runButton.setFont(new Font("Segoe UI", Font.BOLD, 15));
        runButton.setBackground(new Color(56, 189, 118));
        runButton.setForeground(Color.WHITE);
        runButton.setFocusPainted(false);
        runButton.setBorderPainted(false);
        runButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        runButton.addActionListener(e -> startBot());

        stopButton.setPreferredSize(new Dimension(140, 44));
        stopButton.setFont(new Font("Segoe UI", Font.BOLD, 15));
        stopButton.setBackground(new Color(200, 60, 60));
        stopButton.setForeground(Color.WHITE);
        stopButton.setFocusPainted(false);
        stopButton.setBorderPainted(false);
        stopButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        stopButton.setEnabled(false);
        stopButton.addActionListener(e -> stopBot());

        p.add(runButton);
        p.add(stopButton);
        return p;
    }

    // ── Actions ───────────────────────────────────────────────────────────────
    private void startBot() {
        if (selectedModel.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select at least one course first.",
                    "No Courses Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        List<String> courses = new ArrayList<>();
        for (int i = 0; i < selectedModel.size(); i++) courses.add(selectedModel.get(i));

        runButton.setEnabled(false);
        stopButton.setEnabled(true);
        log("═══════════════════════════════════");
        log("Starting bot for " + courses.size() + " course(s)...");
        log("Target URL: " + slmsUrlField.getText().trim());

        currentRunner = new BotRunner(slmsUrlField.getText().trim(), courses,
                msg -> SwingUtilities.invokeLater(() -> log(msg)),
                () -> SwingUtilities.invokeLater(this::onBotFinished));
        new Thread(currentRunner, "bot-thread").start();
    }

    private void stopBot() {
        if (currentRunner != null) currentRunner.stop();
        log("⛔ Stop requested by user.");
        stopButton.setEnabled(false);
    }

    private void onBotFinished() {
        runButton.setEnabled(true);
        stopButton.setEnabled(false);
        log("═══════════════════════════════════");
        log("Bot session ended.");
    }

    private void addCustomCourse() {
        String code = courseCodeField.getText().trim().toUpperCase();
        if (code.isEmpty()) return;
        if (!contains(availableModel, code) && !contains(selectedModel, code)) {
            selectedModel.addElement(code);
            log("Added custom course: " + code);
        }
        courseCodeField.setText("");
    }

    private void transferSelected(JList<String> src, DefaultListModel<String> from,
                                  DefaultListModel<String> to) {
        List<String> sel = src.getSelectedValuesList();
        for (String s : sel) {
            if (!contains(to, s)) to.addElement(s);
            from.removeElement(s);
        }
    }

    private boolean contains(DefaultListModel<String> m, String v) {
        for (int i = 0; i < m.size(); i++) if (m.get(i).equals(v)) return true;
        return false;
    }

    private void log(String msg) {
        logArea.append("[" + java.time.LocalTime.now().toString().substring(0,8) + "] " + msg + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    // ── Default courses ───────────────────────────────────────────────────────
    private void loadDefaultCourses() {
        String[] defaults = {
            "CSE-101", "CSE-201", "CSE-301", "CSE-401",
            "MATH-101", "MATH-201", "PHY-101",
            "EEE-101", "EEE-201", "MGT-101",
            "ENG-101", "BUS-201", "STA-101"
        };
        for (String c : defaults) availableModel.addElement(c);
    }

    // ── UI helpers ─────────────────────────────────────────────────────────────
    private JPanel buildListPanel(String title, JList<String> list, Color accent) {
        list.setBackground(new Color(18, 22, 36));
        list.setForeground(new Color(200, 210, 230));
        list.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        list.setSelectionBackground(accent);
        list.setSelectionForeground(Color.WHITE);
        list.setBorder(new EmptyBorder(4, 8, 4, 8));

        JScrollPane sc = new JScrollPane(list);
        sc.setBorder(BorderFactory.createLineBorder(accent.darker(), 1));

        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel lbl = new JLabel(title);
        lbl.setForeground(accent.brighter());
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setBorder(new EmptyBorder(4, 2, 2, 0));
        p.add(lbl, BorderLayout.NORTH);
        p.add(sc,  BorderLayout.CENTER);
        return p;
    }

    private JLabel sectionLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 13));
        l.setForeground(new Color(99, 179, 237));
        l.setBorder(new EmptyBorder(0, 2, 6, 0));
        return l;
    }

    private JButton styledButton(String text, Color bg) {
        JButton b = new JButton(text);
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private void styleTextField(JTextField f) {
        f.setBackground(new Color(25, 30, 50));
        f.setForeground(new Color(200, 210, 230));
        f.setCaretColor(Color.WHITE);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(60, 80, 130)),
                new EmptyBorder(4, 8, 4, 8)));
    }

    private JPanel stacked(JComponent... comps) {
        JPanel p = new JPanel(new GridLayout(comps.length, 1, 0, 6));
        p.setOpaque(false);
        for (JComponent c : comps) p.add(c);
        return p;
    }
}
