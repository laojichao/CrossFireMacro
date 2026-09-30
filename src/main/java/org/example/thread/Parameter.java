package org.example.thread;

/**
 * 宏参数调节接口。
 * 允许在运行时动态调整高斯分布的延迟参数，
 * 参数含义为按下和释放两个阶段的延迟范围。
 *
 * @author lao
 * @since 2024/1/12
 */
public interface Parameter {

    /**
     * 设置高斯分布延迟参数。
     * 内部会根据范围计算均值和标准差：mean = (start + end) / 2，stddev = (end - mean) / 3
     *
     * @param pStart 按下阶段延迟范围起始值（毫秒）
     * @param pEnd   按下阶段延迟范围结束值（毫秒）
     * @param rStart 释放阶段延迟范围起始值（毫秒）
     * @param rEnd   释放阶段延迟范围结束值（毫秒）
     */
    void setParameters(int pStart, int pEnd, int rStart, int rEnd);
}
