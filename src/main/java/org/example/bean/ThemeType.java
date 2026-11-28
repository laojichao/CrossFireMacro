package org.example.bean;

/**
 * FlatLaf IntelliJ 主题类型枚举。
 * 列出了应用程序支持的全部 17 种 FlatLaf IntelliJ 风格主题，
 * 用户可通过菜单栏"主题"菜单切换界面外观。
 *
 * 每个枚举值携带一个中文显示名，用于菜单项展示；
 * Gson 序列化/反序列化基于 name()，不受 displayName 影响。
 *
 * @author lao
 * @since 2024/1/12
 */
public enum ThemeType {
    /** Arc Dark 暗色主题 */
    FlatArcDarkIJTheme("Arc 暗色"),
    /** Atom One Dark 暗色主题 */
    FlatAtomOneDarkIJTheme("Atom One 暗色"),
    /** Atom One Light 亮色主题 */
    FlatAtomOneLightIJTheme("Atom One 亮色"),
    /** Dracula 暗色主题 */
    FlatDraculaIJTheme("Dracula 暗色"),
    /** GitHub 亮色主题 */
    FlatGitHubIJTheme("GitHub 亮色"),
    /** GitHub Dark 暗色主题 */
    FlatGitHubDarkIJTheme("GitHub 暗色"),
    /** Light Owl 亮色主题 */
    FlatLightOwlIJTheme("Light Owl 亮色"),
    /** Material Darker 暗色主题 */
    FlatMaterialDarkerIJTheme("Material Darker"),
    /** Material Deep Ocean 深海暗色主题 */
    FlatMaterialDeepOceanIJTheme("Material Deep Ocean"),
    /** Material Lighter 亮色主题 */
    FlatMaterialLighterIJTheme("Material Lighter"),
    /** Material Oceanic 海洋暗色主题 */
    FlatMaterialOceanicIJTheme("Material Oceanic"),
    /** Material Palenight 暮色主题 */
    FlatMaterialPalenightIJTheme("Material Palenight"),
    /** Monokai Pro 暗色主题 */
    FlatMonokaiProIJTheme("Monokai Pro"),
    /** Moonlight 月光暗色主题 */
    FlatMoonlightIJTheme("Moonlight 暗色"),
    /** Night Owl 夜猫暗色主题 */
    FlatNightOwlIJTheme("Night Owl 暗色"),
    /** Solarized Dark 暗色主题 */
    FlatSolarizedDarkIJTheme("Solarized 暗色"),
    /** Solarized Light 亮色主题 */
    FlatSolarizedLightIJTheme("Solarized 亮色");

    /** 菜单中展示的中文显示名 */
    private final String displayName;

    /**
     * 构造方法
     *
     * @param displayName 菜单中展示的中文显示名
     */
    ThemeType(String displayName) {
        this.displayName = displayName;
    }

    /**
     * 获取菜单展示用的中文显示名
     *
     * @return 中文显示名
     */
    public String getDisplayName() {
        return displayName;
    }
}
