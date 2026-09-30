package org.example.bean;

/**
 * 鼠标按钮类型枚举。
 * 定义了触发宏功能的鼠标按钮类型：
 * - SIDE：鼠标侧键（BUTTON4/BUTTON5）
 * - LEFT：鼠标左键（BUTTON1，需将游戏开火键改为K键）
 * - RIGHT：鼠标右键（预留，当前未使用）
 * - CENTER：鼠标中键（预留，当前未使用）
 *
 * @author lao
 * @since 2024/1/12
 */
public enum MouseType {
    /** 鼠标侧键模式 */
    SIDE,
    /** 鼠标左键模式（需配合游戏内改键） */
    LEFT,
    /** 鼠标右键（预留） */
    RIGHT,
    /** 鼠标中键（预留） */
    CENTER;
}
