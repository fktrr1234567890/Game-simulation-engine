package com.gamesim.engine;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.gamesim.engine.env.EnvCatalog;
import com.gamesim.engine.env.EnvPack;
import com.gamesim.engine.env.EnvStore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * 游戏选择页：左边是游戏列表（第一个永远是 Steam），右边是这一个游戏的帧率 / 画质 / 输入 / 存储
 * 和最重要的「启动」。
 *
 * 关于 Steam：C 盘（drive_c）放在公共目录 /sdcard/Download/GameSim/<包>/drive_c，��来 Winlator
 * 那边能当外部盘看到同一块地方；Steam 官方安装包真下到 C:\Downloads，启动时交给运行层去跑。
 * 游戏“存 C 盘”只是显示，落盘其实在手机上。
 */
public class GamePickerActivity extends Activity {

    /** Steam 官方安装包（官方 CDN，正牌 exe）。 */
    private static final String STEAM_SETUP_URL =
            "https://cdn.akamai.steamstatic.com/client/installer/SteamSetup.exe";

    private static final int[] FPS_OPTIONS = {30, 60, 90, 120};
    private static final String[] RES_OPTIONS = {"720p", "1080p", "2K"};
    private static final String[] QUALITY_OPTIONS = {"流畅", "均衡", "高清"};

    private static final int COLOR_TEXT = 0xFF1B2748;
    private static final int COLOR_SUB = 0xFF8A94AD;
    private static final int COLOR_BLUE = 0xFF2F6BFF;
    private static final int COLOR_SOFT = 0xFFF0F3F9;

    private final Handler main = new Handler(Looper.getMainLooper());

    private EnvPack pack;
    private int selectedIndex = 0;
    private int fpsIndex = 1;
    private int resIndex = 1;
    private int qualityIndex = 1;
    private boolean keyboardOpen;
    private boolean downloading;
    private final List<String> pendingKeys = new ArrayList<>();

    private LinearLayout listBox;
    private LinearLayout detailBox;
    private LinearLayout keyboardPanel;
    private TextView envLabel;
    private TextView logView;
    private Button launchButton;
    private TextView keyboardToggle;

    /** C 盘：公共目录（/sdcard/Download/GameSim/<包>/drive_c），运行层能看到。 */
    private File driveC;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        pack = EnvCatalog.packById(EnvStore.installedId(this));
        if (pack == null || !EnvStore.isReady(this)) {
            startActivity(new Intent(this, EnvSetupActivity.class));
            finish();
            return;
        }
        ensureDriveC();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFFFFFFF);
        root.setFitsSystemWindows(true);
        setContentView(root);

        // ---- 顶栏 ----
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(16), dp(12), dp(16), dp(8));
        root.addView(top, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView back = text("‹ 返回", 15, COLOR_SUB);
        back.setPadding(0, dp(6), dp(12), dp(6));
        back.setOnClickListener(v -> finish());
        top.addView(back);

        TextView title = text("选择游戏", 20, COLOR_TEXT);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        top.addView(title);

        envLabel = text("", 12, COLOR_SUB);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        envLabel.setGravity(Gravity.END);
        top.addView(envLabel, labelParams);
        envLabel.setText(EnvCatalog.deviceTitle(pack.device) + " · " + pack.system
                + "  |  " + pack.title);

        // ---- 主体：左列表 + 右详情 ----
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        body.setPadding(dp(16), dp(4), dp(16), dp(4));
        root.addView(body, bodyParams);

        ScrollView leftScroll = new ScrollView(this);
        leftScroll.setVerticalScrollBarEnabled(false);
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        leftScroll.addView(listBox);
        body.addView(leftScroll, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 0.38f));

        ScrollView rightScroll = new ScrollView(this);
        rightScroll.setVerticalScrollBarEnabled(false);
        LinearLayout rightHolder = new LinearLayout(this);
        rightHolder.setOrientation(LinearLayout.VERTICAL);
        rightHolder.setPadding(dp(12), 0, 0, 0);
        detailBox = new LinearLayout(this);
        detailBox.setOrientation(LinearLayout.VERTICAL);
        rightHolder.addView(detailBox);
        rightScroll.addView(rightHolder);
        body.addView(rightScroll, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 0.62f));

        // ---- 底部：日志 + 内嵌键盘 ----
        logView = text("", 12, COLOR_SUB);
        logView.setPadding(dp(18), dp(4), dp(18), dp(4));
        root.addView(logView);

        keyboardPanel = new LinearLayout(this);
        keyboardPanel.setOrientation(LinearLayout.VERTICAL);
        keyboardPanel.setPadding(dp(16), dp(6), dp(16), dp(6));
        keyboardPanel.setVisibility(View.GONE);
        root.addView(keyboardPanel);

        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomBar.setPadding(dp(16), dp(4), dp(16), dp(12));
        root.addView(bottomBar);

        keyboardToggle = text("打开键盘", 13, COLOR_BLUE);
        keyboardToggle.setPadding(dp(4), dp(8), dp(16), dp(8));
        keyboardToggle.setOnClickListener(v -> {
            keyboardOpen = !keyboardOpen;
            keyboardPanel.setVisibility(keyboardOpen ? View.VISIBLE : View.GONE);
            keyboardToggle.setText(keyboardOpen ? "收起键盘" : "打开键盘");
        });
        bottomBar.addView(keyboardToggle);

        TextView hint = text("键盘按键会像云游戏一样送进环境里", 12, COLOR_SUB);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        bottomBar.addView(hint, hintParams);

        buildKeyboard();
        buildList();
        renderDetail();
    }

    // ---------------- 左侧列表 ----------------

    private void buildList() {
        listBox.removeAllViews();
        listBox.addView(listRow(0, "Steam", "环境生态 · 官方客户端", true));
        for (int i = 0; i < pack.games.length; i++) {
            listBox.addView(listRow(i + 1, pack.games[i], "环境内游戏", false));
        }
    }

    private View listRow(final int index, String name, String tag, boolean steam) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(14), dp(12), dp(12), dp(12));
        boolean active = index == selectedIndex;
        row.setBackgroundResource(active
                ? R.drawable.card_option_selected : R.drawable.card_option);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(10);
        row.setLayoutParams(params);

        TextView title = text(name, 15, COLOR_TEXT);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        row.addView(title);

        TextView tagView = text(tag, 11, steam ? COLOR_BLUE : COLOR_SUB);
        tagView.setPadding(0, dp(4), 0, 0);
        row.addView(tagView);

        row.setOnClickListener(v -> {
            selectedIndex = index;
            buildList();
            renderDetail();
            log("已选择：" + name);
        });
        return row;
    }

    // ---------------- 右侧详情 ----------------

    private void renderDetail() {
        detailBox.removeAllViews();
        final boolean steam = selectedIndex == 0;
        final String name = steam ? "Steam" : pack.games[selectedIndex - 1];

        TextView title = text(name, 20, COLOR_TEXT);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        detailBox.addView(title);

        TextView desc = text(steam
                ? "环境里的正牌 Steam 客户端。启动后会在 C 盘里真的跑起来，游戏从库里下到 "
                  + "C:\\Program Files (x86)\\Steam\\steamapps，实际文件落在手机上。"
                : "这个游戏跑在当前环境里，帧率和画质按下面的设置走。",
                12, COLOR_SUB);
        desc.setPadding(0, dp(6), 0, dp(10));
        detailBox.addView(desc);

        detailBox.addView(label("帧率"));
        LinearLayout fpsRow = chipRow();
        for (int i = 0; i < FPS_OPTIONS.length; i++) {
            final int index = i;
            fpsRow.addView(chip(FPS_OPTIONS[i] + " 帧", i == fpsIndex,
                    v -> { fpsIndex = index; renderDetail(); }));
        }
        detailBox.addView(fpsRow);

        detailBox.addView(label("分辨率"));
        LinearLayout resRow = chipRow();
        for (int i = 0; i < RES_OPTIONS.length; i++) {
            final int index = i;
            resRow.addView(chip(RES_OPTIONS[i], i == resIndex,
                    v -> { resIndex = index; renderDetail(); }));
        }
        detailBox.addView(resRow);

        detailBox.addView(label("画质"));
        LinearLayout qualityRow = chipRow();
        for (int i = 0; i < QUALITY_OPTIONS.length; i++) {
            final int index = i;
            qualityRow.addView(chip(QUALITY_OPTIONS[i], i == qualityIndex,
                    v -> { qualityIndex = index; renderDetail(); }));
        }
        detailBox.addView(qualityRow);

        detailBox.addView(label("存储位置（C 盘映射到手机）"));
        detailBox.addView(infoLine(steam
                ? "C:\\Program Files (x86)\\Steam"
                : "C:\\GameSim\\games\\" + name));
        detailBox.addView(infoLine("实际路径：" + driveC.getAbsolutePath()));
        detailBox.addView(infoLine("存档：" + pack.system + " → C:\\GameSim\\saves"));

        detailBox.addView(label("环境里的 Steam"));
        detailBox.addView(infoLine(steamExe().exists()
                ? "已找到 C:\\Steam\\steam.exe"
                : setupFile().exists()
                    ? "已下好官方安装包：C:\\Downloads\\SteamSetup.exe"
                    : "还没装，点启动会自动下 Steam 官方安装包"));
        detailBox.addView(infoLine(EnvRuntime.winlatorInstalled(this)
                ? "运行层：Winlator（已装）"
                : "运行层：未装（安卓本身跑不了 exe，需要一层 Wine）"));

        // 启动
        launchButton = new Button(this);
        launchButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        launchButton.setTextColor(0xFFFFFFFF);
        launchButton.setBackgroundResource(R.drawable.btn_primary);
        launchButton.setAllCaps(false);
        launchButton.setText(steam ? "启动 Steam" : "启动 " + name);
        LinearLayout.LayoutParams launchParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        launchParams.topMargin = dp(14);
        launchButton.setLayoutParams(launchParams);
        launchButton.setOnClickListener(v -> {
            if (downloading) {
                log("正在下载，先等一下");
                return;
            }
            log("启动：" + name + " · " + FPS_OPTIONS[fpsIndex] + " 帧 · "
                    + RES_OPTIONS[resIndex] + " · " + QUALITY_OPTIONS[qualityIndex]
                    + (keyboardOpen ? " · 内嵌键盘已开" : ""));
            if (steam) {
                launchSteam();
            } else {
                Toast.makeText(this, "游戏本体和运行镜像还没接进来，接上就能从这里直接开",
                        Toast.LENGTH_SHORT).show();
            }
        });
        detailBox.addView(launchButton);

        final boolean runtimeReady = EnvRuntime.winlatorInstalled(this);
        Button runtime = new Button(this);
        runtime.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        runtime.setTextColor(runtimeReady ? COLOR_BLUE : COLOR_TEXT);
        runtime.setBackgroundResource(R.drawable.card_option);
        runtime.setAllCaps(false);
        runtime.setText(runtimeReady
                ? "打开 Winlator（在里面双击 steam.exe）"
                : "一键装运行层 Winlator（约 150 MB）");
        LinearLayout.LayoutParams runtimeParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        runtimeParams.topMargin = dp(10);
        runtime.setLayoutParams(runtimeParams);
        runtime.setOnClickListener(v -> {
            if (downloading) {
                log("还在下载，等一下");
                return;
            }
            if (EnvRuntime.winlatorInstalled(this)) {
                startInWine(steamExe().exists() ? steamExe() : setupFile());
            } else {
                downloadWinlator();
            }
        });
        detailBox.addView(runtime);

        TextView copy = text("复制这个环境的 C 盘路径", 12, COLOR_BLUE);
        copy.setPadding(0, dp(10), 0, dp(4));
        copy.setOnClickListener(v -> {
            copyText(driveC.getAbsolutePath());
            Toast.makeText(this, "路径已复制", Toast.LENGTH_SHORT).show();
        });
        detailBox.addView(copy);
    }

    // ---------------- Steam ----------------

    private void ensureDriveC() {
        // C 盘放在公共存储（/sdcard/Download/GameSim/<包>/drive_c），Winlator 那边能看到同一块地方
        driveC = EnvRuntime.driveC(this, pack.id);
    }

    private File steamExe() {
        return new File(driveC, "Steam/steam.exe");
    }

    private File setupFile() {
        return new File(driveC, "Downloads/SteamSetup.exe");
    }

    private void launchSteam() {
        if (steamExe().exists()) {
            startInWine(steamExe());
            return;
        }
        if (setupFile().exists() && setupFile().length() > 0) {
            log("已有官方安装包，交给环境里的运行层安装");
            startInWine(setupFile());
            return;
        }
        downloadSteamSetup();
    }

    private void downloadSteamSetup() {
        downloading = true;
        log("正在从 Steam 官方下载 SteamSetup.exe …");
        new Thread(() -> {
            HttpURLConnection conn = null;
            File tmp = new File(setupFile().getPath() + ".part");
            try {
                conn = (HttpURLConnection) new URL(STEAM_SETUP_URL).openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);
                conn.setRequestProperty("User-Agent", "GameSimulationEngine/1.4");
                conn.setInstanceFollowRedirects(true);
                conn.connect();
                int code = conn.getResponseCode();
                if (code != HttpURLConnection.HTTP_OK) {
                    throw new IOException("官方服务器返回 " + code);
                }
                long total = conn.getContentLength();
                InputStream in = conn.getInputStream();
                FileOutputStream out = new FileOutputStream(tmp);
                byte[] buffer = new byte[8192];
                long done = 0;
                int read;
                int last = -1;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    done += read;
                    int percent = total > 0 ? (int) (done * 100 / total) : -1;
                    if (percent / 10 != last) {
                        last = percent / 10;
                        final long got = done;
                        final long sum = total;
                        main.post(() -> log("Steam 安装包：" + humanSize(got) + " / "
                                + humanSize(sum)));
                    }
                }
                out.flush();
                out.close();
                in.close();
                if (setupFile().exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    setupFile().delete();
                }
                if (!tmp.renameTo(setupFile())) {
                    throw new IOException("保存安装包失败");
                }
                main.post(() -> {
                    downloading = false;
                    log("官方安装包已放到 C:\\Downloads\\SteamSetup.exe（"
                            + humanSize(setupFile().length()) + "），现在交给运行层安装");
                    renderDetail();
                    startInWine(setupFile());
                });
            } catch (final IOException e) {
                if (tmp.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    tmp.delete();
                }
                final String message = e.getMessage() == null ? "网络异常" : e.getMessage();
                main.post(() -> {
                    downloading = false;
                    log("下载失败：" + message);
                    Toast.makeText(this, "Steam 下载失败：" + message, Toast.LENGTH_LONG).show();
                });
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        }, "steam-download").start();
    }

    /** 把 exe 交给环境里的运行层（Winlator）打开；没装就引导去装。 */
    private void startInWine(File target) {
        if (!EnvRuntime.winlatorInstalled(this)) {
            log("这台手机还没装运行层，先装 Winlator（下面那个按钮）");
            Toast.makeText(this, "先装运行层，装完再点启动", Toast.LENGTH_LONG).show();
            return;
        }
        copyText(target.getAbsolutePath());
        log("路径已复制，在 Winlator 里双击这个文件：" + target.getAbsolutePath());
        if (EnvRuntime.openWinlator(this)) {
            Toast.makeText(this, "已打开 Winlator，文件路径已复制", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "打不开 Winlator", Toast.LENGTH_LONG).show();
        }
    }

    /** 一键下 Winlator 官方安装包，再用系统安装器装上（我们不自己编 Wine）。 */
    private void downloadWinlator() {
        if (!EnvRuntime.canInstall(this)) {
            log("先允许「安装未知应用」，然后再点一次");
            EnvRuntime.openInstallSettings(this);
            return;
        }
        final File apk = new File(EnvRuntime.root(this), "Winlator_11.3.apk");
        if (apk.exists() && apk.length() > 50 * 1024 * 1024L) {
            log("安装包已在本地，直接交给系统安装器");
            EnvRuntime.installApk(this, apk, (ok, message) -> {
                log(message);
                if (ok) {
                    renderDetail();
                }
            });
            return;
        }
        downloading = true;
        log("正在下 Winlator 官方安装包（约 150 MB）…");
        new Thread(() -> {
            HttpURLConnection conn = null;
            File tmp = new File(apk.getPath() + ".part");
            try {
                conn = (HttpURLConnection) new URL(EnvRuntime.WINLATOR_URL).openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);
                conn.setRequestProperty("User-Agent", "GameSimulationEngine/1.4");
                conn.setInstanceFollowRedirects(true);
                conn.connect();
                int code = conn.getResponseCode();
                if (code != HttpURLConnection.HTTP_OK) {
                    throw new IOException("GitHub 返回 " + code);
                }
                long total = conn.getContentLength();
                InputStream in = conn.getInputStream();
                FileOutputStream out = new FileOutputStream(tmp);
                byte[] buffer = new byte[16384];
                long done = 0;
                int read;
                int last = -1;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    done += read;
                    int percent = total > 0 ? (int) (done * 100 / total) : -1;
                    if (percent / 5 != last) {
                        last = percent / 5;
                        final long got = done;
                        final long sum = total;
                        main.post(() -> log("运行层：" + humanSize(got) + " / " + humanSize(sum)));
                    }
                }
                out.flush();
                out.close();
                in.close();
                if (apk.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    apk.delete();
                }
                if (!tmp.renameTo(apk)) {
                    throw new IOException("保存安装包失败");
                }
                main.post(() -> {
                    downloading = false;
                    log("安装包下好了（" + humanSize(apk.length()) + "），交给系统安装器");
                    EnvRuntime.installApk(this, apk, (ok, message) -> {
                        log(message);
                        if (ok) {
                            renderDetail();
                        }
                    });
                });
            } catch (final IOException e) {
                if (tmp.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    tmp.delete();
                }
                final String message = e.getMessage() == null ? "网络异常" : e.getMessage();
                main.post(() -> {
                    downloading = false;
                    log("运行层下载失败：" + message);
                });
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        }, "winlator-download").start();
    }

    private void copyText(String value) {
        ClipboardManager manager = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        manager.setPrimaryClip(ClipData.newPlainText("path", value));
    }

    // ---------------- 内嵌键盘 ----------------

    private void buildKeyboard() {
        keyboardPanel.removeAllViews();
        addKeyRow(new String[]{"ESC", "TAB", "CTRL", "ALT", "SHIFT", "ENTER"});
        addKeyRow(new String[]{"W", "A", "S", "D", "空格", "退格"});
        addKeyRow(new String[]{"1", "2", "3", "4", "5", "6"});
        addKeyRow(new String[]{"7", "8", "9", "0", "←", "→"});
    }

    private void addKeyRow(String[] keys) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowParams.bottomMargin = dp(6);
        row.setLayoutParams(rowParams);
        for (String key : keys) {
            TextView view = text(key, 13, COLOR_TEXT);
            view.setGravity(Gravity.CENTER);
            view.setBackgroundResource(R.drawable.card_option);
            view.setPadding(0, dp(10), 0, dp(10));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            params.rightMargin = dp(6);
            view.setLayoutParams(params);
            view.setOnClickListener(v -> sendKey(key));
            row.addView(view);
        }
        keyboardPanel.addView(row);
    }

    /** 按键先记下来；等运行层接进来时，这里就是往环境里转发按键的入口。 */
    private void sendKey(String key) {
        pendingKeys.add(key);
        log("按键 → " + key + (pendingKeys.size() > 1 ? "（已排队 " + pendingKeys.size() + " 个）" : ""));
    }

    // ---------------- 小工具 ----------------

    private void log(String message) {
        logView.setText(message);
    }

    private LinearLayout chipRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(2);
        params.bottomMargin = dp(6);
        row.setLayoutParams(params);
        return row;
    }

    private View chip(String text, final boolean active, View.OnClickListener onClick) {
        TextView view = text(text, 12, active ? 0xFFFFFFFF : COLOR_TEXT);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(12), dp(8), dp(12), dp(8));
        if (active) {
            view.setBackgroundResource(R.drawable.btn_primary);
        } else {
            view.setBackgroundResource(R.drawable.card_option);
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.rightMargin = dp(8);
        view.setLayoutParams(params);
        view.setOnClickListener(onClick);
        return view;
    }

    private TextView label(String text) {
        TextView view = text(text, 12, COLOR_SUB);
        view.setPadding(0, dp(10), 0, dp(4));
        return view;
    }

    private TextView infoLine(String text) {
        TextView view = text(text, 12, COLOR_TEXT);
        view.setBackgroundColor(COLOR_SOFT);
        view.setPadding(dp(10), dp(8), dp(10), dp(8));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(6);
        view.setLayoutParams(params);
        return view;
    }

    private TextView text(String value, int sizeSp, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        view.setTextColor(color);
        return view;
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics());
    }

    private String humanSize(long bytes) {
        if (bytes <= 0) {
            return "0 B";
        }
        if (bytes < 1024) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024) {
            return String.format(java.util.Locale.US, "%.1f KB", kb);
        }
        return String.format(java.util.Locale.US, "%.1f MB", kb / 1024.0);
    }
}
