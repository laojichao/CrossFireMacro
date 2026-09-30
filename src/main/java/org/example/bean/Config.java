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

    public int getSelected() {
        return selected;
    }

    public void setSelected(int selected) {
        this.selected = selected;
    }

    public MouseType getType() {
        return type;
    }

    public void setType(MouseType type) {
        this.type = type;
    }

    public ThemeType getThemeType() {
        return themeType;
    }

    public void setThemeType(ThemeType themeType) {
        this.themeType = themeType;
    }
}
