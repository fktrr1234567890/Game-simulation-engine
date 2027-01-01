package com.gamesim.engine.env;

/** 一个「游戏环境包」：对应一台设备 + 一个系统，用来跑这一类游戏。 */
public final class EnvPack {

    /** 环境包里的文件（都在 envs/<id>/ 目录下，同一个包多文件一起下）。 */
    public static final String FILE_PACK = "pack.json";
    public static final String FILE_README = "README.md";
    public static final String FILE_LAUNCH = "launch.json";

    private static final String BASE =
            "https://raw.githubusercontent.com/fktrr1234567890/Game-simulation-engine/main/envs/";

    /** 包标识，同时是仓库里 envs/<id>/ 的目录名。 */
    public final String id;
    /** 设备类型：pc / phone。 */
    public final String device;
    /** 目标系统名，例如「Windows 10」「Android 11 - 15」。 */
    public final String system;
    /** 环境包名称。 */
    public final String title;
    /** 一句话说明。 */
    public final String desc;
    /** 这个环境主要能跑哪些游戏（展示用）。 */
    public final String[] games;

    public EnvPack(String id, String device, String system, String title, String desc,
                   String[] games) {
        this.id = id;
        this.device = device;
        this.system = system;
        this.title = title;
        this.desc = desc;
        this.games = games;
    }

    /** 这个包要下的文件清单（按顺序下）。 */
    public String[] files() {
        return new String[]{FILE_PACK, FILE_LAUNCH, FILE_README};
    }

    public String urlOf(String fileName) {
        return BASE + id + "/" + fileName;
    }
}
