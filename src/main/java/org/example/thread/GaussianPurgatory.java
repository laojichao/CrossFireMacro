package org.example.thread;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.example.bean.MouseType;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

/**
 * 高斯分布炼狱宏线程。
 * 通过高斯（正态）分布随机延迟模拟人类点击节奏，实现炼狱武器的快速连发。
 *
 * 工作模式：
 * - SIDE 模式：通过鼠标左键（BUTTON1）模拟开火，适用于侧键触发
 * - LEFT 模式：通过键盘 K 键模拟开火（需在游戏内将开火键改为 K）
 *
 * 高斯分布参数：
 * - 按下均值 150ms，标准差 10ms（模拟扣住扳机的时间，对应 rightMean）
 * - 释放均值 30ms，标准差 6ms（模拟松开扳机的时间，对应 leftMean）
 *
 * @author lao
 * @since 2023/11/28
 */
public class GaussianPurgatory extends Macro implements Parameter {
    private static final Logger logger = LogManager.getLogger(GaussianPurgatory.class);

    /**
     * 构造方法，初始化炼狱模式的高斯分布参数。
     * 按下阶段：均值 150ms，标准差 10ms（rightMean）
     * 释放阶段：均值 30ms，标准差 6ms（leftMean）
     */
    public GaussianPurgatory() {
        super();
        leftMean = 30;
        leftStdDev = 6;
        rightMean = 150;
        rightStdDev = 10;
    }

    /**
     * 宏主循环。
     * 循环执行"按下 → 随机延迟 → 释放 → 随机延迟"，直到 isStop 被置位；
     * 停止信号在每轮循环结束后生效，进行中的按下-释放动作会完整执行。
     * SIDE 模式模拟鼠标左键，LEFT 模式模拟键盘 K 键。
     */
    @Override
    public synchronized void run() {
        logger.info("-------------------炼狱--------------------");
        if (mouseType == MouseType.SIDE) {
            // 侧键模式：模拟鼠标左键点击
            while (!isStop) {
                logger.debug("-------------------侧键炼狱--------------------");
                // 按下鼠标左键
                robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
                // 按下阶段延迟（高斯随机，模拟扣扳机时长）
                down = (int) rGenerator.nextGaussian(rightMean, rightStdDev);
                safeDelay(down);
                // 释放鼠标左键
                robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
                // 释放阶段延迟（高斯随机，模拟松扳机时长）
                up = (int) rGenerator.nextGaussian(leftMean, leftStdDev);
                safeDelay(up);
            }
        } else {
            // 左键模式：模拟键盘 K 键（需游戏内改开火键为 K）
            logger.info("-------------------左键炼狱--------------------");
            while (!isStop) {
                // 按下 K 键（模拟开火）
                robot.keyPress(KeyEvent.VK_K);
                // 按下阶段延迟（高斯随机，模拟扣扳机时长）
                down = (int) rGenerator.nextGaussian(rightMean, rightStdDev);
                safeDelay(down);

                // 释放 K 键
                robot.keyRelease(KeyEvent.VK_K);
                // 释放阶段延迟（高斯随机，模拟松扳机时长）
                up = (int) rGenerator.nextGaussian(leftMean, leftStdDev);
                safeDelay(up);
            }
        }
    }

    /**
     * 动态调整高斯分布参数。
     * 根据输入范围自动计算均值和标准差：mean = (start + end) / 2，stddev = (end - mean) / 3
     * 注意：本类中按下时长由 rightMean 驱动、释放间隔由 leftMean 驱动，
     * 因此 p*（按下阶段）映射到 right*，r*（释放阶段）映射到 left*。
     *
     * @param pStart 按下阶段延迟范围起始值
     * @param pEnd   按下阶段延迟范围结束值
     * @param rStart 释放阶段延迟范围起始值
     * @param rEnd   释放阶段延迟范围结束值
     */
    @Override
    public void setParameters(int pStart, int pEnd, int rStart, int rEnd) {
        this.rightMean = (pStart + pEnd) / 2;
        this.rightStdDev = (pEnd - this.rightMean) / 3;
        this.leftMean = (rStart + rEnd) / 2;
        this.leftStdDev = (rEnd - this.leftMean) / 3;
    }
}
