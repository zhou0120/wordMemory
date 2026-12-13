package com.homework.ui;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;

/**
 * 所有页面窗口的抽象基类。
 *
 * 为什么要它：
 * 登录页 / 注册页 / 主页 / 拼写页 / 错题复习页 这 5 个窗口，原来每个文件里都各自抄了一遍
 * “这样一段”：设置标题尺寸 → 建“菜单/关于我们”菜单栏 → 建内容 → 居中 → 显示，
 * 以及“退出 / 重新登录 / 制作团队”这三个菜单事件的重复处理，
 * 甚至连圆角白卡片、次要按钮这类自绘小组件都在 WordJFrame、ReviewJFrame 里各写了一份。
 * 任何一处要改（比如团队信息、重新登录跳到哪），都得改 5 个文件，漏一个就不一致。
 *
 * 现在分工：
 *  - 基类（本文件）负责“所有窗口都一样的部分”：窗口属性、菜单栏、菜单事件、公共自绘组件、背景图+卡片包装；
 *  - 子类只负责“这一页独有的部分”：实现 {@link #initContent()}（画自己页面的内容），
 *    需要时在 {@link #onAction(ActionEvent)} 里处理自己页面上的按钮。
 *
 * 子类怎么用（三行）：
 * <pre>
 * public class XxxJFrame extends BaseJFrame {
 *     public XxxJFrame(int w, int h) { initBaseFrame(w, h, "窗口标题"); }   // ① 构造函数交给基类
 *     protected void initContent() { ... }                                 // ② 只画自己的内容
 *     protected void onAction(ActionEvent e) { ... }                       // ③ 只处理自己的按钮
 * }
 * </pre>
 */
abstract class BaseJFrame extends JFrame implements ActionListener {

    /* ================= 各页面共用的常量 ================= */

    /** 全项目统一字体：macOS 系统的中文/英文都好看的苹方 */
    protected static final String FONT_FAMILY = "PingFang SC";

    /** “关于我们 → 制作团队”弹出的统一文案，改团队信息只改这一处 */
    protected static final String TEAM_INFO = "制作团队：周博浩、苏立浩、刘明欢";

    /** 卡片里“关于”对话框的标题 */
    private static final String TEAM_TITLE = "制作团队";

    /* ================= 公共菜单栏 ================= */

    /** 菜单栏本体 */
    protected JMenuBar jMenuBar;
    /** “菜单”这个一级菜单：里面固定有 退出 / 重新登录（子类还可以追加，例如主页的“壁纸”） */
    protected JMenu jMenu;
    /** “关于我们”一级菜单 */
    protected JMenu aboutmenu;
    /** 菜单项：退出 */
    protected JMenuItem jMenuItem1;
    /** 菜单项：重新登录 */
    protected JMenuItem jMenuItem2;
    /** 菜单项：制作团队 */
    protected JMenuItem aboutItem;

    /* ================= 子类入口 ================= */

    /**
     * 子类构造函数里唯一要调的方法：把窗口的公共部分一次性装好。
     *
     * 执行顺序特意是“先属性 → 再菜单 → 再内容 → 最后居中 + 显示”：
     * 内容建完再 setLocationRelativeTo(null)，窗口才是按真实内容尺寸居中，而不是按初始尺寸抖一下。
     *
     * @param width  窗口宽
     * @param height 窗口高
     * @param title  窗口标题（各页面自己定，例如“登录”“单词拼写”）
     */
    protected final void initBaseFrame(int width, int height, String title) {
        setTitle(title);
        setSize(width, height);
        setDefaultCloseOperation(defaultCloseOperation());

        // 窗口真正关掉之后的通知（子类可覆写 onWindowClosed 做收尾，例如回主页）
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                if (!switchingPage) {          // 主动跳转时不重复触发，避免又开出一个多余窗口
                    onWindowClosed();
                }
            }
        });

        // 最小尺寸：默认不限，子类可覆写 minimumWindowSize() 防止被拖到 0×0
        Dimension min = minimumWindowSize();
        if (min != null) {
            setMinimumSize(min);
        }

        initMenuBar();     // 公共菜单栏（退出 / 重新登录 / 关于我们）
        initContent();     // 子类实现：画自己这一页

        // 子类可能在 initContent() 里就决定跳走（例如词库为空，直接回主页并 dispose 自己）。
        // 那种情况绝不能再往下走，否则 setVisible(true) 会把刚关掉的窗口又显示出来，
        // 结果就是“一个空窗口 + 一个主页”同时开着。
        if (switchingPage) {
            return;
        }

        setLocationRelativeTo(null);   // 屏幕正中弹出
        setVisible(true);
    }

    /** 子类实现：画这一页独有的内容（一般就是原来的 init_all / initPanel 那一段） */
    protected abstract void initContent();

    /**
     * 子类实现：处理自己页面上的组件事件（按钮、返回等）。
     * 公共菜单事件（退出 / 重新登录 / 制作团队）已经被基类截走了，这里收不到。
     * 默认空实现，子类没有额外按钮就不用写。
     */
    protected void onAction(ActionEvent e) {
        // 默认什么也不做
    }

    /* ================= 可覆写的窗口策略 ================= */

    /**
     * 是否已经“主动跳转到别的页面”。
     * 主动跳转（返回、开始背诵等）本来就会 dispose 当前窗口，
     * 这时不应该再触发 onWindowClosed 里的默认收尾，否则会多开一个窗口。
     */
    protected boolean switchingPage = false;

    /**
     * 跳到另一个页面：先标记“我在跳转”，再关掉当前窗口，最后打开新窗口。
     *
     * 子类凡是“关掉自己 + 打开下一页”的地方都应该用它，而不是直接 dispose()：
     * 直接 dispose 会触发 windowClosed，收尾逻辑可能又开一次窗口（重复窗口的老 bug）。
     *
     * @param openNext 打开新窗口的动作；不需要打开新窗口时传 null
     */
    protected final void switchTo(Runnable openNext) {
        switchingPage = true;
        dispose();
        if (openNext != null) {
            openNext.run();
        }
    }

    /**
     * 窗口被真正关闭（用户点了右上角 × ）之后的收尾钩子。
     * 默认什么也不做；错题复习页 / 拼写页可以覆写成“回主页”，
     * 否则主页面已经被关掉、这里再关一次就变成“没有窗口但程序不退出”。
     */
    protected void onWindowClosed() {
        // 默认什么也不做
    }

    /**
     * 点右上角关闭按钮时的行为。
     * 默认 EXIT_ON_CLOSE（登录页/注册页/主页关掉就退出程序）；
     * 错题复习页、拼写页是“从上一页弹出的子页面”，覆写成 DISPOSE_ON_CLOSE，
     * 关闭时由 onWindowClosed() 带回主页面。
     */
    protected int defaultCloseOperation() {
        return JFrame.EXIT_ON_CLOSE;
    }

    /** 窗口最小尺寸，返回 null 表示不限制 */
    protected Dimension minimumWindowSize() {
        return null;
    }

    /**
     * 菜单栏钩子：子类可以往“菜单”里追加自己的菜单项。
     * 主页用它加了“壁纸 → 星空 / 森林 / 猫咪 + 导入本地壁纸”；其它页面不用管。
     * 插入位置是在“退出/重新登录”之后、分割线之前。
     */
    protected void addExtraMenus(JMenu menu) {
        // 默认不追加
    }

    /* ================= 菜单栏的搭建与事件 ================= */

    /** 建公共菜单栏：菜单（退出 / 重新登录 [/ 子类追加]）、关于我们（制作团队） */
    private void initMenuBar() {
        jMenuBar = new JMenuBar();

        jMenu = new JMenu("菜单");
        jMenuItem1 = new JMenuItem("退出");
        jMenuItem2 = new JMenuItem("重新登录");
        jMenuItem1.addActionListener(this);
        jMenuItem2.addActionListener(this);
        jMenu.add(jMenuItem1);
        jMenu.add(jMenuItem2);
        addExtraMenus(jMenu);              // 子类追加项（主页：壁纸）

        aboutmenu = new JMenu("关于我们");
        aboutItem = new JMenuItem("制作团队");
        aboutItem.addActionListener(this);
        aboutmenu.add(aboutItem);

        jMenuBar.add(jMenu);
        jMenuBar.add(aboutmenu);
        UiKit.styleMenuBar(jMenuBar);      // 字体、底色、分割线统一由 UiKit 出
        setJMenuBar(jMenuBar);
    }

    /**
     * 事件总闸：先看是不是公共菜单，是就由基类处理；不是再交给子类的 onAction。
     * 声明成 final，是为了保证“退出/重新登录/关于”永远只有一份实现，
     * 子类想加自己的事件逻辑，只能重写 onAction。
     */
    @Override
    public final void actionPerformed(ActionEvent e) {
        Object src = e.getSource();

        if (src == jMenuItem1) {
            onExit();
        } else if (src == jMenuItem2) {
            relogin();
        } else if (src == aboutItem) {
            showAbout();
        } else {
            onAction(e);       // 子类自己的按钮
        }
    }

    /** 菜单“退出”：结束整个程序 */
    protected void onExit() {
        System.exit(0);
    }

    /**
     * 菜单“重新登录”：关掉当前窗口，重新开登录页。
     * 子类一般不需要改；如果某个页面想改成回主页，覆写这个方法即可。
     */
    protected void relogin() {
        // 用 switchTo 而不是直接 dispose()：避免 dispose 触发 onWindowClosed，
        // 在拼写页/错题页上又额外开一个主页窗口。
        switchTo(() -> new LoginJFrame(600, 450));
    }

    /** 菜单“关于我们 → 制作团队”：统一弹团队信息 */
    protected void showAbout() {
        JOptionPane.showMessageDialog(this, TEAM_INFO, TEAM_TITLE, JOptionPane.INFORMATION_MESSAGE);
    }

    /* ================= 公共自绘组件 ================= */

    /**
     * 圆角面板：画一层圆角填充 + 可选 1px 描边，用作“浮在背景上的白卡片”。
     * 原来 WordJFrame、ReviewJFrame 各写了一份，现在统一在这里。
     */
    protected static class CardPanel extends JPanel {
        private final int arc;      // 圆角弧度
        private final Color fill;   // 填充色
        private final Color line;   // 描边色，null 表示不描边

        protected CardPanel(int arc, Color fill, Color line) {
            this.arc = arc;
            this.fill = fill;
            this.line = line;
            setOpaque(false);       // 背景自己画，必须关掉 opaque，否则会先铺一层不透明灰底
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            if (line != null) {
                g2.setColor(line);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }
            g2.dispose();
            super.paintComponent(g);   // 再让子组件/文字正常画
        }
    }

    /**
     * 次要按钮：“← 返回”“清空列表”这类。白底 + 细描边 + 彩字，悬停只加深底色和描边，
     * 与主按钮 PrimaryButton 形成主次对比。
     * danger=true 换成红色系（删除类操作）。
     */
    protected static class GhostButton extends JButton {
        private static final Color DANGER_TEXT = new Color(0xC0392B);

        private final Color baseText;
        private final Color baseLine;
        private final Color hoverFill;

        protected GhostButton(String text) {
            this(text, false);
        }

        protected GhostButton(String text, boolean danger) {
            super(text);
            this.baseText = danger ? DANGER_TEXT : UiKit.PRIMARY;
            this.baseLine = danger ? new Color(0xF0C8C2) : new Color(0xC9DEF7);
            this.hoverFill = danger ? new Color(0xFDF2F0) : new Color(0xEAF2FE);

            setFont(new Font(FONT_FAMILY, Font.PLAIN, 14));
            setForeground(baseText);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 16));
            setPreferredSize(new Dimension(104, 42));
            setMaximumSize(new Dimension(104, 42));

            // 置灰时文字变浅色：不能在 paintComponent 里 setForeground，
            // 那会触发属性变更 → 重绘 → 又改颜色，形成无限重绘
            addPropertyChangeListener("enabled", evt ->
                    setForeground(isEnabled() ? baseText : new Color(0xA8B4C0)));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color fill;
            Color line;
            if (!isEnabled()) {                                 // 置灰：浅底浅边
                fill = new Color(0xF6F8FB);
                line = UiKit.LINE;
            } else if (getModel().isRollover()) {               // 悬停：底色/描边加深
                fill = hoverFill;
                line = baseText;
            } else {                                            // 常态
                fill = Color.WHITE;
                line = baseLine;
            }

            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g2.setColor(line);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /* ================= 公共布局工具 ================= */

    /**
     * 背景图 + 居中卡片：图片铺满窗口，卡片用 GridBagLayout 放到正中间。
     * 图片找不到时退化成纯色底（并打一行日志），不会白屏。
     *
     * @param imagePath 相对项目根的图片路径，例如 "Images/bg_word_dark.png"
     * @param fallback  图片缺失时的底色
     * @param card      要居中的卡片
     * @return 可直接 setContentPane(...) 的面板
     */
    protected static JPanel backgroundWithCard(String imagePath, Color fallback, JComponent card) {
        final Image bgImage = loadImage(imagePath);

        // 只负责“把卡片放正中”的透明容器
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setOpaque(false);
        outer.add(card);

        JPanel bgPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                if (bgImage != null) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g2.drawImage(bgImage, 0, 0, getWidth(), getHeight(), this);   // 等比拉伸铺满
                    g2.dispose();
                } else {
                    g.setColor(fallback);
                    g.fillRect(0, 0, getWidth(), getHeight());
                }
            }
        };
        bgPanel.add(outer, BorderLayout.CENTER);
        return bgPanel;
    }

    /** 读图片：读不到返回 null（不抛异常打断界面） */
    private static Image loadImage(String imagePath) {
        File f = new File(imagePath);
        if (!f.exists()) {
            System.err.println("[BaseJFrame] 背景图不存在，改用纯色底: " + f.getAbsolutePath());
            return null;
        }
        try {
            return ImageIO.read(f);
        } catch (Exception e) {
            System.err.println("[BaseJFrame] 背景图读取失败，改用纯色底: " + f.getAbsolutePath());
            return null;
        }
    }
}
