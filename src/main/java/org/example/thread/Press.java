package org.example.thread;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.example.bean.Offset;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 压枪宏线程。
 * 通过预定义的鼠标偏移量列表，沿指定路径持续移动鼠标来补偿武器后坐力。
 *
 * 工作原理：
 * 1. 构造时接收 Offset 列表（增量偏移量），累加为绝对坐标序列
 * 2. 循环遍历坐标序列，使用 Robot.mouseMove() 移动鼠标到每个坐标点
 * 3. 每次移动后按 Offset.delay 等待指定时间
 * 4. 外层循环不断重复，直到 isStop 标志被设置
 *
 * 注意：偏移量列表中的 (x, y) 为增量值，构造方法中会从鼠标当前位置开始累加为绝对坐标。
 * 默认屏幕分辨率为 1920x1080（用于偏移量累加的起始位置）。
 *
 * @author lao
 * @since 2023/12/10
 */
public class Press extends Thread {

    private static final Logger logger = LogManager.getLogger(Press.class);

    /** Java Robot 实例，用于模拟鼠标移动（在 run() 中初始化） */
    private Robot robot;

    /** 线程停止标志，volatile 确保跨线程可见性 */
    private volatile boolean isStop = false;

    /** 绝对坐标偏移量列表（构造时由增量累加生成） */
    private List<Offset> offsetList = new ArrayList<>();

    /** 鼠标起始 X 坐标（默认屏幕中心 1920/2） */
    private int xCurent = 1920 / 2;

    /** 鼠标起始 Y 坐标（默认屏幕中心 1080/2） */
    private int yCurent = 1080 / 2;

    /**
     * 停止压枪宏线程。
     * 设置 isStop 标志，移动循环检测到后退出（进行中的单步移动会完整执行）。
     */
    public void stopMacro() {
        isStop = true;
    }

    /**
     * 构造方法。
     * 将增量偏移量列表转换为从当前鼠标位置开始的绝对坐标序列。
     *
     * @param offsetList 增量偏移量列表（x, y 为每次移动的增量）
     * @param xCurent    鼠标按下时的 X 坐标
     * @param yCurent    鼠标按下时的 Y 坐标
     */
    public Press(List<Offset> offsetList, int xCurent, int yCurent) {
        this.xCurent = xCurent;
        this.yCurent = yCurent;
        setOffsetList(offsetList);
    }

    /**
     * 将增量偏移量列表转换为绝对坐标列表。
     * 从起始坐标 (xCurent, yCurent) 开始，依次累加每个 Offset 的 x/y 偏移量，
     * 生成一系列绝对坐标点，供 run() 方法中的 mouseMove() 使用。
     *
     * @param offsetList 增量偏移量列表
     */
    private void setOffsetList(List<Offset> offsetList) {
        int x = xCurent;
        int y = yCurent;
        List<Offset> oList = new ArrayList<>();
        for (Offset offset : offsetList) {
            x += offset.getX();
            y += offset.getY();
            oList.add(new Offset(x, y, offset.getDelay()));
        }
        this.offsetList = oList;
    }

    /**
     * 压枪主循环。
     * 反复沿绝对坐标序列移动鼠标并按各点的 delay 停顿，路径走完后从头开始，
     * 形成持续向下拉枪口补偿后坐力的效果，直到 isStop 被置位。
     */
    @Override
    public synchronized void run() {
        logger.info("----------------Press Start------------------");
        try {
            robot = new Robot();
        } catch (AWTException e) {
            throw new RuntimeException(e);
        }
        logger.debug("压枪路径坐标点数={}", offsetList.size());
        // 循环遍历坐标序列，直到收到停止信号
        while (!isStop) {
            for (Offset offset : offsetList) {
                // 每步移动前检查停止信号，收到后立即跳出
                if (isStop) break;
                logger.debug("当前坐标={},{}", offset.getX(), offset.getY());
                robot.mouseMove(offset.getX(), offset.getY());
                robot.delay(offset.getDelay());
            }
        }
        logger.info("--------------Press End--------------------");
    }
}
