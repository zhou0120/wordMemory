package com.homework.ui;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

import com.homework.Service.ReviewService;
import com.homework.domain.Word;

/**
 * 错题复习页。
 *
 * 视觉沿用拼写页（WordJFrame）那一套：同一张深色背景图 + 一张悬浮白卡片，
 * 卡片内部按 BorderLayout 分三块：
 *   顶部  ——「← 返回」+ 标题「错题复习」+ 错题条数胶囊
 *   中部  —— 斑马纹表格（无数据时切成“空状态”提示）
 *   底部  ——「清空列表」（次要） + 「开始背诵」（主按钮）
 *
 * 业务逻辑仍然只有三条：读错题、清空错题、带着错题列表进拼写页复习。
 */
public class ReviewJFrame extends BaseJFrame {

    /* ================= 数据 / 服务 ================= */
    ReviewService reviewService = new ReviewService();   // 在字段处初始化：initPanel 里要用，晚赋值就会 NPE
    List<Word> words;                                    // 当前错题列表，进拼写页复习时直接传过去
    String username;

    /* ================= 菜单 ================= */
    // 菜单栏的公共字段（jMenuBar / jMenu / aboutmenu / jMenuItem1 / jMenuItem2 / aboutItem）由 BaseJFrame 提供

    /* ================= 界面组件 ================= */
    JButton jButton;        // 开始背诵（主按钮）
    JButton ClearButton;    // 清空列表（次要按钮）
    JButton backButton;     // ← 返回
    JLabel nameLabel;       // 标题下的欢迎语
    JLabel countLabel;      // 右上角条数胶囊

    JPanel rootPanel;       // 白卡片本体
    JPanel topPanel;        // 卡片头部
    JPanel centerPanel;     // 表格 / 空状态 的切换容器
    CardLayout centerLayout;

    DefaultTableModel model;
    JTable table;
    JScrollPane scrollPane;

    String[] columns = {"单词", "音标", "释义"};

    /* 表格配色：斑马纹只做极浅的错行，避免抢内容；选中行用品牌蓝的浅色调 */
    private static final Color STRIPE_BG = new Color(0xF8FBFF);
    private static final Color SELECT_BG = new Color(0xD9E8FB);
    private static final Color HEADER_BG = new Color(0xF2F7FD);

    private static final String FONT_FAMILY = "PingFang SC";

    /* ================= 构造 ================= */

    public ReviewJFrame() {
    }

    public ReviewJFrame(int width, int height, String username) {
        this.username = (username == null) ? "" : username;
        init_JFrame(width, height, this.username);
    }

    private void init_JFrame(int width, int height, String username) {
        this.username = username;
        super.initBaseFrame(width, height, "错题复习 · 单词背诵APP");   // 窗口属性 + 菜单栏 + 内容 + 居中显示，交给基类
    }

    /* ================= 窗口策略：只覆写“和别的页不一样”的这两点 ================= */

    /**
     * 错题复习页是从主页弹出的子页面：关掉只关这扇窗。
     * 注意：主页在点“错题复习”卡片时就已经 dispose 了，所以关掉本页必须把主页开回来，
     * 否则会变成“没有任何窗口、但 java 进程还挂着”的状态（见 onWindowClosed）。
     */
    @Override
    protected int defaultCloseOperation() {
        return DISPOSE_ON_CLOSE;
    }

    /** 点右上角 × 关闭错题复习页：回到主页面（和页面上的“← 返回”一致）。 */
    @Override
    protected void onWindowClosed() {
        new MainJFrame(1000, 700, username);
    }

    /** 表格至少要有 720×520 才不挤 */
    @Override
    protected Dimension minimumWindowSize() {
        return new Dimension(720, 520);
    }

    /* ================= 页面 ================= */

    /** 错题复习页内容（原来的 initPanel） */
    @Override
    protected void initContent() {
        initPanel(username);
    }

    private void initPanel(String username) {

        /* ---------- 白卡片：圆角 + 细边，内部上中下三块 ---------- */
        rootPanel = new CardPanel(20, new Color(255, 255, 255, 250), UiKit.LINE);   // 圆角白卡片由基类提供
        rootPanel.setPreferredSize(new Dimension(700, 450));
        rootPanel.setLayout(new BorderLayout());
        rootPanel.setBorder(BorderFactory.createEmptyBorder(22, 32, 24, 32));

        /* ---------- 顶部：返回 + 标题 + 条数胶囊 ---------- */
        backButton = new GhostButton("← 返回");
        backButton.setPreferredSize(new Dimension(92, 32));
        backButton.setMaximumSize(new Dimension(92, 32));
        backButton.addActionListener(this);

        // 用 FlowLayout 包一层：BorderLayout 的 WEST 会把按钮拉满整个头部高度
        JPanel backWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        backWrap.setOpaque(false);
        backWrap.add(backButton);

        JLabel titleLabel = new JLabel("错题复习");
        titleLabel.setFont(new Font(FONT_FAMILY, Font.BOLD, 20));
        titleLabel.setForeground(UiKit.TEXT);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        nameLabel = new JLabel("欢迎回来，" + username);
        nameLabel.setFont(new Font(FONT_FAMILY, Font.PLAIN, 12));
        nameLabel.setForeground(UiKit.TEXT_SUB);
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.add(titleLabel);
        titleBox.add(Box.createRigidArea(new Dimension(0, 4)));
        titleBox.add(nameLabel);

        // 条数胶囊：白底蓝字的小圆角标签，条数在 refreshTable() 里更新
        countLabel = new UiKit.RoundedLabel("共 0 条", new Color(0xEAF2FE), 16, UiKit.PRIMARY);
        countLabel.setFont(new Font(FONT_FAMILY, Font.BOLD, 12));
        countLabel.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));

        // GridBagLayout 只做一件事：让胶囊保持自己的 preferredSize 并垂直居中，不被拉成整列高
        JPanel badgeWrap = new JPanel(new GridBagLayout());
        badgeWrap.setOpaque(false);
        badgeWrap.add(countLabel);

        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);
        header.add(backWrap, BorderLayout.WEST);
        header.add(titleBox, BorderLayout.CENTER);
        header.add(badgeWrap, BorderLayout.EAST);

        // 头部下面一条 1px 分割线，把导航区和内容区分开（同拼写页的处理）
        JPanel divider = new JPanel();
        divider.setBackground(UiKit.LINE);
        divider.setPreferredSize(new Dimension(0, 1));

        JPanel dividerWrap = new JPanel(new BorderLayout());
        dividerWrap.setOpaque(false);
        dividerWrap.setBorder(BorderFactory.createEmptyBorder(16, 0, 14, 0));
        dividerWrap.add(divider, BorderLayout.CENTER);

        topPanel = new JPanel(new BorderLayout());
        topPanel.setOpaque(false);
        topPanel.add(header, BorderLayout.CENTER);
        topPanel.add(dividerWrap, BorderLayout.SOUTH);
        rootPanel.add(topPanel, BorderLayout.NORTH);

        /* ---------- 中部：表格 + 空状态，用 CardLayout 二选一 ---------- */
        model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;                 // 只读：点单元格不会掉进编辑态
            }
        };
        table = createTable(model);

        scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());        // 边框交给外层圆角卡片画
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);         // 滚轮一次两行，手感不飘

        JPanel tableCard = new CardPanel(14, Color.WHITE, UiKit.LINE);
        tableCard.setLayout(new BorderLayout());
        tableCard.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        tableCard.add(scrollPane, BorderLayout.CENTER);

        JLabel emptyTitle = new JLabel("错题集是空的");
        emptyTitle.setFont(new Font(FONT_FAMILY, Font.BOLD, 16));
        emptyTitle.setForeground(UiKit.TEXT);

        JLabel emptyTip = new JLabel("在拼写页答错的单词会自动收进这里");
        emptyTip.setFont(new Font(FONT_FAMILY, Font.PLAIN, 12));
        emptyTip.setForeground(UiKit.TEXT_SUB);

        JPanel emptyBox = new JPanel();
        emptyBox.setOpaque(false);
        emptyBox.setLayout(new BoxLayout(emptyBox, BoxLayout.Y_AXIS));
        emptyTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        emptyTip.setAlignmentX(Component.CENTER_ALIGNMENT);
        emptyBox.add(emptyTitle);
        emptyBox.add(Box.createRigidArea(new Dimension(0, 6)));
        emptyBox.add(emptyTip);

        JPanel emptyPanel = new JPanel(new GridBagLayout());   // GridBagLayout = 水平垂直都居中
        emptyPanel.setOpaque(false);
        emptyPanel.add(emptyBox);

        centerLayout = new CardLayout();
        centerPanel = new JPanel(centerLayout);
        centerPanel.setOpaque(false);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));
        centerPanel.add(tableCard, "table");
        centerPanel.add(emptyPanel, "empty");
        rootPanel.add(centerPanel, BorderLayout.CENTER);

        /* ---------- 底部：清空（次要） + 开始背诵（主按钮） ---------- */
        ClearButton = new GhostButton("清空列表", true);   // true = 危险色，提醒这是破坏性操作
        ClearButton.addActionListener(this);

        jButton = new UiKit.PrimaryButton("开始背诵");
        jButton.setPreferredSize(new Dimension(150, 42));
        jButton.setMaximumSize(new Dimension(150, 42));
        jButton.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        jButton.addActionListener(this);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        bottomPanel.setOpaque(false);
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(18, 0, 0, 0));
        bottomPanel.add(ClearButton);
        bottomPanel.add(jButton);
        rootPanel.add(bottomPanel, BorderLayout.SOUTH);

        /* ---------- 背景图：Images/bg_word_dark.png，卡片居中 —— 这段装在基类里了 ---------- */
        setContentPane(backgroundWithCard("Images/bg_word_dark.png", new Color(0x1B2733), rootPanel));

        refreshTable();   // 读数据 → 填表 → 更新胶囊 → 决定显示表格还是空状态
    }

    /** 表格外观：表头浅蓝灰底、无网格线、行高 38、斑马纹。 */
    private JTable createTable(DefaultTableModel model) {
        JTable t = new JTable(model);

        t.setFont(new Font(FONT_FAMILY, Font.PLAIN, 14));
        t.setForeground(UiKit.TEXT);
        t.setBackground(Color.WHITE);
        t.setRowHeight(38);
        t.setShowGrid(false);                                  // 去掉默认网格线，靠斑马纹分行
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setFillsViewportHeight(true);                         // 行数少时白底也铺满整块区域
        t.setSelectionBackground(SELECT_BG);
        t.setSelectionForeground(UiKit.TEXT);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // 表头：浅蓝灰底 + 加粗小字 + 底部一条分割线
        JTableHeader header = t.getTableHeader();
        header.setPreferredSize(new Dimension(0, 38));
        header.setReorderingAllowed(false);                     // 列不允许拖动，避免列顺序错乱
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                label.setBackground(HEADER_BG);
                label.setForeground(UiKit.TEXT_LABEL);
                label.setFont(new Font(FONT_FAMILY, Font.BOLD, 13));
                label.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, UiKit.LINE),
                        BorderFactory.createEmptyBorder(0, 14, 0, 14)));
                return label;
            }
        });

        // 单元格：左内边距 14，斑马纹，音标列用次一级灰度
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                label.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
                label.setBackground(isSelected ? SELECT_BG : (row % 2 == 0 ? Color.WHITE : STRIPE_BG));
                label.setForeground(column == 1 ? UiKit.TEXT_LABEL : UiKit.TEXT);   // 音标弱化一档
                return label;
            }
        });

        // 列宽：音标最长，给多 40px；三列按比例自适应剩余宽度
        t.getColumnModel().getColumn(0).setPreferredWidth(180);
        t.getColumnModel().getColumn(1).setPreferredWidth(220);
        t.getColumnModel().getColumn(2).setPreferredWidth(200);
        return t;
    }

    /**
     * 重新读错题文件并刷新页面：表格、条数胶囊、空状态、主按钮可用性一次改到位。
     * 增删错题后都调它，不要各自 model.addRow / setText，否则很容易只改一半。
     */
    private void refreshTable() {
        words = reviewService.LoadWrongWords();

        model.setRowCount(0);
        for (Word word : words) {
            // 数据文件的语义是 “中文,音标,英文”：word=中文释义，translate=英文单词
            model.addRow(new Object[]{word.getTranslate(), word.getPhonetic(), word.getWord()});
        }

        countLabel.setText("共 " + words.size() + " 条");

        boolean empty = words.isEmpty();
        centerLayout.show(centerPanel, empty ? "empty" : "table");
        jButton.setEnabled(!empty);            // 没有错题就没必要点“开始背诵”
        ClearButton.setEnabled(!empty);
    }

    /* ================= 事件 ================= */

    /** 只处理错题页自己的按钮；退出/重新登录/关于我们已由 BaseJFrame 接管 */
    @Override
    protected void onAction(ActionEvent e) {
        Object obj = e.getSource();
        if (obj == backButton) {                  // 返回主页面，带上原用户名
            switchTo(() -> new MainJFrame(1000, 700, username));
        } else if (obj == jButton) {
            if (words == null || words.isEmpty()) {
                return;                                  // 按钮置灰时点不到，这里再兜一层
            }
            List<Word> wordsToSpell = new ArrayList<>(words);   // 传副本：拼写页会改自己的 list，不动这张表的数据源
            switchTo(() -> new WordJFrame(800, 600, username, wordsToSpell));
        } else if (obj == ClearButton) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "确定清空全部错题记录吗？", "清空错题集",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                return;
            }
            if (reviewService.clearWrongWord()) {
                refreshTable();               // 表格清空 + 胶囊归零 + 切到空状态，不再单独弹“成功”
            } else {
                JOptionPane.showMessageDialog(this, "清空失败，详情看控制台日志",
                        "清空失败", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

}
