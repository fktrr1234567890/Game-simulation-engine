package com.gamesim.engine.env;

/** 一个「游戏环境包」：对应一台设备 + 一个系统，用来跑这一类游戏。 */
public final class EnvPack {

    /** 包标识，同时是仓库里 envs/<id>/pack.json 的目录名。 */
    public final String id;
    /** 设备类型：pc / phone。 */
    public final String device;
    /** 目标系统名，例如「Windows 10 / 11」「Android 11 - 15」。 */
    public final String system;
    /** 环境包名称，例如「经典单机游戏运行环境」。 */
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

    public String downloadUrl() {
        return "https://raw.githubusercontent.com/fktrr1234567890/Game-simulation-engine/main/envs/"
                + id + "/pack.json";
    }
}
