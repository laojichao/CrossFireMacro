package org.example.bean;

/**
 * 应用程序配置实体类。
 * 用于持久化用户设置到 config.json 文件，包含以下配置项：
 * - 鼠标触发类型（侧键/左键）
 * - 子功能选择（USP/快刀）
 * - 界面主题类型
 *
 * @author lao
 * @since 2023/12/4
 */
public class Config {

    /** 鼠标触发类型：SIDE=侧键模式，LEFT=左键模式 */
    private MouseType type;

    /** 子功能选择索引：0=USP，1=炼狱快刀 */
    private int selected;

    /** 当前界面主题类型 */
    private ThemeType themeType;

    /**
     * 无参构造方法。
     * Gson 反序列化优先使用无参构造，JSON 中缺失的字段会保留这里的默认值，
     * 避免字段为 null 导致运行期 NPE。
     */
    public Config() {
        this(MouseType.SIDE, 0, ThemeType.FlatGitHubIJTheme);
    }

    /**
     * 全参构造方法
     *
     * @param type      鼠标触发类型
     * @param selected  子功能选择索引
     * @param themeType 界面主题类型
     */
    public Config(MouseType type, int selected, ThemeType themeType) {
        this.type = type;
        this.selected = selected;
        this.themeType = themeType;
    }

    /**
     * 获取子功能选择索引
     *
     * @return 0=USP，1=炼狱快刀
     */
    public int getSelected() {
        return selected;
    }

    /**
     * 设置子功能选择索引
     *
     * @param selected 0=USP，1=炼狱快刀
     */
    public void setSelected(int selected) {
        this.selected = selected;
    }

    /**
     * 获取鼠标触发类型
     *
     * @return SIDE=侧键模式，LEFT=左键模式
     */
    public MouseType getType() {
        return type;
    }

    /**
     * 设置鼠标触发类型
     *
     * @param type SIDE=侧键模式，LEFT=左键模式
     */
    public void setType(MouseType type) {
        this.type = type;
    }

    /**
     * 获取当前界面主题类型
     *
     * @return FlatLaf 主题枚举值
     */
    public ThemeType getThemeType() {
        return themeType;
    }

    /**
     * 设置当前界面主题类型
     *
     * @param themeType FlatLaf 主题枚举值
     */
    public void setThemeType(ThemeType themeType) {
        this.themeType = themeType;
    }
}
