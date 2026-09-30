package org.example.bean;

/**
 * 鼠标移动偏移量实体类。
 * 用于压枪（Press）宏，表示一次鼠标移动操作的增量参数：
 * - x：水平方向偏移量（像素）
 * - y：垂直方向偏移量（像素，正值向下）
 * - delay：本次移动后的等待时间（毫秒）
 *
 * 在 Press 线程中，偏移量会被累加为绝对坐标后使用 Robot.mouseMove() 移动鼠标。
 *
 * @author Administrator
 * @since 2024/1/13
 */
public class Offset {

    /** 水平方向偏移量（像素） */
    private int x;

    /** 垂直方向偏移量（像素，正值向下移动） */
    private int y;

    /** 移动后等待延迟时间（毫秒） */
    private int delay;

    /**
     * 构造方法
     *
     * @param x     水平偏移量
     * @param y     垂直偏移量
     * @param delay 延迟时间（毫秒）
     */
    public Offset(int x, int y, int delay) {
        this.x = x;
        this.y = y;
        this.delay = delay;
    }

    /**
     * 获取水平方向偏移量
     *
     * @return 水平偏移量（像素）
     */
    public int getX() {
        return x;
    }

    /**
     * 设置水平方向偏移量
     *
     * @param x 水平偏移量（像素）
     */
    public void setX(int x) {
        this.x = x;
    }

    /**
     * 获取垂直方向偏移量
     *
     * @return 垂直偏移量（像素，正值向下）
     */
    public int getY() {
        return y;
    }

    /**
     * 设置垂直方向偏移量
     *
     * @param y 垂直偏移量（像素，正值向下）
     */
    public void setY(int y) {
        this.y = y;
    }

    /**
     * 获取移动后的等待延迟
     *
     * @return 延迟时间（毫秒）
     */
    public int getDelay() {
        return delay;
    }

    /**
     * 设置移动后的等待延迟
     *
     * @param delay 延迟时间（毫秒）
     */
    public void setDelay(int delay) {
        this.delay = delay;
    }

    /**
     * 返回偏移量的调试字符串表示
     *
     * @return 形如 Offset{x=0, y=10, delay=10} 的字符串
     */
    @Override
    public String toString() {
        return "Offset{" +
                "x=" + x +
                ", y=" + y +
                ", delay=" + delay +
                '}';
    }
}
