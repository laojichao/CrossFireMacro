package org.example.thread;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.example.bean.MouseType;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

/**
 * 高斯分布 USP 宏线程。
 * 针对 USP 手枪优化的高斯分布快速点击宏，延迟参数比炼狱模式更短，
 * 适合 USP 半自动手枪的快速连射节奏。
 *
 * 工作模式：
 * - SIDE 模式：通过鼠标左键（BUTTON1）模拟开火
 * - LEFT 模式：通过键盘 K 键模拟开火（需在游戏内将开火键改为 K）
 *
 * 高斯分布参数：
 * - 按下均值 50ms，标准差 5ms（USP 扣扳机时间较短，对应 leftMean）
 * - 释放均值 60ms，标准差 5ms（对应 rightMean）
 *
 * @author lao
 * @since 2023/11/28
 */
public class GaussianUSP extends Macro implements Parameter {
    private static final Logger logger = LogManager.getLogger(GaussianUSP.class);

    /**
     * 构造方法，初始化 USP 模式的高斯分布参数。
     * 按下阶段：均值 50ms，标准差 5ms（leftMean）
     * 释放阶段：均值 60ms，标准差 5ms（rightMean）
     */
    public GaussianUSP() {
        super();
        leftMean = 50;
        leftStdDev = 5;
        rightMean = 60;
        rightStdDev = 5;
    }

    /**
     * 动态调整高斯分布参数。
     * 根据输入范围自动计算均值和标准差：mean = (start + end) / 2，stddev = (end - mean) / 3
     * 与炼狱模式不同，本类按下时长由 leftMean 驱动，
     * 因此 p*（按下阶段）映射到 left*，r*（释放阶段）映射到 right*。
     *
     * @param pStart 按下阶段延迟范围起始值
     * @param pEnd   按下阶段延迟范围结束值
     * @param rStart 释放阶段延迟范围起始值
     * @param rEnd   释放阶段延迟范围结束值
     */
    @Override
    public void setParameters(int pStart, int pEnd, int rStart, int rEnd) {
        this.leftMean = (pStart + pEnd) / 2;
        this.leftStdDev = (pEnd - leftMean) / 3;
        this.rightMean = (rStart + rEnd) / 2;
        this.rightStdDev = (rEnd - rightMean) / 3;
    }

    /**
     * 宏主循环。
     * 与炼狱模式不同，每轮循环先抽取本次按下/释放的高斯随机延迟，
     * 再执行"按下 → 延迟 → 释放 → 延迟"，直到 isStop 被置位；
     * 停止信号在每轮循环结束后生效。SIDE 模式模拟鼠标左键，LEFT 模式模拟键盘 K 键。
     */
    @Override
    public void run() {
        logger.info("----------------高斯USP--------------------");
        if (mouseType == MouseType.SIDE) {
            // 侧键模式：模拟鼠标左键快速点击
            while (!isStop) {
                // 高斯随机延迟：按下时间
                down = (int) rGenerator.nextGaussian(leftMean, leftStdDev);
                // 高斯随机延迟：释放时间
                up = (int) rGenerator.nextGaussian(rightMean, rightStdDev);
                robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
                safeDelay(down);
                robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
                safeDelay(up);
            }
        } else {
            // 左键模式：模拟键盘 K 键快速连按
            while (!isStop) {
                // 先抽取按下/释放两个阶段的高斯随机延迟
                down = (int) rGenerator.nextGaussian(leftMean, leftStdDev);
                up = (int) rGenerator.nextGaussian(rightMean, rightStdDev);
                // 按下 K 键（模拟开火）
                robot.keyPress(KeyEvent.VK_K);
                safeDelay(down);
                // 释放 K 键
                robot.keyRelease(KeyEvent.VK_K);
                safeDelay(up);
            }
        }
    }
}
