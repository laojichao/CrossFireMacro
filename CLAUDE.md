# CrossFireMacro

## 项目概述
基于 Java Swing 的穿越火线 (CrossFire) 游戏宏工具，CFPurgatory 的 Java 前身。提供炼狱快速连点、USP 快速射击、快速切刀、后坐力补偿等功能，支持 17 种 FlatLaf 主题切换。

## 技术栈
- **语言**: Java 8
- **GUI**: Swing + FlatLaf (17 种主题)
- **全局钩子**: JNativeHook 2.2.2
- **JSON**: Gson
- **数学**: commons-math3 (高斯随机)
- **日志**: Log4j
- **构建**: Maven

## 项目结构
```
src/main/java/org/example/
├── Main.java              # 主窗口，完整 GUI、事件处理、主题切换、系统托盘
├── thread/
│   ├── GaussianPurgatory  # 炼狱模式宏线程
│   ├── GaussianUSP        # USP 手枪宏线程
│   ├── Knife              # 快速切刀宏线程
│   └── Press              # 后坐力补偿宏线程
└── bean/
    ├── Config             # 配置类
    ├── MouseType          # 鼠标类型枚举
    ├── Offset             # 偏移量
    └── ThemeType          # 主题类型枚举
```

## 核心功能
- 炼狱武器快速连点 (高斯随机延迟)
- USP 手枪快速射击
- 快速切刀
- 后坐力补偿 (按压射击 + 偏移移动)
- 17 种 FlatLaf 主题切换
- 系统托盘支持
- JSON 配置持久化

## 开发注意事项
- JNativeHook 全局输入钩子需要系统级权限
- UI 使用 GridBagLayout 自适应布局，窗口尺寸由 pack() 按内容确定；不要引入绝对定位（setBounds）
- 界面颜色必须使用 FlatLaf 主题感知色键（如 Actions.Red/Green、Label.disabledForeground），不要硬编码 RGB；新增状态色需考虑与背景的对比度（参考 Main.ensureContrast）
- 配置通过 Gson 持久化到本地 JSON 文件
- commons-math3 提供高斯分布随机数
