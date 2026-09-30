package org.example;

import com.formdev.flatlaf.FlatIntelliJLaf;
import com.formdev.flatlaf.FlatLaf;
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
import java.awt.*;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;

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
 * @author lao
 * @since 2023/10/16
 */
public class Main extends JFrame implements WindowListener, NativeMouseInputListener,
        NativeKeyListener {

    private static final Logger logger = LogManager.getLogger(Main.class);

    /** 主面板容器 */
    private JPanel jPanel;

    /** 运行状态显示标签（静态，供静态方法 updateResult 访问） */
    static JLabel jl_state;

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

    /** 窗口高度（像素） */
    private int height = 350;

    /** 窗口宽度（像素） */
    private int width = 300;

    /** 当前鼠标触发模式（默认侧键模式） */
    private MouseType mouseType = MouseType.SIDE;

    /** 当前子功能选择（0=USP，1=快刀） */
    private int select = 0;

    /**
     * 主窗口构造方法。
     * 按顺序完成以下初始化：
     * 1. 设置 jnativehook 事件调度器为 Swing 安全线程
     * 2. 配置窗口属性（图标、大小、布局、关闭行为）
     * 3. 初始化菜单栏（主题切换、关于信息）
     * 4. 创建系统托盘图标
     * 5. 初始化功能面板（下拉选择框、状态标签等）
     * 6. 加载压枪偏移量数据
     *
     * @param title 窗口标题
     */
    public Main(String title) {
        // 将 jnativehook 事件调度到 Swing EDT 线程，确保 UI 操作线程安全
        GlobalScreen.setEventDispatcher(new SwingDispatchService());
        // 设置窗口图标
        Image image = Toolkit.getDefaultToolkit().getImage(getClass().getResource("/crossfire.png"));
        setIconImage(image);
        this.setSize(width, height);
        this.setTitle(title);
        this.setLocationRelativeTo(null);       // 窗口居中显示
        this.setLayout(null);                    // 使用绝对定位布局
        this.setResizable(false);                // 禁止调整窗口大小
        this.setVisible(true);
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
    }

    /**
     * 初始化压枪偏移量数据。
     * 当前使用默认的 100 个偏移量（向下移动 10 像素，延迟 10ms）。
     * 原计划从 JSON 文件加载自定义偏移量（已注释）。
     */
    private void initValue() {
        for (int i = 0; i < 100; i++) {
            offsetList.add(new Offset(0, 10, 10));
        }
    }

    /**
     * 初始化菜单栏。
     * 包含两个菜单：
     * - "主题"菜单：列出所有 17 种 FlatLaf IntelliJ 主题供用户切换
     * - "关于"菜单：包含使用教程链接、QQ 联系方式、版本号
     */
    private void initMenuBar() {
        // 创建菜单栏并添加到窗口
        JMenuBar jBar = new JMenuBar();
        this.setJMenuBar(jBar);

        // 创建"主题"菜单，遍历所有主题类型生成菜单项
        JMenu cmenu = new JMenu("主题");
        jBar.add(cmenu);
        ThemeType[] theme = ThemeType.values();
        Arrays.stream(theme).forEach(t -> {
            // 显示时去掉 "IJTheme" 和 "Flat" 前缀，简化菜单项文字
            JMenuItem menuItem = new JMenuItem(t.toString().replace("IJTheme", "").replace("Flat", ""));
            menuItem.addActionListener(e -> switchTheme(t));
            cmenu.add(menuItem);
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
     * 初始化主功能面板。
     * 创建并布局以下 UI 组件：
     * - 使用提示标签
     * - 运行状态标签（红=关闭，绿=开启）
     * - 风险警告标签
     * - 互斥说明标签
     * - "版本选择"下拉框（侧键炼狱 / 左键炼狱）
     * - "侧键选择"下拉框（USP / 炼狱快刀）
     *
     * 同时从 config.json 加载上次保存的配置，恢复用户设置。
     * 配置文件损坏或字段缺失时回退默认值，保证程序一定能启动。
     */
    private void initPanel() {
        jPanel = new JPanel();
        jPanel.setBounds(0, 0, width, height);
        jPanel.setLayout(null);
        this.add(jPanel);

        Font font = new Font("Serif", Font.TRUETYPE_FONT, 18);

        // 使用提示
        JLabel jl_tips = new JLabel("<html>鼠标滚轮按下开启或关闭<br>侧键炼狱和USP(左键炼狱)</html>");
        jl_tips.setFont(font);
        jl_tips.setBounds(10, 10, 300, 60);

        // 运行状态（默认红色"已关闭"）
        jl_state = new JLabel("运行状态：已关闭");
        jl_state.setFont(font);
        jl_state.setForeground(Color.RED);
        jl_state.setBounds(10, 70, 300, 30);

        // 风险警告
        JLabel jl_warm = new JLabel("鼠标宏有风险，使用请谨慎");
        jl_warm.setForeground(Color.cyan);
        jl_warm.setFont(font);
        jl_warm.setBounds(10, 100, 300, 30);

        // 互斥说明
        JLabel jl_select = new JLabel("侧键和左键炼狱不共存，只生效一个");
        jl_select.setFont(font);
        jl_select.setBounds(10, 130, 300, 30);

        // "版本选择"下拉框
        JLabel jl_type = new JLabel("版本选择:");
        jl_type.setFont(font);
        jl_type.setBounds(10, 170, 100, 30);
        JComboBox jcb_type = new JComboBox();
        jcb_type.addItem("侧键炼狱");
        jcb_type.addItem("左键炼狱(改开火键K)");

        // "侧键选择"下拉框
        JLabel jl_select_type = new JLabel("侧键选择:");
        jl_select_type.setFont(font);
        jl_select_type.setBounds(10, 210, 100, 30);
        JComboBox jcb_select_type = new JComboBox();
        jcb_select_type.addItem("USP");
        jcb_select_type.addItem("炼狱快刀");
        jcb_select_type.setBounds(100, 210, 150, 30);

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

        // "版本选择"下拉框事件：切换鼠标触发模式并保存配置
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

        // "侧键选择"下拉框事件：切换子功能并保存配置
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

        // 设置"版本选择"下拉框的位置与尺寸
        jcb_type.setBounds(100, 170, 150, 30);

        // 将所有组件添加到面板
        jPanel.add(jl_tips);
        jPanel.add(jl_state);
        jPanel.add(jl_warm);
        jPanel.add(jl_select);
        jPanel.add(jl_type);
        jPanel.add(jcb_type);
        jPanel.add(jl_select_type);
        jPanel.add(jcb_select_type);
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
                    System.out.println("USP");
                    uspThread = new GaussianUSP();
                    uspThread.setMouseType(mouseType);
                    uspThread.start();
                } else if (select == 1 && knifeThread == null) {
                    // 快刀模式
                    System.out.println("快刀");
                    knifeThread = new Knife();
                    knifeThread.setMouseType(mouseType);
                    knifeThread.start();
                }
            } else if (mouseType == MouseType.SIDE && e.getButton() == NativeMouseEvent.BUTTON5 && pThread == null) {
                // 侧键模式 + 侧键5按下：启动炼狱宏
                System.out.println("侧键");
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
                System.out.println("开关已经打开");
                updateResult("运行状态：已开启");
            } else {
                // 关闭开关的同时停掉所有正在运行的宏，保证"已关闭"状态名副其实
                stopAllMacros();
                System.out.println("开关已经关闭");
                updateResult("运行状态：已关闭");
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
     * 更新状态标签的文本和颜色。
     * - "运行状态：已关闭" → 红色
     * - 其他（已开启） → 绿色
     *
     * @param result 状态文本
     */
    private static void updateResult(String result) {
        if (result.equals("运行状态：已关闭")) {
            jl_state.setForeground(Color.red);
        } else {
            jl_state.setForeground(Color.green);
        }
        jl_state.setText(result);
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
     * 同时将选择保存到配置文件（保存失败仅记录日志，不影响主题生效）。
     *
     * @param theme 目标主题类型
     */
    private void switchTheme(ThemeType theme) {
        if (theme == null) {
            theme = ThemeType.FlatGitHubIJTheme;
        }
        logger.info("切换主题: " + theme);
        configBean.setThemeType(theme);
        try {
            GsonUtils.write(fileName, configBean);
        } catch (IOException ex) {
            logger.error("保存主题配置失败: " + fileName, ex);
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
