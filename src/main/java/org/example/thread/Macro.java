package org.example.thread;

import org.apache.commons.math3.random.RandomDataGenerator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.example.bean.MouseType;

import java.awt.*;

/**
 * 宏线程抽象基类。
 * 封装了所有宏线程（炼狱、USP、快刀）的公共属性和行为：
 * - Robot 实例：用于模拟鼠标/键盘操作
 * - 高斯分布参数：控制按下和释放的延迟均值/标准差，模拟人类操作节奏
 * - RandomDataGenerator：Apache Commons Math3 提供的高斯随机数生成器
 * - isStop 标志：线程安全的停止信号（volatile 保证跨线程可见性）
 * - mouseType：当前鼠标触发模式（侧键/左键）
 *
 * 生命周期：Main 在触发键按下时创建宏实例并调用 start()，run() 由子类实现；
 * 触发键释放（或总开关关闭）时调用 stopMacro()，循环检测到 isStop 后退出。
 *
 * @author lao
 * @since 2024/1/12
 */
public class Macro extends Thread {

    private static final Logger logger = LogManager.getLogger(Macro.class);

    /** Java Robot 实例，用于模拟鼠标点击和键盘按键 */
    protected Robot robot;

    /** 线程停止标志，volatile 确保主线程修改后子线程立即可见 */
    protected volatile boolean isStop;

    /** 按下阶段延迟均值（毫秒） */
    protected int leftMean;

    /** 按下阶段延迟标准差（毫秒） */
    protected int leftStdDev;

    /** 释放阶段延迟均值（毫秒） */
    protected int rightMean;

    /** 释放阶段延迟标准差（毫秒） */
    protected int rightStdDev;

    /** 当前按下延迟值（毫秒），由高斯分布随机生成 */
    protected int down;

    /** 当前释放延迟值（毫秒），由高斯分布随机生成 */
    protected int up;

    /** Apache Commons Math3 高斯随机数生成器 */
    protected RandomDataGenerator rGenerator;

    /** 鼠标触发模式：SIDE=侧键，LEFT=左键 */
    protected MouseType mouseType;

    /**
     * 构造方法，初始化 Robot 和默认高斯分布参数。
     * 默认参数适用于炼狱模式，子类可在构造方法中覆盖。
     */
    public Macro() {
        rGenerator = new RandomDataGenerator();
        isStop = false;
        leftMean = 30;
        leftStdDev = 6;
        rightMean = 150;
        rightStdDev = 10;
        down = 0;
        up = 0;
        mouseType = MouseType.SIDE;
        try {
            robot = new Robot();
        } catch (AWTException e) {
            throw new RuntimeException(e);
        }
        logger.info("初始化成功");
    }

    /**
     * 停止宏线程的执行。
     * 设置 isStop 标志为 true，子类 run() 循环检测到后退出。
     */
    public void stopMacro() {
        isStop = true;
        logger.info("停止宏");
    }

    /**
     * 设置鼠标触发模式
     *
     * @param mouseType 鼠标按钮类型（SIDE 或 LEFT）
     */
    public void setMouseType(MouseType mouseType) {
        this.mouseType = mouseType;
    }

    /**
     * 安全延迟。
     * 高斯分布抽样理论上可能产生负值，Robot.delay 对负数会抛出 IllegalArgumentException，
     * 导致宏线程中途死亡、模拟按键停留在按下状态，这里将负值钳制为 0。
     *
     * @param ms 延迟毫秒数
     */
    protected void safeDelay(int ms) {
        robot.delay(Math.max(0, ms));
    }
}
