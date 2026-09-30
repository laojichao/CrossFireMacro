package org.example.thread;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.example.bean.MouseType;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

/**
 * 炼狱快刀宏线程。
 * 实现快速切换近战攻击和射击的连招宏，操作顺序为：
 * 1. 鼠标右键（BUTTON3）按下 → 短延迟（9~11ms）→ 释放 → 长延迟（279~281ms）
 *    即近战挥刀动作
 * 2. 鼠标左键（BUTTON1）或键盘 K 键按下 → 短延迟（9~11ms）→ 释放 → 短延迟（9~11ms）
 *    即射击动作
 * 两个动作循环交替执行，实现"快刀"连招效果。
 *
 * 注意：近战动作模拟的右键（BUTTON3）会被全局钩子收到，Main 中在快刀运行期间
 * 必须忽略右键开关切换，否则宏会把自己关闭。
 *
 * 工作模式：
 * - SIDE 模式：射击使用鼠标左键（BUTTON1）
 * - LEFT 模式：射击使用键盘 K 键（需游戏内改开火键为 K）
 * 延迟使用均匀随机分布（非高斯），范围 [9, 11] 和 [279, 281] 毫秒。
 *
 * @author lao
 * @since 2023/11/26
 */
public class Knife extends Macro {
    private static final Logger logger = LogManager.getLogger(Knife.class);

    /** 构造方法，调用父类初始化 Robot 和随机数生成器 */
    public Knife() {
        super();
    }

    /**
     * 宏主循环。
     * 循环交替执行"近战挥刀"与"射击"两个动作，直到 isStop 被置位；
     * 停止信号在每轮循环结束后生效。近战始终模拟鼠标右键（BUTTON3），
     * 射击动作 SIDE 模式模拟鼠标左键、LEFT 模式模拟键盘 K 键。
     */
    @Override
    public synchronized void run() {
        logger.info("-------------------炼狱快刀-K-------------------");
        if (mouseType == MouseType.SIDE) {
            // 侧键模式：近战用右键，射击用左键
            while (!isStop) {
                // --- 近战攻击（右键按下 9~11ms 后释放，再等待 279~281ms 完成挥刀） ---
                down = rGenerator.nextInt(9, 11);
                robot.mousePress(InputEvent.BUTTON3_DOWN_MASK);
                safeDelay(down);
                up = rGenerator.nextInt(279, 281);
                robot.mouseRelease(InputEvent.BUTTON3_DOWN_MASK);
                safeDelay(up);

                // --- 射击（左键按下 9~11ms 后释放，再等待 9~11ms 进入下一轮） ---
                down = rGenerator.nextInt(9, 11);
                robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
                safeDelay(down);
                up = rGenerator.nextInt(9, 11);
                robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
                safeDelay(up);
            }
        } else {
            // 左键模式：近战用右键，射击用 K 键
            while (!isStop) {
                // --- 近战攻击（右键按下 9~11ms 后释放，再等待 279~281ms 完成挥刀） ---
                down = rGenerator.nextInt(9, 11);
                robot.mousePress(InputEvent.BUTTON3_DOWN_MASK);
                safeDelay(down);
                up = rGenerator.nextInt(279, 281);
                robot.mouseRelease(InputEvent.BUTTON3_DOWN_MASK);
                safeDelay(up);

                // --- 射击（K 键按下 9~11ms 后释放，再等待 9~11ms 进入下一轮） ---
                down = rGenerator.nextInt(9, 11);
                robot.keyPress(KeyEvent.VK_K);
                safeDelay(down);
                up = rGenerator.nextInt(9, 11);
                robot.keyRelease(KeyEvent.VK_K);
                safeDelay(up);
            }
        }
    }
}
