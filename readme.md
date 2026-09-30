# CrossFireMacro

基于 Java Swing 的穿越火线 (CrossFire) 游戏宏工具，CFPurgatory 的 Java 前身。

![风险提示](https://img.shields.io/badge/%E9%A3%8E%E9%99%A9%E6%8F%90%E7%A4%BA-%E9%BC%A0%E6%A0%87%E5%AE%8F%E6%9C%89%E9%A3%8E%E9%99%A9%EF%BC%8C%E4%BD%BF%E7%94%A8%E8%AF%B7%E8%B0%A8%E6%85%8E-red)

## 功能

- 炼狱武器快速连点（高斯随机延迟模拟人工点击节奏）
- USP 手枪快速射击
- 快速切刀连招（近战 + 射击交替）
- 后坐力补偿（压枪路径）
- 17 种 FlatLaf 主题切换、系统托盘、JSON 配置持久化

## 使用方法

1. 使用 IDEA 打开项目，运行 `Main`
2. 鼠标滚轮按下开启/关闭宏总开关
3. 版本选择：侧键炼狱 / 左键炼狱（需在游戏内将开火键改为 K），二者只生效一个
4. 侧键选择：USP 或 炼狱快刀

## 技术栈

Java 8 · Swing + FlatLaf · JNativeHook · Gson · commons-math3 · Log4j2 · Maven

## 项目结构

```
src/main/java/org/example/
├── Main.java        # 主窗口：GUI、全局钩子事件处理、主题切换、系统托盘
├── thread/          # 宏线程：炼狱、USP、快刀、压枪
├── bean/            # 配置实体与枚举
└── util/            # Gson JSON 工具
```

## 说明

- 项目旨在学习鼠标宏的基本原理，使用宏有封号风险，请谨慎
- 全局输入钩子依赖 JNativeHook，需要系统级权限
- 旧版代码（`org.ia0l6` 包）保留在 git 历史中，可按提交 `b13d037` 查阅
