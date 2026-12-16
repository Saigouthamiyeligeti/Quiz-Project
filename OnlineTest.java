/* Online Java Paper Test - v2
 * Compact layout, 25 questions, modern colours, small question navigator,
 * live timer, bookmarks, keyboard shortcuts and a full answer review.
 */
import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class OnlineTest extends JFrame {

    // ---------- palette ----------
    static final Color BG = new Color(0x0F172A), CARD = new Color(0x1E293B), LINE = new Color(0x334155);
    static final Color OPT = new Color(0x162033), OPT_HOVER = new Color(0x23324D), OPT_SEL = new Color(0x2E2F73);
    static final Color UNANS = new Color(0x3F4E68), SLATE = new Color(0x475569);
    static final Color FG = new Color(0xF1F5F9), MUTED = new Color(0x94A3B8);
    static final Color ACCENT = new Color(0x6366F1), ACCENT2 = new Color(0x818CF8), TEAL = new Color(0x14B8A6);
    static final Color GREEN = new Color(0x22C55E), GREEN_D = new Color(0x16A34A), GREEN_L = new Color(0x4ADE80);
    static final Color AMBER = new Color(0xF59E0B), AMBER_D = new Color(0xD97706), AMBER_DD = new Color(0xB45309);
    static final Color RED = new Color(0xEF4444), RED_L = new Color(0xF87171);

    static final int QUESTIONS_PER_TEST = 25;
    static final int EXAM_SECONDS = 25 * 60;

    static Font font(int style, int size) { return new Font("SansSerif", style, size); }

    static Graphics2D aa(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g;
    }

    static Color mix(Color a, Color b, double t) {
        return new Color((int) (a.getRed() * (1 - t) + b.getRed() * t),
                (int) (a.getGreen() * (1 - t) + b.getGreen() * t),
                (int) (a.getBlue() * (1 - t) + b.getBlue() * t));
    }

    static JLabel label(String t, int size, int style, Color c) {
        JLabel l = new JLabel(t);
        l.setFont(font(style, size));
        l.setForeground(c);
        return l;
    }

    static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    // ---------- custom widgets ----------
    static class RoundPanel extends JPanel {
        final Color fill; final int arc;
        RoundPanel(Color fill, int arc) { this.fill = fill; this.arc = arc; setOpaque(false); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = aa(g0);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g.dispose();
            super.paintComponent(g0);
        }
    }

    static class RButton extends JButton {
        Color base; boolean hover;
        RButton(String text, Color base) {
            super(text);
            this.base = base;
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false);
            setFocusable(false); setOpaque(false);
            setForeground(Color.WHITE);
            setFont(font(Font.BOLD, 15));
            setBorder(new EmptyBorder(12, 24, 12, 24));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        void setBase(Color c) { base = c; repaint(); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = aa(g0);
            Color c = !isEnabled() ? mix(base, BG, 0.65) : hover ? base.brighter() : base;
            g.setColor(c);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Small numbered cell in the question navigator. */
    static class NavCell extends JButton {
        Color fill = UNANS; boolean current;
        NavCell(String t) {
            super(t);
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false);
            setFocusable(false); setOpaque(false);
            setMargin(new Insets(0, 0, 0, 0));
            setFont(font(Font.BOLD, 13));
            setPreferredSize(new Dimension(38, 38));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        void set(Color f, boolean cur) {
            fill = f; current = cur;
            setForeground(f == UNANS ? Color.WHITE : BG);
            repaint();
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = aa(g0);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            if (current) {
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(2.5f));
                g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
            }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Big answer row with an A/B/C/D badge. */
    static class OptionButton extends JRadioButton {
        final int index; boolean hover;
        OptionButton(int index) {
            this.index = index;
            setOpaque(false); setContentAreaFilled(false); setBorderPainted(false);
            setFocusPainted(false); setFocusable(false);
            setFont(font(Font.PLAIN, 18));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = aa(g0);
            int w = getWidth(), h = getHeight();
            boolean sel = isSelected();
            g.setColor(sel ? OPT_SEL : hover ? OPT_HOVER : OPT);
            g.fillRoundRect(0, 0, w, h, 18, 18);
            g.setColor(sel ? ACCENT2 : hover ? ACCENT : LINE);
            g.setStroke(new BasicStroke(sel ? 2.5f : 1.5f));
            g.drawRoundRect(1, 1, w - 3, h - 3, 18, 18);

            int d = Math.min(36, h - 18), bx = 18, by = (h - d) / 2;
            g.setColor(sel ? ACCENT : LINE);
            g.fillOval(bx, by, d, d);
            g.setColor(Color.WHITE);
            g.setFont(font(Font.BOLD, 16));
            FontMetrics fm = g.getFontMetrics();
            String letter = String.valueOf((char) ('A' + index));
            g.drawString(letter, bx + (d - fm.stringWidth(letter)) / 2, by + (d + fm.getAscent() - fm.getDescent()) / 2);

            g.setColor(FG);
            g.setFont(getFont());
            fm = g.getFontMetrics();
            g.drawString(getText(), bx + d + 18, (h + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    /** Lays the four options out top-down; rows grow with the window (up to a limit). */
    static class OptionsPanel extends JPanel {
        OptionsPanel() { super(null); setOpaque(false); }
        @Override public Dimension getPreferredSize() { return new Dimension(400, 4 * 56 + 3 * 14); }
        @Override public void doLayout() {
            int n = getComponentCount();
            if (n == 0) return;
            int gap = 14;
            int rowH = Math.max(56, Math.min(112, (getHeight() - gap * (n - 1)) / n));
            int fs = rowH >= 100 ? 22 : rowH >= 78 ? 20 : 18;
            int y = 0;
            for (Component c : getComponents()) {
                if (c.getFont().getSize() != fs) c.setFont(font(Font.PLAIN, fs));
                c.setBounds(0, y, getWidth(), rowH);
                y += rowH + gap;
            }
        }
    }

    static class Bar extends JComponent {
        int v, max = 1;
        void setValue(int v, int max) { this.v = v; this.max = max; repaint(); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = aa(g0);
            int w = getWidth(), h = getHeight();
            g.setColor(LINE);
            g.fillRoundRect(0, 0, w, h, h, h);
            int fw = (int) Math.round(w * (double) v / max);
            if (fw > 0) {
                g.setPaint(new GradientPaint(0, 0, ACCENT, w, 0, TEAL));
                g.fillRoundRect(0, 0, Math.max(fw, h), h, h, h);
            }
            g.dispose();
        }
    }

    static class Pill extends JLabel {
        Color pill = new Color(0x123524);
        Pill() {
            setFont(font(Font.BOLD, 22));
            setBorder(new EmptyBorder(8, 22, 8, 22));
            setOpaque(false);
        }
        void setPill(Color c) { pill = c; repaint(); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = aa(g0);
            g.setColor(pill);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g.dispose();
            super.paintComponent(g0);
        }
    }

    // ---------- question model ----------
    static class Question {
        String text; String[] opts; int ans; int selected = -1; boolean bookmarked;
        Question(String text, String correct, String... wrong) {
            this.text = text;
            List<String> all = new ArrayList<>();
            all.add(correct);
            Collections.addAll(all, wrong);
            Collections.shuffle(all);
            opts = all.toArray(new String[0]);
            ans = all.indexOf(correct);
        }
        boolean isCorrect() { return selected == ans; }
    }

    static List<Question> buildBank() {
        List<Question> q = new ArrayList<>();
        q.add(new Question("Which one among these is not a primitive data type?", "String", "int", "boolean", "char"));
        q.add(new Question("Which class is the parent of all classes in Java?", "Object", "Class", "System", "Thread"));
        q.add(new Question("Which package is imported automatically in every Java program?", "java.lang", "java.util", "java.io", "java.awt"));
        q.add(new Question("The String class is defined in which package?", "java.lang", "java.util", "java.io", "java.awt"));
        q.add(new Question("Which one among these is not a Java keyword?", "get", "class", "int", "if"));
        q.add(new Question("Which method is the starting point of a Java application?", "main", "start", "init", "run"));
        q.add(new Question("Which one is NOT a method of the Object class?", "getDocumentBase", "toString", "equals", "hashCode"));
        q.add(new Question("Which one among these is not a valid Swing component?", "JButtonGroup", "JButton", "JList", "JTextArea"));
        q.add(new Question("Which keyword prevents a class from being inherited?", "final", "static", "abstract", "private"));
        q.add(new Question("Which collection does not allow duplicate elements?", "HashSet", "ArrayList", "LinkedList", "Vector"));
        q.add(new Question("What is the size of an int in Java?", "32 bits", "16 bits", "64 bits", "8 bits"));
        q.add(new Question("Which keyword is used to inherit a class?", "extends", "implements", "inherits", "super"));
        q.add(new Question("Which block always executes, whether or not an exception occurs?", "finally", "try", "catch", "throw"));
        q.add(new Question("Which operator compares two primitive values for equality?", "==", "=", "=>", "!="));
        q.add(new Question("Which keyword is used to create a new object?", "new", "create", "malloc", "object"));
        q.add(new Question("What is the default value of a boolean instance variable?", "false", "true", "0", "null"));
        q.add(new Question("Which keyword is used to implement an interface?", "implements", "extends", "interface", "inherits"));
        q.add(new Question("Which of these is a valid variable name in Java?", "_count", "2count", "my-var", "class"));
        q.add(new Question("Which loop is guaranteed to execute at least once?", "do-while", "for", "while", "for-each"));
        q.add(new Question("Which of these is not an access modifier in Java?", "friend", "public", "private", "protected"));
        q.add(new Question("Which call makes a Swing frame appear on the screen?", "setVisible(true)", "display()", "open()", "paint()"));
        q.add(new Question("Which interface handles button click events?", "ActionListener", "MouseListener", "KeyListener", "WindowListener"));
        q.add(new Question("Which is a correct way to declare an array of 5 ints?", "int[] a = new int[5];", "int a = new int[5];", "int a[5];", "array int a = new int(5);"));
        q.add(new Question("Which method converts a String to an int?", "Integer.parseInt()", "String.toInt()", "Integer.toString()", "Int.parse()"));
        q.add(new Question("What does JVM stand for?", "Java Virtual Machine", "Java Variable Method", "Java Verified Module", "Joint Virtual Machine"));
        Collections.shuffle(q);
        return new ArrayList<>(q.subList(0, Math.min(QUESTIONS_PER_TEST, q.size())));
    }

    // ---------- state ----------
    final JPanel root = new JPanel(new BorderLayout());
    List<Question> qs;
    int current, secondsLeft;
    boolean finished;
    String student = "Student";
    javax.swing.Timer clock;

    // exam widgets
    JPanel examRoot;
    JLabel lblStudent, lblCount, lblTag, lblFlag, lblAns, lblMark, lblLeft, lblCur;
    Pill pill;
    Bar bar;
    JTextArea qArea;
    OptionsPanel opts;
    OptionButton[] opt = new OptionButton[4];
    ButtonGroup group;
    NavCell[] nav;
    RButton btnPrev, btnNext, btnMark, btnClear, btnSubmit;

    public OnlineTest() {
        super("Online Test Of Java");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        root.setBackground(BG);
        setContentPane(root);
        setSize(1100, 720);
        setMinimumSize(new Dimension(980, 640));
        setLocationRelativeTo(null);
        swap(startPanel());
        setVisible(true);
    }

    void swap(JPanel p) {
        root.removeAll();
        root.add(p, BorderLayout.CENTER);
        root.revalidate();
        root.repaint();
    }

    // ---------- start screen ----------
    JPanel startPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(BG);
        RoundPanel box = new RoundPanel(CARD, 28);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(new EmptyBorder(40, 70, 40, 70));

        JLabel tag = label("ONLINE EXAMINATION", 13, Font.BOLD, ACCENT2);
        JLabel title = label("Java Programming Test", 38, Font.BOLD, FG);
        JLabel info = label(QUESTIONS_PER_TEST + " questions   •   " + EXAM_SECONDS / 60
                + " minutes   •   shuffled every attempt", 15, Font.PLAIN, MUTED);
        JLabel tip = label("Tip: press A-D or 1-4 to pick an option, ← → to move between questions", 13, Font.PLAIN, MUTED);
        JLabel ask = label("Your name", 14, Font.BOLD, FG);

        JTextField name = new JTextField();
        name.setFont(font(Font.PLAIN, 17));
        name.setForeground(FG); name.setBackground(BG); name.setCaretColor(FG);
        name.setHorizontalAlignment(JTextField.CENTER);
        name.setBorder(new CompoundBorder(new LineBorder(LINE, 1, true), new EmptyBorder(8, 12, 8, 12)));
        Dimension nd = new Dimension(360, 46);
        name.setPreferredSize(nd); name.setMaximumSize(nd);
        RButton go = new RButton("Start Test  ▶", ACCENT);

        for (JComponent c : new JComponent[]{tag, title, info, tip, ask, name, go}) c.setAlignmentX(Component.CENTER_ALIGNMENT);
        box.add(tag); box.add(Box.createVerticalStrut(8));
        box.add(title); box.add(Box.createVerticalStrut(10));
        box.add(info); box.add(Box.createVerticalStrut(6));
        box.add(tip); box.add(Box.createVerticalStrut(30));
        box.add(ask); box.add(Box.createVerticalStrut(8));
        box.add(name); box.add(Box.createVerticalStrut(22));
        box.add(go);
        p.add(box);

        ActionListener start = e -> {
            String n = name.getText().trim();
            student = n.isEmpty() ? "Student" : n;
            startExam();
        };
        go.addActionListener(start);
        name.addActionListener(start);
        SwingUtilities.invokeLater(name::requestFocusInWindow);
        return p;
    }

    // ---------- exam screen ----------
    void startExam() {
        qs = buildBank();
        current = 0;
        secondsLeft = EXAM_SECONDS;
        finished = false;
        swap(examPanel());
        showQuestion();
        updateTimer();
        if (clock != null) clock.stop();
        clock = new javax.swing.Timer(1000, e -> tick());
        clock.start();
        SwingUtilities.invokeLater(() -> examRoot.requestFocusInWindow());
    }

    JPanel examPanel() {
        JPanel p = new JPanel(new BorderLayout(16, 14));
        p.setBackground(BG);
        p.setBorder(new EmptyBorder(16, 22, 16, 22));
        p.setFocusable(true);
        examRoot = p;

        // ----- header -----
        lblStudent = label("Candidate: " + student, 18, Font.BOLD, FG);
        lblCount = label("", 14, Font.PLAIN, MUTED);
        JPanel who = new JPanel(new GridLayout(2, 1, 0, 2));
        who.setOpaque(false);
        who.add(lblStudent); who.add(lblCount);
        pill = new Pill();
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(who, BorderLayout.WEST);
        top.add(pill, BorderLayout.EAST);
        bar = new Bar();
        bar.setPreferredSize(new Dimension(10, 10));
        JPanel north = new JPanel(new BorderLayout(0, 12));
        north.setOpaque(false);
        north.add(top, BorderLayout.NORTH);
        north.add(bar, BorderLayout.SOUTH);
        p.add(north, BorderLayout.NORTH);

        // ----- question card -----
        RoundPanel card = new RoundPanel(CARD, 24);
        card.setLayout(new BorderLayout(0, 18));
        card.setBorder(new EmptyBorder(26, 34, 30, 34));

        lblTag = label("", 13, Font.BOLD, ACCENT2);
        lblFlag = label("", 13, Font.BOLD, AMBER);
        JPanel tagRow = new JPanel(new BorderLayout());
        tagRow.setOpaque(false);
        tagRow.add(lblTag, BorderLayout.WEST);
        tagRow.add(lblFlag, BorderLayout.EAST);

        qArea = new JTextArea();
        qArea.setEditable(false); qArea.setFocusable(false); qArea.setOpaque(false);
        qArea.setLineWrap(true); qArea.setWrapStyleWord(true);
        qArea.setFont(font(Font.BOLD, 25));
        qArea.setForeground(FG);
        qArea.setBorder(null);
        JPanel qWrap = new JPanel(new BorderLayout());
        qWrap.setOpaque(false);
        qWrap.setPreferredSize(new Dimension(10, 84));
        qWrap.add(qArea);

        JPanel head = new JPanel(new BorderLayout(0, 10));
        head.setOpaque(false);
        head.add(tagRow, BorderLayout.NORTH);
        head.add(qWrap, BorderLayout.CENTER);
        card.add(head, BorderLayout.NORTH);

        opts = new OptionsPanel();
        group = new ButtonGroup();
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            opt[i] = new OptionButton(i);
            opt[i].addActionListener(e -> { qs.get(current).selected = idx; refreshNav(); });
            group.add(opt[i]);
            opts.add(opt[i]);
        }
        card.add(opts, BorderLayout.CENTER);
        p.add(card, BorderLayout.CENTER);

        // ----- sidebar: small question numbers -----
        nav = new NavCell[qs.size()];
        JPanel grid = new JPanel(new GridLayout(0, 5, 6, 6));
        grid.setOpaque(false);
        for (int i = 0; i < nav.length; i++) {
            final int idx = i;
            nav[i] = new NavCell(String.valueOf(i + 1));
            nav[i].addActionListener(e -> { current = idx; showQuestion(); });
            grid.add(nav[i]);
        }
        JPanel gridWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        gridWrap.setOpaque(false);
        gridWrap.add(grid);

        JPanel sideTop = new JPanel(new BorderLayout(0, 12));
        sideTop.setOpaque(false);
        sideTop.add(label("Question Navigator", 15, Font.BOLD, FG), BorderLayout.NORTH);
        sideTop.add(gridWrap, BorderLayout.CENTER);

        lblAns = label("", 13, Font.PLAIN, FG);
        lblMark = label("", 13, Font.PLAIN, FG);
        lblLeft = label("", 13, Font.PLAIN, FG);
        lblCur = label(legend(Color.WHITE, "Current question", -1).replace("■", "□"), 13, Font.PLAIN, FG);
        JPanel legend = new JPanel(new GridLayout(4, 1, 0, 8));
        legend.setOpaque(false);
        legend.add(lblAns); legend.add(lblMark); legend.add(lblLeft); legend.add(lblCur);
        JPanel legendWrap = new JPanel(new BorderLayout());
        legendWrap.setOpaque(false);
        legendWrap.add(legend, BorderLayout.NORTH);

        btnSubmit = new RButton("Submit Test", GREEN_D);
        btnSubmit.addActionListener(e -> confirmSubmit());

        RoundPanel side = new RoundPanel(CARD, 24);
        side.setLayout(new BorderLayout(0, 16));
        side.setBorder(new EmptyBorder(18, 16, 18, 16));
        side.setPreferredSize(new Dimension(252, 0));
        side.add(sideTop, BorderLayout.NORTH);
        side.add(legendWrap, BorderLayout.CENTER);
        side.add(btnSubmit, BorderLayout.SOUTH);
        p.add(side, BorderLayout.EAST);

        // ----- bottom buttons -----
        btnPrev = new RButton("◀ Previous", SLATE);
        btnMark = new RButton("Bookmark", AMBER_D);
        btnClear = new RButton("Clear", SLATE);
        btnNext = new RButton("Next ▶", ACCENT);
        Dimension bs = new Dimension(150, 46);
        for (RButton b : new RButton[]{btnPrev, btnMark, btnClear, btnNext}) b.setPreferredSize(bs);
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 4));
        bottom.setOpaque(false);
        bottom.add(btnPrev); bottom.add(btnMark); bottom.add(btnClear); bottom.add(btnNext);
        p.add(bottom, BorderLayout.SOUTH);

        btnPrev.addActionListener(e -> goPrev());
        btnNext.addActionListener(e -> { if (current < qs.size() - 1) goNext(); else confirmSubmit(); });
        btnMark.addActionListener(e -> { Question q = qs.get(current); q.bookmarked = !q.bookmarked; showQuestion(); });
        btnClear.addActionListener(e -> { qs.get(current).selected = -1; showQuestion(); });

        // ----- keyboard shortcuts -----
        InputMap im = p.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = p.getActionMap();
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            am.put("opt" + i, new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) { opt[idx].doClick(0); }
            });
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, 0), "opt" + i);
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD1 + i, 0), "opt" + i);
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_A + i, 0), "opt" + i);
        }
        am.put("prev", new AbstractAction() { @Override public void actionPerformed(ActionEvent e) { goPrev(); } });
        am.put("next", new AbstractAction() { @Override public void actionPerformed(ActionEvent e) { goNext(); } });
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "prev");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "next");
        return p;
    }

    void goPrev() { if (current > 0) { current--; showQuestion(); } }
    void goNext() { if (current < qs.size() - 1) { current++; showQuestion(); } }

    static String legend(Color c, String text, int n) {
        return "<html><font color='#" + String.format("%06X", c.getRGB() & 0xFFFFFF) + "'>■</font>&nbsp;&nbsp;"
                + text + (n >= 0 ? " &nbsp;<b>" + n + "</b>" : "") + "</html>";
    }

    void showQuestion() {
        Question q = qs.get(current);
        qArea.setText(q.text);
        group.clearSelection();
        for (int i = 0; i < 4; i++) opt[i].setText(q.opts[i]);
        if (q.selected >= 0) opt[q.selected].setSelected(true);
        lblTag.setText("QUESTION " + (current + 1) + " OF " + qs.size());
        lblFlag.setText(q.bookmarked ? "BOOKMARKED" : "");
        btnPrev.setEnabled(current > 0);
        boolean last = current == qs.size() - 1;
        btnNext.setText(last ? "Submit ✔" : "Next ▶");
        btnNext.setBase(last ? GREEN_D : ACCENT);
        btnMark.setText(q.bookmarked ? "Bookmarked" : "Bookmark");
        btnMark.setBase(q.bookmarked ? AMBER_DD : AMBER_D);
        refreshNav();
    }

    void refreshNav() {
        int ans = 0, bm = 0, n = qs.size();
        for (int i = 0; i < n; i++) {
            Question q = qs.get(i);
            if (q.selected >= 0) ans++;
            if (q.bookmarked) bm++;
            nav[i].set(q.bookmarked ? AMBER : q.selected >= 0 ? GREEN : UNANS, i == current);
        }
        bar.setValue(ans, n);
        lblCount.setText("Question " + (current + 1) + " of " + n + "   •   " + ans + " answered");
        lblAns.setText(legend(GREEN, "Answered", ans));
        lblMark.setText(legend(AMBER, "Bookmarked", bm));
        lblLeft.setText(legend(UNANS, "Not answered", n - ans));
    }

    void updateTimer() {
        int s = Math.max(secondsLeft, 0);
        pill.setText(String.format("⏱ %02d:%02d", s / 60, s % 60));
        boolean low = secondsLeft <= 60;
        pill.setForeground(low ? new Color(0xFCA5A5) : new Color(0x86EFAC));
        pill.setPill(low ? (secondsLeft % 2 == 0 ? new Color(0x5B1A24) : new Color(0x3B1620)) : new Color(0x123524));
    }

    void tick() {
        secondsLeft--;
        updateTimer();
        if (secondsLeft <= 0) {
            clock.stop();
            JOptionPane.showMessageDialog(this, "Time is up! Your test is being submitted.");
            finish();
        }
    }

    void confirmSubmit() {
        int un = 0, bm = 0;
        for (Question q : qs) { if (q.selected < 0) un++; if (q.bookmarked) bm++; }
        String msg = "Submit the test now?\nUnanswered: " + un + "     Bookmarked: " + bm;
        if (JOptionPane.showConfirmDialog(this, msg, "Submit", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
            finish();
    }

    // ---------- result screen ----------
    static JPanel statCard(String caption, String value, Color valueColor) {
        RoundPanel c = new RoundPanel(CARD, 20);
        c.setLayout(new GridLayout(2, 1, 0, 4));
        c.setBorder(new EmptyBorder(16, 22, 16, 22));
        c.add(label(value, 30, Font.BOLD, valueColor));
        c.add(label(caption, 13, Font.BOLD, MUTED));
        return c;
    }

    void finish() {
        if (finished) return;
        finished = true;
        if (clock != null) clock.stop();
        int n = qs.size(), score = 0, skipped = 0;
        for (Question q : qs) { if (q.isCorrect()) score++; if (q.selected < 0) skipped++; }
        int wrong = n - score - skipped;
        int pct = score * 100 / n;
        String grade = pct >= 90 ? "A+" : pct >= 75 ? "A" : pct >= 60 ? "B" : pct >= 40 ? "C" : "Fail";
        int used = EXAM_SECONDS - Math.max(secondsLeft, 0);
        Color gc = pct >= 40 ? GREEN_L : RED_L;

        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setBackground(BG);
        p.setBorder(new EmptyBorder(22, 28, 20, 28));

        JPanel head = new JPanel(new GridLayout(2, 1, 0, 4));
        head.setOpaque(false);
        head.add(label("Test Result", 30, Font.BOLD, FG));
        head.add(label(student + "   •   " + score + " correct   •   " + wrong + " wrong   •   " + skipped + " skipped",
                15, Font.PLAIN, MUTED));
        JPanel stats = new JPanel(new GridLayout(1, 4, 14, 0));
        stats.setOpaque(false);
        stats.add(statCard("SCORE", score + " / " + n, FG));
        stats.add(statCard("PERCENTAGE", pct + "%", gc));
        stats.add(statCard("GRADE", grade, gc));
        stats.add(statCard("TIME TAKEN", String.format("%02d:%02d", used / 60, used % 60), FG));
        JPanel north = new JPanel(new BorderLayout(0, 16));
        north.setOpaque(false);
        north.add(head, BorderLayout.NORTH);
        north.add(stats, BorderLayout.CENTER);
        p.add(north, BorderLayout.NORTH);

        StringBuilder sb = new StringBuilder("<html><body style='font-family:SansSerif; font-size:13pt; color:#F1F5F9;'>");
        for (int i = 0; i < n; i++) {
            Question q = qs.get(i);
            boolean ok = q.isCorrect();
            String yours = q.selected < 0 ? "<i>not answered</i>" : esc(q.opts[q.selected]);
            sb.append("<p><b>Q").append(i + 1).append(". ").append(esc(q.text)).append("</b><br>")
              .append("<font color='").append(ok ? "#4ADE80" : "#F87171").append("'><b>")
              .append(ok ? "CORRECT" : q.selected < 0 ? "SKIPPED" : "WRONG")
              .append("</b> &nbsp;Your answer: ").append(yours).append("</font>");
            if (!ok) sb.append("<br><font color='#4ADE80'>Correct answer: ").append(esc(q.opts[q.ans])).append("</font>");
            sb.append("</p>");
        }
        sb.append("</body></html>");
        JEditorPane review = new JEditorPane("text/html", sb.toString());
        review.setEditable(false);
        review.setBackground(CARD);
        review.setBorder(new EmptyBorder(14, 20, 14, 20));
        review.setCaretPosition(0);
        JScrollPane sp = new JScrollPane(review);
        sp.setBorder(new LineBorder(LINE, 1, true));
        p.add(sp, BorderLayout.CENTER);

        RButton again = new RButton("Retake Test", ACCENT), exit = new RButton("Exit", RED);
        again.addActionListener(e -> swap(startPanel()));
        exit.addActionListener(e -> System.exit(0));
        JPanel foot = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 4));
        foot.setOpaque(false);
        foot.add(again); foot.add(exit);
        p.add(foot, BorderLayout.SOUTH);

        swap(p);
    }

    static void initLook() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); } catch (Exception ignored) { }
        UIManager.put("OptionPane.background", CARD);
        UIManager.put("Panel.background", CARD);
        UIManager.put("OptionPane.messageForeground", FG);
    }

    public static void main(String[] args) {
        initLook();
        SwingUtilities.invokeLater(OnlineTest::new);
    }
}