package org.example;

import com.formdev.flatlaf.FlatIntelliJLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.util.ColorFunctions;
import com.formdev.flatlaf.intellijthemes.FlatArcDarkIJTheme;
import com.formdev.flatlaf.intellijthemes.FlatDraculaIJTheme;
import com.formdev.flatlaf.intellijthemes.materialthemeuilite.*;
import com.github.kwhat.jnativehook.GlobalScreen;
import com.github.kwhat.jnativehook.NativeHookException;
import com.github.kwhat.jnativehook.dispatcher.SwingDispatchService;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import com.github.kwhat.jnativehook.keyboard.NativeKeyListener;
import com.github.kwhat.jnativehook.mouse.NativeMouseEvent;
import com.github.kwhat.jnativehook.mouse.NativeMouseInputListener;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.example.bean.Config;
import org.example.bean.MouseType;
import org.example.bean.Offset;
import org.example.bean.ThemeType;
import org.example.thread.GaussianPurgatory;
import org.example.thread.GaussianUSP;
import org.example.thread.Knife;
import org.example.thread.Press;
import org.example.util.GsonUtils;

import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import static javax.swing.BorderFactory.createCompoundBorder;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.BorderFactory.createLineBorder;
import static javax.swing.BorderFactory.createTitledBorder;

/**
 * 应用程序主窗口类。
 * 这是一个 CrossFire（穿越火线）游戏辅助宏工具，核心功能包括：
 * - 炼狱模式：高斯分布随机延迟的快速连发宏（侧键 BUTTON5 或左键触发）
 * - USP 模式：针对 USP 手枪优化的快速点击宏（侧键 BUTTON4 触发）
 * - 快刀模式：近战+射击快速连招宏（侧键 BUTTON4 触发）
 * - 压枪模式：通过预定义偏移量路径补偿武器后坐力（左键模式触发）
 *
 * 全局开关：鼠标右键（BUTTON3）按下切换宏的启用/禁用状态。
 * 注意：快刀宏运行期间会模拟右键（BUTTON3）攻击，此时忽略右键切换，
 * 避免宏把自己触发的模拟右键当成用户的开关操作。
 * 配置持久化：用户设置保存到 config.json 文件，启动时自动加载。
 * 系统托盘：窗口关闭后最小化到系统托盘，支持双击恢复。
 *
 * UI 重构说明：
 * - 布局从绝对定位（null layout + setBounds）迁移到 GridBagLayout，
 *   组件随 DPI 缩放和字体度量自动排列，窗口尺寸由 pack() 根据内容自适应。
 * - 所有颜色改用 FlatLaf 主题感知色键（Actions.Red / Actions.Green 等），
 *   17 种主题切换时状态色自动跟随明暗风格，不再硬编码 RGB。
 * - 主题菜单改为单选按钮组，当前主题带选中标记。
 *
 * @author lao
 * @since 2023/10/16
 */
public class Main extends JFrame implements WindowListener, NativeMouseInputListener,
        NativeKeyListener {

    private static final Logger logger = LogManager.getLogger(Main.class);

    /** 运行状态显示标签（静态，供静态方法 updateResult 访问） */
    static JLabel jl_state;

    /** 状态圆点指示器（静态，与状态标签同步变色） */
    static JComponent stateDot;

    /** 运行状态卡片容器（静态，切换状态色描边） */
    static JComponent stateCard;

    /** 窗口标题 */
    private final static String title = "行囊助手";

    /** 应用版本号 */
    private final static String version = "v24.01.01";

    /** 应用配置对象（从 config.json 加载） */
    private Config configBean = null;

    /** 配置文件名 */
    private final static String fileName = "config.json";

    /** 压枪宏使用的偏移量列表 */
    private List<Offset> offsetList = new ArrayList<>();

    /** 宏功能全局开关（true=启用，false=禁用），通过鼠标右键切换 */
    private static boolean enable = false;

    /** 炼狱宏线程实例 */
    private GaussianPurgatory pThread = null;

    /** USP 宏线程实例 */
    private GaussianUSP uspThread = null;

    /** 快刀宏线程实例 */
    private Knife knifeThread = null;

    /** 压枪宏线程实例 */
    private Press pressThread = null;

    /** 当前鼠标触发模式（默认侧键模式） */
    private MouseType mouseType = MouseType.SIDE;

    /** 当前子功能选择（0=USP，1=快刀） */
    private int select = 0;

    /** 主题菜单单选按钮组：键为 ThemeType，值为对应菜单项，用于切换时同步选中标记 */
    private final Map<ThemeType, JRadioButtonMenuItem> themeMenuItems = new LinkedHashMap<>();

    /**
     * 主窗口构造方法。
     * 按顺序完成以下初始化：
     * 1. 设置 jnativehook 事件调度器为 Swing 安全线程
     * 2. 配置窗口属性（图标、布局、关闭行为）
     * 3. 初始化菜单栏（主题切换、关于信息）
     * 4. 创建系统托盘图标
     * 5. 初始化功能面板（下拉选择框、状态卡片等）
     * 6. 加载压枪偏移量数据
     * 7. pack() 按内容自适应窗口尺寸并居中
     *
     * @param title 窗口标题
     */
    public Main(String title) {
        // 将 jnativehook 事件调度到 Swing EDT 线程，确保 UI 操作线程安全
        GlobalScreen.setEventDispatcher(new SwingDispatchService());
        // 设置窗口图标
        Image image = Toolkit.getDefaultToolkit().getImage(getClass().getResource("/crossfire.png"));
        setIconImage(image);
        this.setTitle(title);
        this.setLayout(new BorderLayout());
        this.setResizable(false);
        addWindowListener(this);
        // 点击关闭按钮时隐藏窗口而非退出程序（最小化到托盘）
        setDefaultCloseOperation(WindowConstants.HIDE_ON_CLOSE);
        Frame frame = this;
        // 初始化菜单栏
        initMenuBar();
        // 创建系统托盘图标
        createTrayIcon(frame);
        // 初始化功能面板
        initPanel();
        // 加载压枪偏移量数据
        initValue();
        // 内容尺寸确定后按内容自适应窗口大小并居中显示
        pack();
        this.setLocationRelativeTo(null);
        this.setVisible(true);
    }

    /**
     * 初始化压枪偏移量数据。
     * 当前使用默认的 100 个偏移量（向下移动 10 像素，延迟 10ms）。
     */
    private void initValue() {
        for (int i = 0; i < 100; i++) {
            offsetList.add(new Offset(0, 10, 10));
        }
    }

    /**
     * 初始化菜单栏。
     * 包含两个菜单：
     * - "主题"菜单：单选按钮组列出全部 17 种 FlatLaf 主题，当前主题带选中标记
     * - "关于"菜单：包含使用教程链接、QQ 联系方式、版本号
     */
    private void initMenuBar() {
        JMenuBar jBar = new JMenuBar();
        this.setJMenuBar(jBar);

        // 创建"主题"菜单：单选按钮组保证同一时间只标记一个当前主题
        JMenu themeMenu = new JMenu("主题");
        jBar.add(themeMenu);
        ButtonGroup themeGroup = new ButtonGroup();
        Arrays.stream(ThemeType.values()).forEach(t -> {
            JRadioButtonMenuItem item = new JRadioButtonMenuItem(t.getDisplayName());
            item.addActionListener(e -> switchTheme(t));
            themeGroup.add(item);
            themeMenu.add(item);
            themeMenuItems.put(t, item);
        });

        // 创建"关于"菜单
        JMenu menu = new JMenu("关于");

        // "使用教程"菜单项：打开腾讯文档教程链接
        JMenuItem docItem = new JMenuItem("使用教程");
        docItem.addActionListener(e -> {
            String url = "https://docs.qq.com/doc/DUG5mbElJd29Ud3hJ";
            openUrl(url);
        });
        jBar.add(menu);

        // "QQ 联系方式"菜单项：打开项目 Gitee 仓库
        JMenuItem qItem = new JMenuItem("qq909429920");
        qItem.addActionListener(e -> {
            String url = "https://gitee.com/ia0l6/CrossFireMacro";
            openUrl(url);
        });

        // "版本号"菜单项：仅显示版本信息
        JMenuItem vItem = new JMenuItem(version);
        menu.add(docItem);
        menu.add(qItem);
        menu.add(vItem);
    }

    /**
     * 创建状态卡片：圆点指示灯 + 状态文字。
     * 圆点与文字颜色均使用 FlatLaf 主题感知色键（Actions.Red / Actions.Green），
     * 任意主题下都能保持足够对比度。
     * 卡片描边颜色随状态在红/绿之间切换，作为整个界面的视觉重心。
     *
     * @return 状态卡片面板
     */
    private JComponent createStateCard() {
        // 圆点指示灯：填充当前状态色
        JPanel dot = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getForeground());
                // 圆点直径取面板高度的 60%，居中绘制
                int d = Math.min(getWidth(), getHeight()) * 6 / 10;
                int x = (getWidth() - d) / 2;
                int y = (getHeight() - d) / 2;
                g2.fillOval(x, y, d, d);
                g2.dispose();
            }
        };
        dot.setOpaque(false);
        // 给圆点固定首选尺寸，避免只靠文字高度撑开
        dot.setPreferredSize(new Dimension(20, 20));

        // 状态文字标签
        JLabel label = new JLabel("运行状态：已关闭");
        jl_state = label;
        stateDot = dot;

        // 卡片容器：水平排列圆点与文字，上下留白形成卡片感
        JPanel card = new JPanel(new BorderLayout(10, 0));
        card.add(dot, BorderLayout.WEST);
        card.add(label, BorderLayout.CENTER);
        stateCard = card;

        // 初始为关闭状态（红）；边框由 applyStateColor 统一创建
        applyStateColor(false);
        return card;
    }

    /**
     * 应用状态颜色到状态卡片。
     * 开启 = 主题感知绿色（Actions.Green），关闭 = 主题感知红色（Actions.Red）。
     * 部分暗色主题（如 Arc Dark、Solarized Dark）的 Actions.Red 与背景亮度过于接近，
     * 这里做对比度自适应：亮度差不足时按背景明暗自动提亮或加深状态色。
     * 卡片描边使用标准 Swing 圆角线边框，颜色随状态切换。
     *
     * @param on true=宏已开启（绿），false=宏已关闭（红）
     */
    private static void applyStateColor(boolean on) {
        Color stateColor = UIManager.getColor(on ? "Actions.Green" : "Actions.Red");
        // UIManager 色键缺失时回退到固定色，保证任何 L&F 下都可见
        if (stateColor == null) {
            stateColor = on ? new Color(0x2DA44E) : new Color(0xCF222E);
        }
        stateColor = ensureContrast(stateColor);
        jl_state.setForeground(stateColor);
        stateDot.setForeground(stateColor);
        // 圆角描边：标准 Swing 圆角线边框 + 标题边框组合
        ((JComponent) stateCard).setBorder(createCompoundBorder(
                createTitledBorder(createLineBorder(stateColor, 1, true), "宏开关"),
                createEmptyBorder(6, 10, 10, 10)));
        stateCard.repaint();
    }

    /**
     * 保证状态色与面板背景有足够亮度差。
     * FlatLaf 各主题的 Actions.Red/Green 色值差异较大，个别暗色主题下
     * 状态色与背景几乎融合。以感知亮度差 60（0-255 尺度）为下限，
     * 不足时迭代提亮/加深（暗色背景提亮状态色，亮色背景加深），最多 4 次。
     *
     * @param color 原始状态色
     * @return 调整后的状态色
     */
    private static Color ensureContrast(Color color) {
        Color bg = UIManager.getColor("Panel.background");
        if (bg == null) {
            return color;
        }
        Color adjusted = color;
        boolean darkBg = FlatLaf.isLafDark();
        for (int i = 0; i < 4 && Math.abs(luma255(adjusted) - luma255(bg)) < 60; i++) {
            adjusted = darkBg
                    ? ColorFunctions.lighten(adjusted, 0.08f)
                    : ColorFunctions.darken(adjusted, 0.08f);
        }
        return adjusted;
    }

    /**
     * 计算感知亮度，映射到 0-255 尺度（Rec. 709 加权）。
     *
     * @param c 颜色
     * @return 亮度值 0-255
     */
    private static int luma255(Color c) {
        return (c.getRed() * 299 + c.getGreen() * 587 + c.getBlue() * 114) / 1000;
    }

    /**
     * 初始化主功能面板。
     * 使用 GridBagLayout 网格布局替代旧的绝对定位：
     * - 顶部：使用提示（muted 前景色，弱化层级）
     * - 状态卡片：视觉重心，圆点 + 大号状态文字
     * - "触发模式" 分组：版本选择 / 侧键选择下拉框
     * - 底部：风险警告 + 互斥说明
     *
     * 同时从 config.json 加载上次保存的配置，恢复用户设置。
     * 配置文件损坏或字段缺失时回退默认值，保证程序一定能启动。
     */
    private void initPanel() {
        JPanel jPanel = new JPanel(new GridBagLayout());
        jPanel.setBorder(new EmptyBorder(14, 16, 14, 16));
        this.add(jPanel, BorderLayout.CENTER);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(0, 0, 12, 0);

        // ---- 使用提示：弱化的说明文字，紧贴顶部 ----
        JLabel jl_tips = new JLabel("滚轮按下：开启/关闭宏　·　配置自动保存");
        jl_tips.setForeground(UIManager.getColor("Label.disabledForeground"));
        jPanel.add(jl_tips, gbc);

        // ---- 状态卡片：视觉重心 ----
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 12, 0);
        jPanel.add(createStateCard(), gbc);

        // ---- 触发模式分组：两个下拉框 ----
        JPanel modePanel = new JPanel(new GridBagLayout());
        GridBagConstraints mgbc = new GridBagConstraints();
        mgbc.gridx = 0;
        mgbc.fill = GridBagConstraints.HORIZONTAL;
        mgbc.insets = new Insets(4, 0, 4, 8);
        modePanel.setOpaque(false);

        JLabel jl_type = new JLabel("炼狱触发:");
        modePanel.add(jl_type, mgbc);
        JComboBox<String> jcb_type = new JComboBox<>();
        jcb_type.addItem("侧键（BUTTON5）");
        jcb_type.addItem("左键（改开火键 K）");
        mgbc.gridx = 1;
        mgbc.weightx = 1.0;
        mgbc.insets = new Insets(4, 0, 4, 0);
        modePanel.add(jcb_type, mgbc);

        JLabel jl_select_type = new JLabel("侧键功能:");
        mgbc.gridx = 0;
        mgbc.weightx = 0.0;
        mgbc.insets = new Insets(4, 0, 4, 8);
        modePanel.add(jl_select_type, mgbc);
        JComboBox<String> jcb_select_type = new JComboBox<>();
        jcb_select_type.addItem("USP 快速射击");
        jcb_select_type.addItem("炼狱快刀");
        mgbc.gridx = 1;
        mgbc.weightx = 1.0;
        mgbc.insets = new Insets(4, 0, 4, 0);
        modePanel.add(jcb_select_type, mgbc);

        // 分组面板加标题边框，替代旧的裸标签
        modePanel.setBorder(new TitledBorder("触发设置"));
        gbc.gridy = 2;
        jPanel.add(modePanel, gbc);

        // ---- 底部提示区：风险警告 + 互斥说明，弱化色 ----
        JPanel noticePanel = new JPanel(new GridLayout(2, 1, 0, 2));
        noticePanel.setOpaque(false);
        JLabel jl_warm = new JLabel("鼠标宏有风险，使用请谨慎");
        jl_warm.setForeground(UIManager.getColor("Actions.Yellow"));
        JLabel jl_select = new JLabel("侧键和左键炼狱不共存，只生效一个");
        jl_select.setForeground(UIManager.getColor("Label.disabledForeground"));
        noticePanel.add(jl_warm);
        noticePanel.add(jl_select);
        gbc.gridy = 3;
        gbc.insets = new Insets(8, 0, 0, 0);
        jPanel.add(noticePanel, gbc);

        // 从配置文件加载上次的设置
        File file = new File(fileName);
        if (file.exists()) {
            // 配置文件存在：读取并恢复用户设置；
            // 文件损坏、JSON 非法或字段缺失时回退默认配置
            Config loaded = null;
            try {
                loaded = GsonUtils.read(fileName, Config.class);
            } catch (Exception ex) {
                logger.error("读取配置文件失败，使用默认配置: " + fileName, ex);
            }
            configBean = loaded != null ? loaded : new Config(MouseType.SIDE, 0, ThemeType.FlatGitHubIJTheme);
            if (configBean.getType() == null) {
                configBean.setType(MouseType.SIDE);
            }
            if (configBean.getThemeType() == null) {
                configBean.setThemeType(ThemeType.FlatGitHubIJTheme);
            }
            mouseType = configBean.getType();
            select = configBean.getSelected();
            // 索引越界时回退，防止 setSelectedIndex 抛 IllegalArgumentException
            if (select < 0 || select >= jcb_select_type.getItemCount()) {
                select = 0;
            }
            int type = mouseType == MouseType.SIDE ? 0 : 1;
            jcb_type.setSelectedIndex(type);
            jcb_select_type.setSelectedIndex(select);
            switchTheme(configBean.getThemeType());
        } else {
            // 配置文件不存在：使用默认设置
            configBean = new Config(MouseType.SIDE, 0, ThemeType.FlatGitHubIJTheme);
            jcb_type.setSelectedIndex(0);
            jcb_select_type.setSelectedIndex(0);
            switchTheme(configBean.getThemeType());
        }
        // 主题菜单选中标记与恢复的主题同步
        syncThemeMenuSelection(configBean.getThemeType());

        // "炼狱触发"下拉框事件：切换鼠标触发模式并保存配置
        jcb_type.addActionListener(e -> {
            int type = jcb_type.getSelectedIndex();
            mouseType = type == 0 ? MouseType.SIDE : MouseType.LEFT;
            configBean.setType(mouseType);
            try {
                GsonUtils.write(fileName, configBean);
            } catch (IOException ex) {
                // 保存失败不影响功能，仅记录日志
                logger.error("保存配置失败: " + fileName, ex);
            }
        });

        // "侧键功能"下拉框事件：切换子功能并保存配置
        jcb_select_type.addActionListener(e -> {
            select = jcb_select_type.getSelectedIndex();
            configBean.setSelected(select);
            try {
                GsonUtils.write(fileName, configBean);
            } catch (IOException ex) {
                // 保存失败不影响功能，仅记录日志
                logger.error("保存配置失败: " + fileName, ex);
            }
        });
    }

    /**
     * 同步主题菜单的选中标记到指定主题。
     * 启动恢复配置和手动切换主题时都会调用，保证菜单勾选状态一致。
     *
     * @param theme 当前生效的主题
     */
    private void syncThemeMenuSelection(ThemeType theme) {
        JRadioButtonMenuItem item = themeMenuItems.get(theme);
        if (item != null) {
            item.setSelected(true);
        }
    }

    /**
     * 应用程序入口方法。
     * 1. 初始化 FlatLaf IntelliJ 亮色主题
     * 2. 在 Swing EDT 线程中创建主窗口
     *
     * @param args 命令行参数（未使用）
     */
    public static void main(String[] args) {
        // 设置 FlatLaf IntelliJ 默认主题
        FlatIntelliJLaf.setup();
        // 在 Swing 事件分发线程中启动 GUI
        SwingUtilities.invokeLater(() -> new Main(title));
    }

    // ======================== 鼠标事件处理 ========================

    /**
     * 全局鼠标按下事件处理。
     * 根据当前模式和按下的鼠标按钮分发宏线程：
     * - BUTTON3（右键）：切换全局开关 enable（快刀宏运行期间忽略）
     * - BUTTON1（左键）+ 左键模式：启动压枪宏
     * - BUTTON4（侧键4）：根据选择启动 USP 或快刀宏
     * - BUTTON5（侧键5）+ 侧键模式：启动炼狱宏
     *
     * @param e 鼠标事件
     */
    @Override
    public void nativeMousePressed(NativeMouseEvent e) {
        if (enable) {
            if (mouseType == MouseType.LEFT && e.getButton() == NativeMouseEvent.BUTTON1 && pressThread == null) {
                // 左键模式 + 左键按下：启动压枪宏
                pressThread = new Press(offsetList, e.getX(), e.getY());
                pressThread.start();
            } else if (e.getButton() == NativeMouseEvent.BUTTON4) {
                // 侧键4按下：根据选择启动 USP 或快刀宏
                if (select == 0 && uspThread == null) {
                    // USP 模式
                    uspThread = new GaussianUSP();
                    uspThread.setMouseType(mouseType);
                    uspThread.start();
                } else if (select == 1 && knifeThread == null) {
                    // 快刀模式
                    knifeThread = new Knife();
                    knifeThread.setMouseType(mouseType);
                    knifeThread.start();
                }
            } else if (mouseType == MouseType.SIDE && e.getButton() == NativeMouseEvent.BUTTON5 && pThread == null) {
                // 侧键模式 + 侧键5按下：启动炼狱宏
                pThread = new GaussianPurgatory();
                pThread.setMouseType(mouseType);
                pThread.start();
            }
        }

        // 鼠标右键：切换全局开关（不受 enable 状态限制）。
        // 快刀宏运行时用 Robot 模拟右键（BUTTON3）攻击，全局钩子同样会收到这些
        // 模拟事件，这里必须忽略，否则宏会反复把自己关掉。
        if (e.getButton() == NativeMouseEvent.BUTTON3 && !isKnifeRunning()) {
            enable = !enable;
            if (enable) {
                updateResult(true);
            } else {
                // 关闭开关的同时停掉所有正在运行的宏，保证"已关闭"状态名副其实
                stopAllMacros();
                updateResult(false);
            }
        }
    }

    /**
     * 全局鼠标释放事件处理。
     * 与按下事件对应，释放按钮时停止对应的宏线程并清理引用：
     * - BUTTON1 释放：停止压枪宏
     * - BUTTON4 释放：停止 USP 或快刀宏
     * - BUTTON5 释放：停止炼狱宏
     *
     * 注意：停止线程时只看触发按钮，不校验当前的 mouseType / select——
     * 按住触发键期间用户可能改过下拉框，若按当前模式匹配会导致线程引用
     * 无法清理，宏在松开按键后仍然无限连点。
     *
     * @param e 鼠标事件
     */
    @Override
    public void nativeMouseReleased(NativeMouseEvent e) {
        if (e.getButton() == NativeMouseEvent.BUTTON1 && pressThread != null) {
            // 释放左键：停止压枪宏
            if (pressThread.isAlive()) {
                pressThread.stopMacro();
            }
            pressThread = null;
        } else if (e.getButton() == NativeMouseEvent.BUTTON4) {
            // 释放侧键4：停止 USP 或快刀宏（按下的只会是其中一个）
            if (uspThread != null) {
                if (uspThread.isAlive()) {
                    uspThread.stopMacro();
                }
                uspThread = null;
            }
            if (knifeThread != null) {
                if (knifeThread.isAlive()) {
                    knifeThread.stopMacro();
                }
                knifeThread = null;
            }
        } else if (e.getButton() == NativeMouseEvent.BUTTON5 && pThread != null) {
            // 释放侧键5：停止炼狱宏
            if (pThread.isAlive()) {
                pThread.stopMacro();
            }
            pThread = null;
        }
    }

    /**
     * 快刀宏是否正在运行。
     * 快刀宏会模拟右键（BUTTON3）攻击，运行期间必须忽略右键开关切换。
     */
    private boolean isKnifeRunning() {
        return knifeThread != null && knifeThread.isAlive();
    }

    /**
     * 停止所有正在运行的宏线程并清空引用。
     * 用于右键关闭总开关时的"急停"，保证关闭后没有任何宏继续点击。
     */
    private void stopAllMacros() {
        if (pThread != null) {
            if (pThread.isAlive()) {
                pThread.stopMacro();
            }
            pThread = null;
        }
        if (uspThread != null) {
            if (uspThread.isAlive()) {
                uspThread.stopMacro();
            }
            uspThread = null;
        }
        if (knifeThread != null) {
            if (knifeThread.isAlive()) {
                knifeThread.stopMacro();
            }
            knifeThread = null;
        }
        if (pressThread != null) {
            if (pressThread.isAlive()) {
                pressThread.stopMacro();
            }
            pressThread = null;
        }
    }

    // ======================== 键盘事件处理 ========================

    /**
     * 全局键盘按下事件处理（当前未使用，预留接口）。
     *
     * @param nativeEvent 键盘事件
     */
    @Override
    public void nativeKeyPressed(NativeKeyEvent nativeEvent) {
        // 预留键盘事件处理（当前未使用）
    }

    /**
     * 全局键盘释放事件处理（当前未使用，预留接口）。
     *
     * @param nativeEvent 键盘事件
     */
    @Override
    public void nativeKeyReleased(NativeKeyEvent nativeEvent) {
        // 预留键盘事件处理（当前未使用）
    }

    // ======================== 窗口事件处理 ========================

    /**
     * 窗口打开时注册全局原生钩子（鼠标和键盘监听）。
     * 使用 jnativehook 库实现系统级全局输入监听，
     * 即使应用程序不在前台也能捕获鼠标/键盘事件。
     */
    @Override
    public void windowOpened(WindowEvent e) {
        try {
            GlobalScreen.registerNativeHook();
        } catch (NativeHookException ex) {
            System.err.println(ex.getMessage());
            System.exit(1);
        }
        // 注册全局鼠标点击监听器
        // 注意：不注册鼠标移动监听器——本程序不使用移动事件，
        // 否则屏幕上每次鼠标移动都会经 SwingDispatchService 涌入 EDT 造成性能损耗
        GlobalScreen.addNativeMouseListener(this);
        // 注册全局键盘监听器
        GlobalScreen.addNativeKeyListener(this);
    }

    /**
     * 窗口正在关闭时回调。
     * 由于关闭操作使用 HIDE_ON_CLOSE（点击关闭按钮只会隐藏窗口到托盘），
     * 此方法通常不会被触发，仅打印调试信息。
     */
    @Override
    public void windowClosing(WindowEvent e) {
        System.out.println("windowClosing");
    }

    /**
     * 窗口关闭时注销全局原生钩子并退出程序。
     */
    @Override
    public void windowClosed(WindowEvent e) {
        System.out.println("windowClosed");
        try {
            GlobalScreen.unregisterNativeHook();
        } catch (NativeHookException ex) {
            throw new RuntimeException(ex);
        }
        System.runFinalization();
        System.exit(0);
    }

    /** 窗口最小化时回调（无需处理） */
    @Override
    public void windowIconified(WindowEvent e) {
    }

    /** 窗口从最小化恢复时回调（无需处理） */
    @Override
    public void windowDeiconified(WindowEvent e) {
    }

    /** 窗口获得焦点时回调（无需处理） */
    @Override
    public void windowActivated(WindowEvent e) {
    }

    /** 窗口失去焦点时回调（无需处理） */
    @Override
    public void windowDeactivated(WindowEvent e) {
    }

    // ======================== 工具方法 ========================

    /**
     * 更新状态卡片：文字、圆点与描边颜色。
     * 开启 = 绿色（Actions.Green），关闭 = 红色（Actions.Red），
     * 颜色均从当前 FlatLaf 主题的 UIManager 读取，自动适配明暗主题。
     *
     * @param on true=宏已开启，false=宏已关闭
     */
    private static void updateResult(boolean on) {
        applyStateColor(on);
        jl_state.setText(on ? "运行状态：已开启" : "运行状态：已关闭");
    }

    /**
     * 创建系统托盘图标。
     * 包含右键弹出菜单（打开/退出）和双击恢复窗口功能。
     * 首次启动时会在系统通知栏弹出提示消息。
     *
     * @param frame 主窗口引用，用于托盘菜单中的"打开"操作
     */
    private void createTrayIcon(Frame frame) {
        if (!SystemTray.isSupported()) {
            logger.info("System tray is not supported.");
            return;
        }

        try {
            String title = "CF炼狱助手";
            String company = "炼狱USP";
            SystemTray systemTray = SystemTray.getSystemTray();
            Image image = Toolkit.getDefaultToolkit().getImage(Main.class.getResource("/crossfire.png"));
            TrayIcon trayIcon = new TrayIcon(image, title, createMenu(frame));
            trayIcon.setImageAutoSize(true);    // 图标自适应托盘区域大小

            // 双击托盘图标恢复窗口
            trayIcon.addActionListener(e -> {
                frame.setVisible(true);
                frame.toFront();
            });
            systemTray.add(trayIcon);
            // 弹出系统通知
            trayIcon.displayMessage(title, company, TrayIcon.MessageType.INFO);
        } catch (AWTException e) {
            e.printStackTrace();
        }
    }

    /**
     * 创建托盘右键弹出菜单。
     * 包含两个菜单项：
     * - "打开"：显示并激活主窗口
     * - "退出"：终止应用程序
     *
     * @param frame 主窗口引用
     * @return 构建好的弹出菜单
     */
    private PopupMenu createMenu(Frame frame) {
        PopupMenu menu = new PopupMenu();

        // "打开"菜单项
        MenuItem openItem = new MenuItem("打开");
        openItem.addActionListener(e -> {
            frame.setVisible(true);
            frame.toFront();
        });

        // "退出"菜单项
        MenuItem exitItem = new MenuItem("退出");
        exitItem.addActionListener(e -> System.exit(0));

        menu.add(openItem);
        menu.addSeparator();
        menu.add(exitItem);
        return menu;
    }

    /**
     * 切换应用程序界面主题。
     * 根据传入的 ThemeType 枚举值调用对应 FlatLaf 主题的 setup() 方法，
     * 然后通过 FlatLaf.updateUI() 刷新所有已打开的窗口。
     * 同时将选择保存到配置文件（保存失败仅记录日志，不影响主题生效），
     * 并同步主题菜单的选中标记。
     *
     * @param theme 目标主题类型
     */
    private void switchTheme(ThemeType theme) {
        if (theme == null) {
            theme = ThemeType.FlatGitHubIJTheme;
        }
        logger.info("切换主题: " + theme);
        if (configBean != null) {
            configBean.setThemeType(theme);
            try {
                GsonUtils.write(fileName, configBean);
            } catch (IOException ex) {
                logger.error("保存主题配置失败: " + fileName, ex);
            }
        }
        switch (theme) {
            case FlatArcDarkIJTheme:
                FlatArcDarkIJTheme.setup();
                break;
            case FlatAtomOneDarkIJTheme:
                FlatAtomOneDarkIJTheme.setup();
                break;
            case FlatAtomOneLightIJTheme:
                FlatAtomOneLightIJTheme.setup();
                break;
            case FlatDraculaIJTheme:
                FlatDraculaIJTheme.setup();
                break;
            case FlatGitHubIJTheme:
                FlatGitHubIJTheme.setup();
                break;
            case FlatGitHubDarkIJTheme:
                FlatGitHubDarkIJTheme.setup();
                break;
            case FlatLightOwlIJTheme:
                FlatLightOwlIJTheme.setup();
                break;
            case FlatMaterialDarkerIJTheme:
                FlatMaterialDarkerIJTheme.setup();
                break;
            case FlatMaterialDeepOceanIJTheme:
                FlatMaterialDeepOceanIJTheme.setup();
                break;
            case FlatMaterialLighterIJTheme:
                FlatMaterialLighterIJTheme.setup();
                break;
            case FlatMaterialOceanicIJTheme:
                FlatMaterialOceanicIJTheme.setup();
                break;
            case FlatMaterialPalenightIJTheme:
                FlatMaterialPalenightIJTheme.setup();
                break;
            case FlatMonokaiProIJTheme:
                FlatMonokaiProIJTheme.setup();
                break;
            case FlatMoonlightIJTheme:
                FlatMoonlightIJTheme.setup();
                break;
            case FlatNightOwlIJTheme:
                FlatNightOwlIJTheme.setup();
                break;
            case FlatSolarizedDarkIJTheme:
                FlatSolarizedDarkIJTheme.setup();
                break;
            case FlatSolarizedLightIJTheme:
                FlatSolarizedLightIJTheme.setup();
                break;
        }
        FlatLaf.updateUI();
        syncThemeMenuSelection(theme);
        // 主题切换后重读状态色：Actions.Red/Green 是主题感知色，
        // 需要在 updateUI 之后重新应用到圆点、文字和卡片描边
        applyStateColor(enable);
    }

    /**
     * 使用系统默认浏览器打开指定 URL。
     *
     * @param url 要打开的链接地址
     */
    private void openUrl(String url) {
        Desktop desktop = Desktop.getDesktop();
        try {
            desktop.browse(URI.create(url));
        } catch (IOException ex) {
            logger.error(ex);
            throw new RuntimeException(ex);
        }
    }
}
