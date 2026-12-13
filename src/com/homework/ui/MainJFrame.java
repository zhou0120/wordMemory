package com.homework.ui;
import javax.swing.*;
import javax.swing.JFrame;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.FontMetrics;
import java.awt.Image;
import java.awt.AlphaComposite;
import javax.imageio.ImageIO;
import com.homework.Service.FileLoadService;
import com.homework.domain.Word;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
public class MainJFrame extends BaseJFrame {

    /**
     * 词库统一存放目录。
     * 之前导入时复制到 data/，而列表扫描和加载都用 data/repositories/，
     * 路径不一致导致“导入成功但列表里看不到、点开始提示词库为空”，
     * 现在三处统一走这个常量。
     */
    static final String LIBRARY_DIR = "data/repositories";

    // 菜单栏的公共字段（jMenuBar / jMenu / aboutmenu / jMenuItem1 / jMenuItem2 / aboutItem）由 BaseJFrame 提供
    JMenu jMenu_background;   // 主页独有的“壁纸”子菜单
    JMenuItem Item1;
    JMenuItem Item2;
    JMenuItem Item3;
    JMenuItem itemReset;      // “恢复默认（无壁纸）”


    JPanel mainPanel;
    JPanel topPanel;
    JPanel centerPanel;
    JPanel bottomPanel;


    JLabel brandLabel;
    JLabel userNameLabel;
    JLabel surnameBadge;
    // 顶部右上角：今日目标（50/100/150，双击可自定义数量）
    JLabel goalLabel;
    GoalSelector goalSelector;
    // 今日目标总量（进度条的 y），默认 50；static 让返回主页时值不丢
    static int dailyGoal = 50;
    // 今日已背诵数量（进度条的 x），static 跨主页重建保留
    static int todayDone = 0;
    // 中部按钮和今日单词
    JButton centerButton;
    // 中部：词库多选下拉（放在“开始背诵”左边）
    LibrarySelector librarySelector;
    // 中部最左：今日单词 + 进度条（x/y）
    TodayProgress todayProgress;
    // 底部：导入卡片
    ImportCard importCard;
    ReviewCard reviewCard;

    JLabel centerLabel;
    // 当前登录用户名：打开拼写页时带过去，拼写页点“返回”才能回到同一个用户的主页面
    String userName = "";

    // 壁纸：null 表示用浅色纯色主题；static 让从拼写页返回、主页面重建后选择仍保留
    static Image wallpaperImage = null;
    // 说明：原来这里还有 WALLPAPER_ALPHA = 0.18f，自从壁纸改成不透明绘制后就没有任何地方用它了，
    // 留着只会让人误以为还在做半透明，已删除。

    public MainJFrame(){}
    public MainJFrame(int width,int height, String username){
        this.userName = (username == null) ? "" : username.trim();  // 先记用户名，initContent() 里要用
        initBaseFrame(width, height, "单词背诵APP");                 // 窗口属性 + 菜单栏 + 内容 + 居中显示，交给基类
    }

    /** 主页内容（原来的 init_Mainpage） */
    @Override
    protected void initContent(){
        init_Mainpage(userName);
    }

    /**
     * 主页独有的菜单项：在“菜单”里追加“壁纸 → blue / brown / pink”。
     * 基类会把这一项插在“重新登录”之后。
     */
    @Override
    protected void addExtraMenus(JMenu menu){
        jMenu_background = new JMenu("壁纸");
        Item1 = new JMenuItem("星空(xingkong)");
        Item2 = new JMenuItem("森林(senlin)");
        Item3 = new JMenuItem("猫咪(maomi)");
        itemReset = new JMenuItem("恢复默认（无壁纸）");   // 选了壁纸之后能退回纯色主题，原来是回不去的
        JMenuItem itemCustom = new JMenuItem("导入本地壁纸…");
        Item1.addActionListener(this);
        Item2.addActionListener(this);
        Item3.addActionListener(this);
        itemReset.addActionListener(this);
        itemCustom.addActionListener(this);
        jMenu_background.add(Item1);
        jMenu_background.add(Item2);
        jMenu_background.add(Item3);
        jMenu_background.add(itemReset);
        jMenu_background.addSeparator(); // 加一条分割线，区分自带壁纸和自定义壁纸
        jMenu_background.add(itemCustom);
        menu.add(jMenu_background);
    }
    public void init_Mainpage(String name){       // 传入用户名
        /*
         * 上一版“给面板 setBounds 后靠 GridBagLayout 分配比例”的问题：
         * 窗体是 null 布局，根容器虽然被设置了 bounds，但没有任何东西触发它去 validate/doLayout，
         * 于是 GridBagLayout 从没执行过，三个子面板一直是 0×0，界面上就是一片空白灰底。
         *
         * 这一版的做法（可验证、比例精确）：
         * 1. 内容区改成 BorderLayout，根容器 mainPanel 放到 CENTER，
         *    这样 mainPanel 会自动铺满整个内容区，缩放窗体也跟着变，不用手工算 bounds。
         * 2. mainPanel 用 null 布局，自己在 layoutMainPage() 里按“总高 / 7”精确切成 1:1:5。
         * 3. 监听 mainPanel 的尺寸变化，每次窗口大小改变都重新切一次，比例始终是 1/7、1/7、5/7。
         * 4. 三个区域内部仍是 null 布局，后续直接 setBounds 往里放按钮、标签、图片即可。
         */
        this.userName = (name == null) ? "" : name.trim();   // 记住用户名，供“开始背诵”页返回时使用
        // 根容器：自己切分；背景（三段底色 + 可选壁纸）由它统一绘制，保证壁纸在整个窗口连续
        mainPanel = new JPanel(null){
            @Override protected void paintComponent(Graphics g){
                super.paintComponent(g);
                paintMainBackground(g, getWidth(), getHeight());
            }
        };

        topPanel = new JPanel(null);            // 上部 1/7
        centerPanel = new JPanel(null);         // 中部 1/7
        bottomPanel = new JPanel(null);         // 下部 5/7

        // 三个区域改为透明，让 mainPanel 画的三段底色/壁纸透出来；底色现在由 mainPanel 统一画
        topPanel.setOpaque(false);
        centerPanel.setOpaque(false);
        bottomPanel.setOpaque(false);

        mainPanel.add(topPanel);
        mainPanel.add(centerPanel);
        mainPanel.add(bottomPanel);

        // 关键：把内容区布局换成 BorderLayout，让 mainPanel 自动铺满内容区
        this.getContentPane().setLayout(new BorderLayout());
        this.getContentPane().add(mainPanel, BorderLayout.CENTER);

        // 窗体首次显示、后续缩放时都会触发 mainPanel 尺寸变化 → 重新按 7 份切分
        mainPanel.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                layoutMainPage();
            }
        });
        // ===== 顶部栏：左侧“单词背诵APP”，右侧“姓(圆角框) + 用户名” =====
        // 具体坐标不在这里写死，统一交给 layoutHeader() 按面板实际宽高摆放
        initHeader(name);
        initcenter();
        initBottom();
    }

    /**
     * 创建顶部栏的三个组件（只建对象 + 设样式，位置交给 layoutHeader 计算）。
     * 这样拆开的好处：窗口缩放时只需要重新排版，不用重建组件。
     */
    private void initHeader(String name){
        String userName = (name == null) ? "" : name.trim();

        // 1) 左侧：应用名，同样放进圆角矩形里（极淡蓝底 + 细蓝边 + 蓝字）
        brandLabel = new RoundedBoxLabel("单词背诵APP",
                new Color(0xF1F8FF), 14, new Color(0x1A6FD4), new Color(0xC2DAF5));
        brandLabel.setFont(new Font("PingFang SC", Font.BOLD, 17));   // macOS 自带字体，Windows 会自动回退
        topPanel.add(brandLabel);

        // 2) 右侧：用户名
        userNameLabel = new JLabel(userName);
        userNameLabel.setFont(new Font("PingFang SC", Font.PLAIN, 14));
        userNameLabel.setForeground(new Color(0x3C4A5A));
        topPanel.add(userNameLabel);

        // 3) 用户名左侧：装“姓”的圆角矩形（浅蓝填充 + 蓝色字）
        String surname = "";
        if (!userName.isEmpty()) {
            surname = userName.substring(0, 1).toUpperCase();   // 中文取第一个字；英文用户名取首字母大写
        }
        surnameBadge = new RoundedBoxLabel(surname,
                new Color(0xDCEEFF), 12, new Color(0x1A6FD4), null);
        surnameBadge.setFont(new Font("PingFang SC", Font.BOLD, 14));
        topPanel.add(surnameBadge);

        // 今日目标：标签 + 数量选择器，放在姓氏框左边（右上角区域）
        goalLabel = new JLabel("今日目标");
        goalLabel.setFont(new Font("PingFang SC", Font.PLAIN, 13));
        goalLabel.setForeground(new Color(0x5A6B7C));
        topPanel.add(goalLabel);

        goalSelector = new GoalSelector(dailyGoal);
        topPanel.add(goalSelector);
    }
    private void initcenter(){
        // 优化点1：使用 UiKit 的主按钮替换原生按钮，更加圆润好看
        centerButton = new UiKit.PrimaryButton("开始背诵");
        centerButton.setPreferredSize(new Dimension(140, 38)); // 稍微加宽加高一点
        centerButton.addActionListener(this);
        centerPanel.add(centerButton);

        // 词库多选下拉，位置在“开始背诵”左边
        librarySelector = new LibrarySelector();
        centerPanel.add(librarySelector);
        refreshLibraryList();

        // 优化点2：把“今日单词”改成了更有陪伴感的引导语，并修改颜色
        centerLabel = new JLabel("选好词库，即刻开始");
        centerLabel.setFont(new Font("PingFang SC", Font.PLAIN, 14));
        centerLabel.setForeground(new Color(0x5A6B7C)); // 换成 UiKit.TEXT_LABEL 的颜色
        centerPanel.add(centerLabel);

        // 最左侧：今日单词 + 进度条
        todayProgress = new TodayProgress();
        centerPanel.add(todayProgress);
    }

    /** 扫描词库目录下的 .txt，刷新词库下拉的可选项；首次默认全选。 */
    private void refreshLibraryList(){
        List<String> names = new ArrayList<>();
        File[] files = new File(LIBRARY_DIR).listFiles((d, n) -> n.toLowerCase().endsWith(".txt"));
        if (files != null) {
            Arrays.sort(files, Comparator.comparing(File::getName));
            for (File f : files) {
                names.add(f.getName());
            }
        }
        librarySelector.setLibraries(names);
    }

    /**
     * 开始背诵：把勾选的词库逐个读出来合并，再进拼写页。
     * 一个都没勾就提示，避免进去以后是空列表。
     */
    private void startReciting(){
        List<String> names = librarySelector.getSelected();
        if (names.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请先选择至少一个词库。",
                    "还没有选择词库", JOptionPane.WARNING_MESSAGE);
            return;
        }
        FileLoadService fls = new FileLoadService();
        List<Word> words = new ArrayList<>();
        for (String name : names) {
            words.addAll(fls.loadWords(new File(LIBRARY_DIR, name).getPath()));
        }
        if (words.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "选中的词库里没有可用的单词。\n读取目录：" + new File(LIBRARY_DIR).getAbsolutePath(),
                    "词库为空", JOptionPane.WARNING_MESSAGE);
            return;
        }
        List<Word> finalWords = words;                 // lambda 里要用，先给个 final 引用
        switchTo(() -> new WordJFrame(1000, 700, userName, finalWords));
    }

    private void initBottom(){
        importCard = new ImportCard();
        reviewCard = new ReviewCard();
        bottomPanel.add(importCard);
        bottomPanel.add(reviewCard);
    }


    private void layoutCenter(){
        if (centerPanel == null || centerButton == null) return;
        int w = centerPanel.getWidth();
        int h = centerPanel.getHeight();
        if (w <= 0 || h <= 0) return;

        int btnW = 140, btnH = 38;
        int selW = 150, selH = 38;
        int gap  = 16;
        int margin = 22;          // 右边缘留白，和顶部栏保持一致

        // 标签宽度按文字实际宽度取，避免留大片空白
        int lblW = Math.max(centerLabel.getPreferredSize().width, 110);
        int lblH = 22;

        // 从右往左排：开始背诵(最右) → 词库下拉(其左) → 提示文字(再左)，三者间距保持 gap
        int btnX = w - margin - btnW;
        int selX = btnX - gap - selW;
        int lblX = selX - gap - lblW;
        if (lblX < margin) lblX = margin;   // 窗口太窄时不让文字顶出左边

        centerButton.setBounds(btnX, (h - btnH) / 2, btnW, btnH);
        librarySelector.setBounds(selX, (h - selH) / 2, selW, selH);
        centerLabel.setBounds(lblX, (h - lblH) / 2, lblW, lblH);

        // 最左：今日单词 + 进度条，与按钮同一水平线
        int tpW = 210, tpH = 38;
        todayProgress.setBounds(margin, (h - tpH) / 2, tpW, tpH);
    }

    private void layoutBottom(){
        if (bottomPanel == null || importCard == null || reviewCard == null) return;
        int w = bottomPanel.getWidth();
        int h = bottomPanel.getHeight();
        if (w <= 0 || h <= 0) return;

        // 两张卡片并排居中，中间留 24px 间距（原来是 ±50 的硬偏移，两卡会重叠 60px）
        int cardW = 176, cardH = 152;
        int gap = 24;
        int totalW = cardW * 2 + gap;
        int startX = (w - totalW) / 2;
        int startY = (h - cardH) / 2 - 10;                  // 稍微偏上一点，视觉重心更稳
        importCard.setBounds(startX, startY, cardW, cardH);
        reviewCard.setBounds(startX + cardW + gap, startY, cardW, cardH);
    }


    private void layoutHeader(){
        if (topPanel == null || brandLabel == null) return;
        int w = topPanel.getWidth();
        int h = topPanel.getHeight();
        if (w <= 0 || h <= 0) return;         // 面板还没布局好，等下一次 resize

        int margin = 22;          // 左右留白
        int badgeSize = 28;       // 姓氏圆角框的边长
        int brandHeight = 34;     // 品牌圆角框的高度
        int brandPadding = 14;    // 品牌文字与框左右边的最小间距
        int gap = 8;              // 圆角框与用户名的间距

        // 左侧品牌名：放进圆角框里，垂直居中，框宽 = 文字宽度 + 两侧内边距
        Dimension brandText = brandLabel.getPreferredSize();
        int brandX = margin - brandPadding;                                   // 让文字左边缘仍对齐 margin
        int brandY = (h - brandHeight) / 2;
        brandLabel.setBounds(brandX, brandY, brandText.width + brandPadding * 2, brandHeight);

        // 右侧用户名：右对齐到留白处，垂直居中
        Dimension nameSize = userNameLabel.getPreferredSize();
        int nameX = w - margin - nameSize.width;
        userNameLabel.setBounds(nameX, (h - nameSize.height) / 2, nameSize.width + 2, nameSize.height);

        // 从右往左依次摆放：用户名 → 姓氏框 → 今日目标选择器 → 今日目标标签
        int badgeX = nameX - gap - badgeSize;
        surnameBadge.setBounds(badgeX, (h - badgeSize) / 2, badgeSize, badgeSize);

        int selW = 92, selH = 28;
        int goalGap = 16;          // 选择器与姓氏框之间的间距
        int labelGap = 8;          // 标签与选择器之间的间距
        int selX = badgeX - goalGap - selW;
        Dimension goalLblSize = goalLabel.getPreferredSize();
        int lblX = selX - labelGap - goalLblSize.width;
        if (lblX < margin) lblX = margin;      // 窗口太窄时不让标签顶出左边
        goalSelector.setBounds(selX, (h - selH) / 2, selW, selH);
        goalLabel.setBounds(lblX, (h - goalLblSize.height) / 2, goalLblSize.width + 2, goalLblSize.height);
    }

    /**
     * 圆角矩形标签：先画一层浅色圆角底（可选细边框），再让 JLabel 正常画文字。
     * 品牌名和姓氏都用它，只是填充色、弧度和是否描边不同。
     */
    private static class RoundedBoxLabel extends JLabel {
        private final Color fillColor;      // 圆角底的填充色
        private final Color borderColor;    // 边框色，null 表示不描边
        private final int arc;              // 圆角弧度，越大越圆

        RoundedBoxLabel(String text, Color fillColor, int arc, Color textColor, Color borderColor) {
            super(text, SwingConstants.CENTER);   // 文字居中
            this.fillColor = fillColor;
            this.borderColor = borderColor;
            this.arc = arc;
            setForeground(textColor);
            setOpaque(false);                      // 自己画背景，必须关掉 opaque，否则会画成方角
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); // 抗锯齿，圆角才不毛糙

            // 先填圆角底
            g2.setColor(fillColor);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);

            // 需要的话再描一圈 1px 圆角边（注意内缩 0.5px，避免线被裁掉一半）
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }
            g2.dispose();
            super.paintComponent(g);               // 再画文字
        }
    }
    private void layoutMainPage(){
        if (mainPanel == null) return;
        int w = mainPanel.getWidth();
        int h = mainPanel.getHeight();
        if (w <= 0 || h <= 0) return;          // 还没完成布局时直接跳过，等下一次 resize

        int unit = h / 7;                      // 一份的高度 ≈ 总高的 1/7
        topPanel.setBounds(0, 0, w, unit);                       // 上：1/7
        centerPanel.setBounds(0, unit, w, unit);                 // 中：1/7
        bottomPanel.setBounds(0, unit * 2, w, h - unit * 2);     // 下：剩下全部(≈5/7)

        layoutHeader();                        // 三块区域尺寸定了，再排顶部栏的左右元素
        layoutCenter();                        // 中部按钮/文字同样按面板尺寸摆放
        layoutBottom();                        // 底部导入词库按钮
    }
    /** 只处理主页自己的组件；退出/重新登录/关于我们已由 BaseJFrame 接管 */
    @Override
    protected void onAction(ActionEvent e) {
        Object obj = e.getSource();
        if (obj == centerButton) {
            startReciting();
        } else if (obj == Item1) {
            setWallpaper("xingkong");
        } else if (obj == Item2) {
            setWallpaper("senlin");
        } else if (obj == Item3) {
            setWallpaper("maomi");
        } else if (obj == itemReset) {
            resetWallpaper();
        } else if (obj instanceof JMenuItem && ((JMenuItem) obj).getText().equals("导入本地壁纸…")) {
            chooseLocalWallpaper();
        }
    }

    /** 画主界面背景：顶部/中部保留纯色，只有底部（开始背诵下方）铺壁纸；没有壁纸时整页都是三段纯色。 */
    private void paintMainBackground(Graphics g, int w, int h){
        // 用 create() 拿一份副本：这里改了颜色/裁剪区域，不会污染调用方传进来的 Graphics
        Graphics2D g2 = (Graphics2D) g.create();
        int unit = h / 7;

        // 1. 先画三段式纯色底色（保持层次感）
        g2.setColor(new Color(0xFFFFFF));           // 上：纯白
        g2.fillRect(0, 0, w, unit);
        g2.setColor(new Color(0xF5FAFE));           // 中：极淡蓝白
        g2.fillRect(0, unit, w, unit);
        g2.setColor(new Color(0xE6F1FB));           // 下：淡蓝
        g2.fillRect(0, unit * 2, w, h - unit * 2);

        // 2. 如果选择了壁纸，只在“开始背诵”下方（即下半部分）绘制壁纸
        if (wallpaperImage != null) {
            // 坐标 x=0, y=unit*2 (从2/7处开始), 宽度w, 高度(h - unit*2)
            drawWallpaperInArea(g2, 0, unit * 2, w, h - unit * 2);
        }
        g2.dispose();
    }
        /** 弹出文件选择框，让用户选择本地图片作为壁纸 */
        private void chooseLocalWallpaper() {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("选择你的壁纸图片");

            // 限制只能选图片文件
            chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                    "图片文件 (*.jpg, *.jpeg, *.png)", "jpg", "jpeg", "png"));

            int result = chooser.showOpenDialog(this);
            if (result == JFileChooser.APPROVE_OPTION) {
                File selectedFile = chooser.getSelectedFile();
                try {
                    // 读取用户选的图片
                    Image img = ImageIO.read(selectedFile);
                    if (img != null) {
                        wallpaperImage = img; // 替换全局壁纸变量
                        if (mainPanel != null) {
                            mainPanel.repaint(); // 触发重绘，展示新壁纸
                        }
                    } else {
                        JOptionPane.showMessageDialog(this, "无法解析该图片，请换一张试试。",
                                "图片无效", JOptionPane.WARNING_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "读取图片失败：" + ex.getMessage(),
                            "错误", JOptionPane.ERROR_MESSAGE);
                }
            }
        }

    /** 在给定区域绘制当前壁纸。去掉了原来 0.18 的透明度，完全显示图片。 */
    static void drawWallpaper(Graphics2D g2, int w, int h){
        if (wallpaperImage == null) return;
        int iw = wallpaperImage.getWidth(null);
        int ih = wallpaperImage.getHeight(null);
        if (iw <= 0 || ih <= 0) return;

        Graphics2D g2c = (Graphics2D) g2.create();
        // 删除了 AlphaComposite 设置透明度的代码，现在是不透明的

        if (iw < w && ih < h) {
            // 如果图片比窗口小，就平铺
            for (int x = 0; x < w; x += iw) {
                for (int y = 0; y < h; y += ih) {
                    g2c.drawImage(wallpaperImage, x, y, null);
                }
            }
        } else {
            // 如果图片比窗口大，等比缩放并居中铺满
            double scale = Math.max(w / (double) iw, h / (double) ih);
            int dw = (int) Math.ceil(iw * scale);
            int dh = (int) Math.ceil(ih * scale);
            g2c.drawImage(wallpaperImage, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
        }
        g2c.dispose();
    }
    /** 在指定的矩形区域内绘制壁纸（带裁剪限制，防止画到上半部分去）。 */
    static void drawWallpaperInArea(Graphics2D g2, int x, int y, int w, int h){
        if (wallpaperImage == null) return;
        int iw = wallpaperImage.getWidth(null);
        int ih = wallpaperImage.getHeight(null);
        if (iw <= 0 || ih <= 0) return;

        Graphics2D g2c = (Graphics2D) g2.create();

        // 关键：设置裁剪区域，只在指定的范围内画图
        g2c.setClip(x, y, w, h);

        if (iw < w && ih < h) {
            // 如果图片比窗口小，就平铺
            for (int cx = x; cx < x + w; cx += iw) {
                for (int cy = y; cy < y + h; cy += ih) {
                    g2c.drawImage(wallpaperImage, cx, cy, null);
                }
            }
        } else {
            // 如果图片比窗口大，等比缩放并居中铺满这个特定区域
            double scale = Math.max(w / (double) iw, h / (double) ih);
            int dw = (int) Math.ceil(iw * scale);
            int dh = (int) Math.ceil(ih * scale);
            g2c.drawImage(wallpaperImage, x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, null);
        }
        g2c.dispose();
    }

    /** 切换壁纸：xingkong = 星空、senlin = 森林、maomi = 猫咪，图片在 data/wallpapers/ 下。 */
    private void setWallpaper(String name){
        Image img = loadWallpaper(name);
        if (img == null) {
            JOptionPane.showMessageDialog(this,
                    "还没有找到 " + name + " 壁纸图片。\n请把图片放到：data/wallpapers/" + name + ".png（或 .jpg）",
                    "缺少壁纸图片", JOptionPane.INFORMATION_MESSAGE);
            return;   // 没图片就不改变当前壁纸
        }
        wallpaperImage = img;   // 换成新壁纸并立即重绘下半部分
        if (mainPanel != null) {
            mainPanel.repaint();
        }
    }

    /** 恢复默认：把壁纸清空，回到三段纯色主题（原来没有这个入口，选了壁纸就退不回去）。 */
    private void resetWallpaper(){
        wallpaperImage = null;
        if (mainPanel != null) {
            mainPanel.repaint();
        }
    }

    /** 从 data/wallpapers/ 目录取 name.png/.jpg/.jpeg，找不到返回 null。 */
    private Image loadWallpaper(String name){
        String[] exts = {".png", ".jpg", ".jpeg"};
        for (String ext : exts) {
            File f = new File("data/wallpapers", name + ext);
            if (f.exists()) {
                try {
                    return ImageIO.read(f);
                } catch (Exception e) {
                    return null;
                }
            }
        }
        return null;
    }

    /**
     * 选择词库文件 → 校验 → 进入拼写页。
     * 底部卡片点击和菜单都走这一份逻辑，不重复写。
     */
    private void doImportWords() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("选择你的词库文件");
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        chooser.setFileFilter(new javax.swing.filechooser.FileFilter() {
            public boolean accept(java.io.File f) {
                return f.isDirectory() || f.getName().toLowerCase().endsWith(".txt");
            }
            public String getDescription() { return "词库文件 (*.txt)"; }
        });
        int result = chooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }
        String path = chooser.getSelectedFile().getAbsolutePath();
        FileLoadService fls = new FileLoadService();
        if (fls.isValidWordFile(path)) {
            int count = fls.loadWords(path).size();

            // 复制到词库目录，成为下拉列表里的一个可选词库（下次进来还在）
            File src = chooser.getSelectedFile();
            File dir = new File(LIBRARY_DIR);
            if (!dir.exists() && !dir.mkdirs()) {                 // 目录不存在时先建出来，否则复制会失败
                JOptionPane.showMessageDialog(this, "创建词库目录失败：" + dir.getAbsolutePath(),
                        "导入失败", JOptionPane.ERROR_MESSAGE);
                return;
            }
            File dest = new File(dir, src.getName());
            try {
                if (!src.getCanonicalPath().equals(dest.getCanonicalPath())) {
                    java.nio.file.Files.copy(src.toPath(), dest.toPath(),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (java.io.IOException ex) {
                JOptionPane.showMessageDialog(this, "文件复制到词库目录失败：" + ex.getMessage(),
                        "导入失败", JOptionPane.ERROR_MESSAGE);
                return;
            }
            refreshLibraryList();
            librarySelector.selectOnly(dest.getName());   // 导入完默认只背这一个

            JOptionPane.showMessageDialog(this,
                    "导入成功！共 " + count + " 个单词，已加入词库列表。\n点击“开始背诵”即可开始。",
                    "导入成功", JOptionPane.INFORMATION_MESSAGE);
            // 不再自动开始背诵，停留在主界面，由用户自己点“开始背诵”
        } else {
            JOptionPane.showMessageDialog(this,
                    "文件格式不对，或者文件是空的。\n每行应按：中文释义,音标,英文单词 的格式提供。",
                    "导入失败", JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * 词库多选下拉：外观是一个圆角胶囊（当前选择摘要 + 右侧三角），
     * 点开弹出带勾选框的菜单，可以一次勾多个词库。
     */
    private class LibrarySelector extends JComponent {
        private final List<String> libraries = new ArrayList<>();
        private final Set<String> selected = new LinkedHashSet<>();
        private boolean hover;

        LibrarySelector() {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true;  repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) { showMenu(); }
            });
        }

        /** 刷新可选项：已选中的如果还存在就保留；一个都没选时默认全选。 */
        void setLibraries(List<String> names) {
            libraries.clear();
            libraries.addAll(names);
            selected.retainAll(names);
            if (selected.isEmpty()) {
                selected.addAll(names);
            }
            repaint();
        }

        /** 只选某一个（导入完成后用，避免把旧词库一起背）。 */
        void selectOnly(String name) {
            selected.clear();
            if (libraries.contains(name)) {
                selected.add(name);
            }
            repaint();
        }

        List<String> getSelected() {
            return new ArrayList<>(selected);
        }

        private String summary() {
            if (libraries.isEmpty()) return "选择词库";
            if (selected.isEmpty()) return "未选择词库";
            if (selected.size() == libraries.size()) return "全部词库";
            if (selected.size() == 1) return selected.iterator().next().replaceAll("\\.txt$", "");
            return "已选 " + selected.size() + " 个词库";
        }

        private void showMenu() {
            if (libraries.isEmpty()) {
                JOptionPane.showMessageDialog(MainJFrame.this,
                        "还没有词库，先点下面的“导入词库”添加一个吧。",
                        "暂无词库", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            JPopupMenu menu = new JPopupMenu();
            menu.setBorder(BorderFactory.createLineBorder(new Color(0xD8E5F3)));
            menu.setLayout(new BorderLayout());

            // 用普通 JCheckBox 而不是 JCheckBoxMenuItem：菜单项点一下会关闭弹窗，
            // 普通复选框中途不关闭，才能连续勾选多个词库。
            JPanel box = new JPanel();
            box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
            box.setBackground(Color.WHITE);
            box.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 16));

            for (String name : libraries) {
                JCheckBox cb = new JCheckBox(name, selected.contains(name));
                cb.setFont(new Font("PingFang SC", Font.PLAIN, 13));
                cb.setOpaque(false);
                cb.setFocusPainted(false);
                cb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                cb.addActionListener(e -> {
                    if (cb.isSelected()) {
                        selected.add(name);
                    } else {
                        selected.remove(name);
                    }
                    repaint();   // 选择变了，胶囊上的摘要文字要跟着更新
                });
                box.add(cb);
            }
            menu.add(box);
            menu.show(this, 0, getHeight() + 4);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int w = getWidth();
            int h = getHeight();

            g2.setColor(hover ? new Color(0xF7FBFF) : Color.WHITE);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 12, 12);
            g2.setColor(hover ? UiKit.PRIMARY : new Color(0xD8E5F3));
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, 12, 12);

            // 摘要文字：过长时截断，避免压到右侧三角
            g2.setFont(new Font("PingFang SC", Font.PLAIN, 13));
            g2.setColor(new Color(0x3C4A5A));
            FontMetrics fm = g2.getFontMetrics();
            int maxTextW = w - 14 - 16;
            String text = summary();
            if (fm.stringWidth(text) > maxTextW) {
                while (text.length() > 1 && fm.stringWidth(text + "…") > maxTextW) {
                    text = text.substring(0, text.length() - 1);
                }
                text = text + "…";
            }
            g2.drawString(text, 12, (h - fm.getHeight()) / 2 + fm.getAscent());

            // 右侧下拉三角
            int cx = w - 16;
            int cy = h / 2;
            int[] xs = {cx - 4, cx + 4, cx};
            int[] ys = {cy - 2, cy - 2, cy + 3};
            g2.setColor(new Color(0x8FA3B8));
            g2.fillPolygon(xs, ys, 3);

            g2.dispose();
        }
    }

    /**
     * 今日目标数量选择器：圆角胶囊显示当前数字（如“100 个”）。
     * 单击弹出 50 / 100 / 150 快捷菜单；双击弹出自定义输入框。
     * 用一个 250ms 的 Timer 区分单击和双击，避免双击时先闪出快捷菜单。
     */
    private class GoalSelector extends JComponent {
        private int value;
        private boolean hover;
        private Timer clickTimer;

        GoalSelector(int initial) {
            this.value = initial;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true;  repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() >= 2) {
                        if (clickTimer != null) { clickTimer.stop(); clickTimer = null; }
                        showCustomInput();
                    } else if (e.getClickCount() == 1) {
                        if (clickTimer != null) clickTimer.stop();
                        clickTimer = new Timer(250, ev -> {
                            showMenu();
                            clickTimer = null;
                        });
                        clickTimer.setRepeats(false);
                        clickTimer.start();
                    }
                }
            });
        }

        int getValue() { return value; }

        private void setValue(int v) {
            this.value = v;
            MainJFrame.dailyGoal = v;
            if (todayProgress != null) {
                todayProgress.repaint();   // y 变了，进度条跟着刷新
            }
            repaint();
        }

        private void showMenu() {
            JPopupMenu menu = new JPopupMenu();
            menu.setBorder(BorderFactory.createLineBorder(new Color(0xD8E5F3)));
            for (int opt : new int[]{50, 100, 150}) {
                JMenuItem item = new JMenuItem(opt + " 个");
                item.setFont(new Font("PingFang SC", Font.PLAIN, 13));
                item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                if (opt == value) item.setForeground(UiKit.PRIMARY);
                item.addActionListener(ev -> setValue(opt));
                menu.add(item);
            }
            menu.addSeparator();
            JMenuItem custom = new JMenuItem("自定义…");
            custom.setFont(new Font("PingFang SC", Font.PLAIN, 13));
            custom.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            custom.addActionListener(ev -> showCustomInput());
            menu.add(custom);
            menu.show(this, 0, getHeight() + 4);
        }

        private void showCustomInput() {
            String input = JOptionPane.showInputDialog(MainJFrame.this,
                    "输入今日要背诵的单词数量：", value);
            if (input == null) {
                return;
            }
            try {
                int v = Integer.parseInt(input.trim());
                if (v <= 0) {
                    JOptionPane.showMessageDialog(MainJFrame.this,
                            "数量必须是正整数。", "输入无效", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                setValue(v);
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(MainJFrame.this,
                        "请输入有效的数字。", "输入无效", JOptionPane.WARNING_MESSAGE);
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int w = getWidth();
            int h = getHeight();

            g2.setColor(hover ? new Color(0xF7FBFF) : Color.WHITE);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 12, 12);
            g2.setColor(hover ? UiKit.PRIMARY : new Color(0xD8E5F3));
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, 12, 12);

            String text = value + " 个";
            g2.setFont(new Font("PingFang SC", Font.PLAIN, 13));
            g2.setColor(new Color(0x3C4A5A));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, 12, (h - fm.getHeight()) / 2 + fm.getAscent());

            // 右侧下拉三角
            int cx = w - 16;
            int cy = h / 2;
            int[] xs = {cx - 4, cx + 4, cx};
            int[] ys = {cy - 2, cy - 2, cy + 3};
            g2.setColor(new Color(0x8FA3B8));
            g2.fillPolygon(xs, ys, 3);

            g2.dispose();
        }
    }

    /**
     * 中部最左的“今日单词”进度组件：一行显示 今日单词 [进度条] x/y。
     * x = 今日已背（MainJFrame.todayDone），y = 今日目标（MainJFrame.dailyGoal）。
     * 直接读两个 static 字段，外部改完值调用 repaint() 即可。
     */
    private class TodayProgress extends JComponent {
        TodayProgress() {
            setPreferredSize(new Dimension(210, 38));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int w = getWidth();
            int h = getHeight();
            int x = MainJFrame.todayDone;
            int y = MainJFrame.dailyGoal;

            // 左侧“今日单词”
            g2.setFont(new Font("PingFang SC", Font.PLAIN, 14));
            FontMetrics fmCap = g2.getFontMetrics();
            String caption = "今日单词";
            g2.setColor(new Color(0x3C4A5A));
            g2.drawString(caption, 0, (h - fmCap.getHeight()) / 2 + fmCap.getAscent());
            int capW = fmCap.stringWidth(caption);

            // 右侧“x/y”
            String ratio = x + "/" + y;
            g2.setFont(new Font("PingFang SC", Font.BOLD, 13));
            FontMetrics fmRatio = g2.getFontMetrics();
            int ratioW = fmRatio.stringWidth(ratio);
            int ratioX = w - ratioW;
            g2.setColor(new Color(0x3C4A5A));
            g2.drawString(ratio, ratioX, (h - fmRatio.getHeight()) / 2 + fmRatio.getAscent());

            // 中间进度条轨道
            int trackX = capW + 10;
            int trackW = Math.max(20, ratioX - 10 - trackX);
            int trackH = 8;
            int trackY = (h - trackH) / 2;
            g2.setColor(new Color(0xE4ECF4));
            g2.fillRoundRect(trackX, trackY, trackW, trackH, trackH, trackH);

            float p = (y <= 0) ? 0f : Math.min(1f, x / (float) y);
            int fillW = Math.round(trackW * p);
            if (fillW > 0) {
                g2.setColor(UiKit.PRIMARY);
                g2.fillRoundRect(trackX, trackY, fillW, trackH, trackH, trackH);
            }

            g2.dispose();
        }
    }

    /**
     * 底部功能卡片：圆角白底 + 浅蓝图标底 + 环形箭头图标 + 文字。
     * 悬停时描边变主色、底色微微泛蓝，做出可点击的反馈；图标全部用 Graphics2D 画，不依赖图片文件。
     */
    private class ReviewCard extends JComponent {//错题复习卡片
        private boolean hover;

        ReviewCard() {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true;  repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) {
                    switchTo(() -> new ReviewJFrame(800, 600, userName));
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int w = getWidth();
            paintCardFrame(g2, this, hover);          // 统一的圆角白底 + 细边
            int iconY = paintCardIconBase(g2, this, hover);   // 统一的浅蓝图标底盘

            // 复习图标：环形箭头（表示“回头再来一遍”）
            int cx = w / 2;
            int cy = iconY + 27;
            int r = 14;
            g2.setColor(UiKit.PRIMARY);
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawArc(cx - r, cy - r, 2 * r, 2 * r, 40, 280);      // 从 40° 逆时针画 280°，右上留出口子

            // 箭头画在圆弧终点：顶点在终点，两条线往后张开成 V
            double endRad = Math.toRadians(40 + 280);
            double px = cx + r * Math.cos(endRad);
            double py = cy - r * Math.sin(endRad);
            double tx = -Math.sin(endRad);                       // 切线方向（屏幕坐标，y 向下）
            double ty = -Math.cos(endRad);
            double perpX = -ty, perpY = tx;                      // 切线法向，用来把 V 张开
            double len = 8;
            g2.drawLine((int) px, (int) py,
                    (int) (px - tx * len + perpX * len * 0.6),
                    (int) (py - ty * len + perpY * len * 0.6));
            g2.drawLine((int) px, (int) py,
                    (int) (px - tx * len - perpX * len * 0.6),
                    (int) (py - ty * len - perpY * len * 0.6));

            paintCardText(g2, this, hover, "错题复习", "把做错的词再过一遍");
            g2.dispose();
        }
    }

    /* ================= 底部卡片的公共绘制 ================= */

    /** 卡片外框：白底圆角 + 细边，悬停时底色泛蓝、描边变主色。 */
    private static void paintCardFrame(Graphics2D g2, JComponent c, boolean hover) {
        int w = c.getWidth();
        int h = c.getHeight();
        g2.setColor(hover ? new Color(0xFBFDFF) : Color.WHITE);
        g2.fillRoundRect(0, 0, w - 1, h - 1, 20, 20);
        g2.setColor(hover ? UiKit.PRIMARY : new Color(0xD8E5F3));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(0, 0, w - 1, h - 1, 20, 20);
    }

    /** 图标底盘：浅蓝圆角方块，返回图标的顶边 y，方便各卡片在里面画自己的图标。 */
    private static int paintCardIconBase(Graphics2D g2, JComponent c, boolean hover) {
        int iconSize = 54;
        int iconX = (c.getWidth() - iconSize) / 2;
        int iconY = 24;
        g2.setColor(hover ? new Color(0xD6E9FF) : new Color(0xEAF3FE));
        g2.fillRoundRect(iconX, iconY, iconSize, iconSize, 16, 16);
        return iconY;
    }

    /** 卡片文字：主标题（深色/悬停变蓝）+ 一行灰色小字说明，整体水平居中。 */
    private static void paintCardText(Graphics2D g2, JComponent c, boolean hover, String title, String sub) {
        int w = c.getWidth();
        int h = c.getHeight();

        g2.setFont(new Font("PingFang SC", Font.BOLD, 14));
        g2.setColor(hover ? UiKit.PRIMARY : new Color(0x1B2733));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(title, (w - fm.stringWidth(title)) / 2, h - 34);

        g2.setFont(new Font("PingFang SC", Font.PLAIN, 11));
        g2.setColor(new Color(0x8A98A8));
        fm = g2.getFontMetrics();
        g2.drawString(sub, (w - fm.stringWidth(sub)) / 2, h - 15);
    }
    private class ImportCard extends JComponent {
        private boolean hover;

        ImportCard() {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true;  repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) { doImportWords(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int w = getWidth();
            paintCardFrame(g2, this, hover);                  // 统一的圆角白底 + 细边
            int iconY = paintCardIconBase(g2, this, hover);   // 统一的浅蓝图标底盘

            // 导入图标：向下箭头 + 开口托盘
            g2.setColor(UiKit.PRIMARY);
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int cx = w / 2;
            int arrowTop = iconY + 12;
            int arrowBottom = iconY + 31;
            g2.drawLine(cx, arrowTop, cx, arrowBottom);              // 箭杆
            g2.drawLine(cx - 8, arrowBottom - 8, cx, arrowBottom);   // 左箭头
            g2.drawLine(cx + 8, arrowBottom - 8, cx, arrowBottom);   // 右箭头
            int trayX = cx - 13;
            int trayTop = arrowBottom + 4;
            int trayBottom = trayTop + 9;
            g2.drawLine(trayX, trayTop, trayX, trayBottom);          // 托盘左壁
            g2.drawLine(trayX, trayBottom, trayX + 26, trayBottom);  // 托盘底
            g2.drawLine(trayX + 26, trayTop, trayX + 26, trayBottom);// 托盘右壁

            paintCardText(g2, this, hover, "导入词库", "把自己的 txt 词库加进来");
            g2.dispose();
        }
    }
}
