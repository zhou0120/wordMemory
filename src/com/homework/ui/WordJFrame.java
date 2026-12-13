package com.homework.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.KeyListener;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import com.homework.Service.SpellService;
import com.homework.Service.ReviewService;
import com.homework.domain.Word;
public class WordJFrame extends BaseJFrame implements ActionListener {
    ReviewService reviewService = new ReviewService();   // 错题读写统一交给 ReviewService，格式只用维护一份
    ArrayList<Word> list = new ArrayList<Word>();
    static int count = 0;
    static int ErrCount = 0;
    // 菜单栏的公共字段（jMenuBar / jMenu / jMenuItem1 / jMenuItem2 / aboutItem）由 BaseJFrame 提供

    JPanel root;
    JPanel topPanel;
    JPanel centerPanel;
    JPanel bottomPanel;
    JLabel chineseLabel;
    JLabel phoneticLabel;
    JLabel hintLabel;                                         // 空输入时的红色提示，固定高度避免布局跳动
    JTextField textField;
    JButton jbutton;
    JButton back;
    String userName = "";                                     // 从主页面带过来的用户名，点“返回”时要带回主页面
    SpellService sp;                                          // 词库路径由构造函数决定
    private static final String DEFAULT_WORD_FILE = MainJFrame.LIBRARY_DIR + "/word1.txt";

    public WordJFrame(){
        this(800, 600, "", DEFAULT_WORD_FILE);
    }
    /** 指定词库文件的简写构造：统一 800×600 开窗（原来这个构造只建了菜单、窗口根本不显示） */
    public WordJFrame(String wordFilePath){
        this(800, 600, "", wordFilePath);
    }
    public WordJFrame(int width,int height){
        this(width, height, "", DEFAULT_WORD_FILE);
    }
    public WordJFrame(int width,int height,String userName){
        this(width, height, userName, DEFAULT_WORD_FILE);
    }
    /** 完整构造：可指定词库文件路径。导入用户自定义词库后通过此构造直接开背。 */
    public WordJFrame(int width,int height,String userName, String wordFilePath){
        this.userName = (userName == null) ? "" : userName;
        sp = new SpellService(wordFilePath);
        initJFrame(width,height);
        //this.addKeyListener(this);   // 添加KeyListener

    }
    /** 用合并好的单词列表开背（主页勾选多个词库时用）。 */
    public WordJFrame(int width,int height,String userName, List<Word> words){
        this.userName = (userName == null) ? "" : userName;
        sp = new SpellService(words);
        initJFrame(width,height);
        //this.addKeyListener(this);   // 添加KeyListener
    }
    private void initJFrame(int width,int height){
        // count/ErrCount 是 static，切换词库重新进入时如果不归零，会用旧下标越界
        count = 0;
        ErrCount = 0;
        list.clear();
        initBaseFrame(width, height, "单词拼写");   // 窗口属性 + 菜单栏 + 内容 + 居中显示，交给基类
    }


    @Override
    protected void initContent(){
        if (sp.getTotalCount() <= 0) {
            JOptionPane.showMessageDialog(this,
                    "这个词库里没有单词，先回主页导入或选择一个词库吧。",
                    "词库为空", JOptionPane.WARNING_MESSAGE);
            // 用 switchTo：标记“我在跳转”，基类就不会再把本窗口 setVisible(true) 显示出来
            switchTo(() -> new MainJFrame(1000, 700, userName));
            return;
        }
        initPanel();
    }

    /** 右上角 × 关闭拼写页：回主页，而不是直接退出整个程序（和“← 返回”保持一致）。 */
    @Override
    protected int defaultCloseOperation() {
        return DISPOSE_ON_CLOSE;
    }

    @Override
    protected void onWindowClosed() {
        new MainJFrame(1000, 700, userName);
    }

    private void initPanel(){
        Word word = sp.findWord(count);
        String chinese = word.getWord();      // 数据文件格式：中文,音标,英文，所以第一段是中文释义
        String phonetic = word.getPhonetic();

        /* ---------- 卡片：圆角白底 + 细边，内部用 BorderLayout 分上中下三块 ---------- */
        root = new CardPanel(20, new Color(255, 255, 255, 250), UiKit.LINE);   // 圆角白卡片改用基类提供的
        root.setPreferredSize(new Dimension(600, 500));
        root.setLayout(new BorderLayout());
        root.setBorder(BorderFactory.createEmptyBorder(24, 40, 28, 40));

        /* ---------- 顶部：返回按钮（左） + 标题（中） ---------- */
        back = new GhostButton("← 返回");      // 次要按钮样式由基类提供
        back.setPreferredSize(new Dimension(92, 32));
        back.setMaximumSize(new Dimension(92, 32));
        back.addActionListener(this);

        JLabel titleLabel = new JLabel("单词拼写", SwingConstants.CENTER);
        titleLabel.setFont(new Font("PingFang SC", Font.BOLD, 20));
        titleLabel.setForeground(UiKit.TEXT);

        // 右侧放一个和返回按钮同宽的占位，标题才会真正居中
        JPanel headSpacer = new JPanel();
        headSpacer.setOpaque(false);
        headSpacer.setPreferredSize(new Dimension(92, 32));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(back, BorderLayout.WEST);
        header.add(titleLabel, BorderLayout.CENTER);
        header.add(headSpacer, BorderLayout.EAST);

        // 标题下面一条 1px 浅色分割线，把“导航区”和“答题区”分开
        JPanel divider = new JPanel();
        divider.setBackground(UiKit.LINE);
        divider.setPreferredSize(new Dimension(0, 1));
        JPanel dividerWrap = new JPanel(new BorderLayout());
        dividerWrap.setOpaque(false);
        dividerWrap.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        dividerWrap.add(divider, BorderLayout.CENTER);

        topPanel = new JPanel(new BorderLayout());
        topPanel.setOpaque(false);
        topPanel.add(header, BorderLayout.NORTH);
        topPanel.add(dividerWrap, BorderLayout.SOUTH);
        root.add(topPanel, BorderLayout.NORTH);

        /* ---------- 中部：提示语 + 中文释义 + 音标 + 输入框，整体垂直居中 ---------- */
        // === 新增代码：进度可视化面板开始 ===
        JPanel progressPanel = new JPanel();
        progressPanel.setLayout(new BoxLayout(progressPanel, BoxLayout.Y_AXIS));
        progressPanel.setOpaque(false);

        // 进度文本 (显示时从 1 开始)
        int currentProgress = Math.min(count + 1, sp.getTotalCount());
        JLabel progressTextLabel = new JLabel("当前进度: " + currentProgress + " / " + sp.getTotalCount());
        progressTextLabel.setFont(new Font("PingFang SC", Font.PLAIN, 13));
        progressTextLabel.setForeground(UiKit.TEXT_LABEL);
        progressTextLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // 自定义进度条
        CustomProgressBar progressBar = new CustomProgressBar(count, sp.getTotalCount());
        progressBar.setAlignmentX(Component.CENTER_ALIGNMENT);

        // 错误次数提示（移到这里，随着每次重绘实时刷新）
        JLabel wrongLabel = new JLabel("错误次数：" + ErrCount);
        wrongLabel.setFont(new Font("PingFang SC", Font.PLAIN, 12));
        wrongLabel.setForeground(ErrCount > 0 ? new Color(0xC0392B) : UiKit.TEXT_SUB); // 错题大于0标红
        wrongLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // 组装进度区域
        progressPanel.add(progressTextLabel);
        progressPanel.add(Box.createRigidArea(new Dimension(0, 6)));
        progressPanel.add(progressBar);
        progressPanel.add(Box.createRigidArea(new Dimension(0, 8)));
        progressPanel.add(wrongLabel);
        // === 新增代码：进度可视化面板结束 ===

        JLabel tipLabel = new JLabel("根据中文提示，写出对应的英文单词", SwingConstants.CENTER);
        tipLabel.setFont(new Font("PingFang SC", Font.PLAIN, 12));
        tipLabel.setForeground(UiKit.TEXT_SUB);
        tipLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        chineseLabel = new JLabel(chinese, SwingConstants.CENTER);
        chineseLabel.setFont(new Font("PingFang SC", Font.BOLD, 34));
        chineseLabel.setForeground(UiKit.TEXT);
        chineseLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        phoneticLabel = new JLabel(phonetic, SwingConstants.CENTER);
        phoneticLabel.setFont(new Font("PingFang SC", Font.PLAIN, 15));
        phoneticLabel.setForeground(UiKit.TEXT_SUB);
        phoneticLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        textField = UiKit.textField();                     // 复用 UiKit 的圆角输入框（聚焦时描边变蓝）
        textField.setFont(new Font("PingFang SC", Font.PLAIN, 16));
        textField.setPreferredSize(new Dimension(420, 46));
        textField.setMaximumSize(new Dimension(420, 46));
        textField.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 16));
        textField.setAlignmentX(Component.CENTER_ALIGNMENT);
        // 回车等同于点“下一个”
        textField.addActionListener(e -> jbutton.doClick());
        // === 新增代码：让输入框在页面刷新后自动获取焦点 ===
        SwingUtilities.invokeLater(() -> textField.requestFocusInWindow());

        centerPanel = new JPanel();
        centerPanel.setOpaque(false);
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.add(Box.createVerticalGlue());         // 上方弹性留白 → 内容整体居中
        centerPanel.add(progressPanel);
        centerPanel.add(Box.createRigidArea(new Dimension(0, 24))); // 增加点间距更美观
        centerPanel.add(tipLabel);
        centerPanel.add(Box.createRigidArea(new Dimension(0, 12)));
        centerPanel.add(chineseLabel);
        centerPanel.add(Box.createRigidArea(new Dimension(0, 6)));
        centerPanel.add(phoneticLabel);
        centerPanel.add(Box.createRigidArea(new Dimension(0, 26)));
        centerPanel.add(textField);

        // 空输入提示：默认只放一个空格占高度，出错时才显示红字，布局不会上下跳
        hintLabel = new JLabel(" ", SwingConstants.CENTER);
        hintLabel.setFont(new Font("PingFang SC", Font.PLAIN, 12));
        hintLabel.setForeground(new Color(0xC0392B));
        hintLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        hintLabel.setPreferredSize(new Dimension(420, 18));
        hintLabel.setMaximumSize(new Dimension(420, 18));
        centerPanel.add(hintLabel);
        centerPanel.add(Box.createVerticalGlue());         // 下方弹性留白
        root.add(centerPanel, BorderLayout.CENTER);

        //按Enter键下一个单词
        jbutton = new UiKit.PrimaryButton("下一个(enter)");


        jbutton.setPreferredSize(new Dimension(180, 42));
        jbutton.setMaximumSize(new Dimension(180, 42));
        jbutton.addActionListener(this);



        bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        bottomPanel.setOpaque(false);
        bottomPanel.add(jbutton);
        root.add(bottomPanel, BorderLayout.SOUTH);

        /* ---------- 卡片在窗口里水平垂直居中 ---------- */
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setOpaque(false);                    // 必须透明，才能露出背景图
        outer.add(root);

        // 背景：浅色底 + 与主页面一致的壁纸（blue=纯色，brown=棕色渐变），由 MainJFrame 统一绘制
        JPanel bgPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(new Color(0xF5FAFE));
                g2.fillRect(0, 0, getWidth(), getHeight());
                MainJFrame.drawWallpaper(g2, getWidth(), getHeight());
                g2.dispose();
            }
        };
        bgPanel.add(outer, BorderLayout.CENTER);
        this.setContentPane(bgPanel);   // 用背景面板作为窗体内容区

    }
    /** 只处理拼写页自己的组件；退出/重新登录/关于我们已由 BaseJFrame 接管 */
    @Override
    protected void onAction(ActionEvent e) {
        Object obj = e.getSource();
        if (obj == back) {                            // 返回按钮：关掉拼写页，带原用户名回到主页面
            switchTo(() -> new MainJFrame(1000, 700, userName));
        }
        else if(obj == jbutton){
            String ans = textField.getText();
            // 空输入原来直接 return，界面毫无反应，用户会以为按钮失灵。
            // 现在给一行红字提示，并把光标放回输入框。
            if (ans == null || ans.trim().isEmpty()) {
                showHint("请先输入单词，再点“下一个”");
                textField.requestFocusInWindow();
                return;
            }
            showHint(" ");                            // 有输入了就把提示清掉

            Word current = sp.findWord(count);        // 当前题只取一次，避免下面重复调用
            // 判分不能直接 equals：用户多打一个空格、或者首字母大写，都不该算错
            if(!ans.trim().equalsIgnoreCase(current.getTranslate().trim())){
                // 错题交给 ReviewService 落盘：统一逗号格式（中文,音标,英文），写完立即关流
                // ReviewService 内部会去重，同一个单词反复答错不会写重复行
                reviewService.saveWrongWord(current);
                ErrCount++;
                list.add(new Word(current));
                JOptionPane.showMessageDialog(this, current.getTranslate());
            } else {
                MainJFrame.todayDone++;   // 只有拼写正确才累计到主页“今日单词”进度条
            }
            count++;

            // 背完所有单词：弹出统计结果，不再渲染下一个单词
            if(count >= sp.getTotalCount()){
                StringBuilder sb = new StringBuilder();
                sb.append("背诵结束！共 ").append(sp.getTotalCount())
                        .append(" 个单词，错误 ").append(ErrCount).append(" 个");
                if(!list.isEmpty()){
                    sb.append("：\n");
                    for(Word w : list){
                        sb.append(w.getWord()).append("  ").append(w.getTranslate()).append("\n");
                    }
                }
                JOptionPane.showMessageDialog(this, sb.toString());

                // 原来这里不问用户就直接重置、重开一轮，注释写的“二选一”并没有实现。
                // 现在真的二选一：再来一轮 / 回主页面。
                int choice = JOptionPane.showConfirmDialog(this,
                        "要再来一轮吗？\n选“否”回到主页面。",
                        "本轮结束", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);

                count = 0;
                ErrCount = 0;
                list.clear();

                if (choice == JOptionPane.YES_OPTION) {
                    initPanel();
                    revalidate();
                    repaint();
                    // 把“抢焦点”的操作放到队列最后，避开回车余波
                    SwingUtilities.invokeLater(() -> textField.requestFocusInWindow());
                } else {
                    switchTo(() -> new MainJFrame(1000, 700, userName));
                }
                return;
            }

            textField.setText("");
            initPanel();   // 按新的 count 重新渲染中文/音标/输入框/按钮（内部会 setContentPane 替换旧内容）
            revalidate();
            repaint();
            // 等界面刷新完，乖乖把光标放回输入框
            SwingUtilities.invokeLater(() -> textField.requestFocusInWindow());
        }
    }

    /** 在输入框下方显示一行红色提示；传 " " 表示清空（保留高度）。 */
    private void showHint(String text) {
        if (hintLabel != null) {
            hintLabel.setText(text == null || text.isEmpty() ? " " : text);
        }
    }


    /**
     * 新增：自定义圆角进度条组件
     */
    private static class CustomProgressBar extends JComponent {
        private final int current;
        private final int total;

        public CustomProgressBar(int current, int total) {
            this.current = current;
            this.total = total;
            // 设定进度条的固定宽高
            setPreferredSize(new Dimension(360, 12));
            setMaximumSize(new Dimension(360, 12));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int arc = h; // 圆角弧度等于高度，形成胶囊状

            // 1. 画背景轨道（浅灰蓝）
            g2.setColor(new Color(0xE2EAF3));
            g2.fillRoundRect(0, 0, w, h, arc, arc);

            // 2. 计算进度并画前景
            if (total > 0) {
                double percent = (double) current / total;
                int progressWidth = (int) (w * percent);
                // 如果进度大于0，为了避免宽为1、2个像素时圆角变尖，最小画一个完整的圆
                if (progressWidth > 0) {
                    progressWidth = Math.max(progressWidth, h);
                    g2.setColor(UiKit.PRIMARY);
                    g2.fillRoundRect(0, 0, progressWidth, h, arc, arc);
                }
            }
            g2.dispose();
        }
    }
}

