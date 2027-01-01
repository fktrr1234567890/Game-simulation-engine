package com.gamesim.engine;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.gamesim.engine.env.EnvCatalog;
import com.gamesim.engine.env.EnvDownloader;
import com.gamesim.engine.env.EnvPack;
import com.gamesim.engine.env.EnvStore;

import java.io.File;
import java.util.List;

/**
 * 装环境的三步：先选设备（电脑 / 手机），再选系统，最后下载对应环境包。
 * 环境包装好才进主界面，后面游戏就跑在这个环境里。
 */
public class EnvSetupActivity extends Activity {

    private static final int STEP_DEVICE = 0;
    private static final int STEP_SYSTEM = 1;
    private static final int STEP_PACK = 2;
    private static final int STEP_READY = 3;

    private static final int STATUS_IDLE = 0;
    private static final int STATUS_ERROR = 1;
    private static final int STATUS_DONE = 2;

    private final EnvDownloader downloader = new EnvDownloader();

    private LinearLayout container;
    private TextView stepLabel;
    private TextView titleView;
    private TextView subtitleView;
    private TextView statusView;
    private ProgressBar progressBar;
    private Button primaryButton;
    private TextView secondaryButton;

    private int step = STEP_DEVICE;
    private String device;
    private String system;
    private boolean downloading;
    private int downloadStatus = STATUS_IDLE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_env_setup);

        container = findViewById(R.id.env_container);
        stepLabel = findViewById(R.id.env_step_label);
        titleView = findViewById(R.id.env_title);
        subtitleView = findViewById(R.id.env_subtitle);
        statusView = findViewById(R.id.env_status);
        progressBar = findViewById(R.id.env_progress);
        primaryButton = findViewById(R.id.env_primary);
        secondaryButton = findViewById(R.id.env_secondary);

        device = EnvStore.device(this);
        system = EnvStore.system(this);
        if (EnvStore.isReady(this) && EnvStore.installedId(this) != null) {
            step = STEP_READY;
        }

        secondaryButton.setOnClickListener(view -> goBack());
        render();
    }

    private void render() {
        container.removeAllViews();
        primaryButton.setEnabled(!downloading);
        secondaryButton.setVisibility(step == STEP_DEVICE ? View.GONE : View.VISIBLE);

        switch (step) {
            case STEP_DEVICE:
                renderDeviceStep();
                break;
            case STEP_SYSTEM:
                renderSystemStep();
                break;
            case STEP_PACK:
                renderPackStep();
                break;
            default:
                renderReadyStep();
                break;
        }
    }

    private void renderDeviceStep() {
        stepLabel.setText(R.string.env_step_1);
        titleView.setText(R.string.env_title_device);
        subtitleView.setText(R.string.env_subtitle_device);
        secondaryButton.setText(R.string.env_back);
        progressBar.setVisibility(View.GONE);
        statusView.setVisibility(View.GONE);

        primaryButton.setText(R.string.env_next);
        primaryButton.setOnClickListener(view -> {
            if (device == null) {
                toast(getString(R.string.env_pick_device_first));
                return;
            }
            step = STEP_SYSTEM;
            render();
        });

        container.addView(card("电脑", "Windows 环境：把电脑当成一台单机游戏机来用。",
                "可选 Windows 11 / 10 / 7", EnvCatalog.DEVICE_PC.equals(device), view -> {
                    device = EnvCatalog.DEVICE_PC;
                    system = null;
                    EnvStore.setDevice(this, device);
                    EnvStore.setSystem(this, null);
                    step = STEP_SYSTEM;
                    render();
                }));

        container.addView(card("手机", "安卓 / 鸿蒙环境：模拟一台手游机，跑手机游戏。",
                "可选 Android 8-10 / 11-15 / 鸿蒙兼容", EnvCatalog.DEVICE_PHONE.equals(device),
                view -> {
                    device = EnvCatalog.DEVICE_PHONE;
                    system = null;
                    EnvStore.setDevice(this, device);
                    EnvStore.setSystem(this, null);
                    step = STEP_SYSTEM;
                    render();
                }));
    }

    private void renderSystemStep() {
        stepLabel.setText(R.string.env_step_2);
        titleView.setText(getString(R.string.env_title_system,
                EnvCatalog.deviceTitle(device == null ? EnvCatalog.DEVICE_PHONE : device)));
        subtitleView.setText(R.string.env_subtitle_system);
        secondaryButton.setText(R.string.env_back);
        progressBar.setVisibility(View.GONE);
        statusView.setVisibility(View.GONE);

        primaryButton.setText(R.string.env_next);
        primaryButton.setOnClickListener(view -> {
            if (system == null) {
                toast(getString(R.string.env_pick_system_first));
                return;
            }
            step = STEP_PACK;
            render();
        });

        List<String> systems = EnvCatalog.systems(device == null ? EnvCatalog.DEVICE_PHONE : device);
        for (final String name : systems) {
            EnvPack pack = EnvCatalog.packFor(device, name);
            String desc = pack == null ? "该系统的环境包正在准备中"
                    : pack.desc + "\n可玩：" + join(pack.games);
            container.addView(card(name, desc, pack == null ? "" : "环境包 · " + pack.title,
                    name.equals(system), view -> {
                        system = name;
                        EnvStore.setSystem(this, system);
                        step = STEP_PACK;
                        render();
                    }));
        }
    }

    private void renderPackStep() {
        stepLabel.setText(R.string.env_step_3);
        titleView.setText(R.string.env_title_pack);
        subtitleView.setText(R.string.env_subtitle_pack);
        secondaryButton.setText(R.string.env_back);

        final EnvPack pack = EnvCatalog.packFor(device, system);
        if (pack == null) {
            statusView.setVisibility(View.VISIBLE);
            statusView.setText(R.string.env_pack_missing);
            progressBar.setVisibility(View.GONE);
            primaryButton.setText(R.string.env_back);
            primaryButton.setOnClickListener(view -> {
                step = STEP_SYSTEM;
                render();
            });
            return;
        }

        container.addView(card(pack.title,
                pack.desc + "\n包含游戏：" + join(pack.games),
                EnvCatalog.deviceTitle(pack.device) + " · " + pack.system, true, null));

        container.addView(note(getString(R.string.env_pack_note)));

        if (downloadStatus == STATUS_DONE) {
            progressBar.setVisibility(View.VISIBLE);
            progressBar.setProgress(100);
            statusView.setVisibility(View.VISIBLE);
            statusView.setText(R.string.env_status_done);
            primaryButton.setText(R.string.env_enter);
            primaryButton.setOnClickListener(view -> goMain());
        } else {
            progressBar.setVisibility(downloading ? View.VISIBLE : View.GONE);
            statusView.setVisibility(downloading || downloadStatus == STATUS_ERROR
                    ? View.VISIBLE : View.GONE);
            primaryButton.setText(R.string.env_download);
            primaryButton.setOnClickListener(view -> startDownload(pack));
        }
    }

    private void renderReadyStep() {
        stepLabel.setText(R.string.env_step_done);
        titleView.setText(R.string.env_title_ready);
        subtitleView.setText(R.string.env_subtitle_ready);

        EnvPack pack = EnvCatalog.packById(EnvStore.installedId(this));
        if (pack != null) {
            container.addView(card(pack.title,
                    pack.desc + "\n包含游戏：" + join(pack.games),
                    "已就绪 · " + EnvCatalog.deviceTitle(pack.device) + " · " + pack.system
                            + " · " + pack.files().length + " 个文件 · "
                            + humanSize(EnvStore.packBytes(this, pack.id)),
                    true, null));
        } else {
            container.addView(note(getString(R.string.env_pack_missing)));
        }
        container.addView(note(getString(R.string.env_ready_note)));

        progressBar.setVisibility(View.GONE);
        statusView.setVisibility(View.GONE);
        primaryButton.setText(R.string.env_enter);
        primaryButton.setOnClickListener(view -> goMain());
        secondaryButton.setVisibility(View.VISIBLE);
        secondaryButton.setText(R.string.env_change);
        secondaryButton.setOnClickListener(view -> {
            step = STEP_DEVICE;
            downloadStatus = STATUS_IDLE;
            render();
        });
    }

    private void startDownload(final EnvPack pack) {
        if (downloading) {
            return;
        }
        downloading = true;
        downloadStatus = STATUS_IDLE;
        progressBar.setVisibility(View.VISIBLE);
        progressBar.setProgress(0);
        statusView.setVisibility(View.VISIBLE);
        statusView.setText(R.string.env_status_connecting);
        primaryButton.setEnabled(false);
        primaryButton.setText(R.string.env_downloading);

        downloader.download(this, pack, new EnvDownloader.Listener() {
            @Override
            public void onProgress(int fileIndex, int fileCount, int percent, long bytes,
                                   long total) {
                // 总进度 = 已完成的文件 + 当前文件进度，这样多文件也能看到连续进度
                int overall = (int) (((fileIndex - 1) * 100L + Math.max(percent, 0)) / fileCount);
                progressBar.setProgress(overall);
                if (percent >= 0) {
                    statusView.setText(getString(R.string.env_status_progress,
                            fileIndex, fileCount, percent, humanSize(bytes), humanSize(total)));
                } else {
                    statusView.setText(getString(R.string.env_status_progress_unknown,
                            humanSize(bytes)));
                }
            }

            @Override
            public void onDone(File dir) {
                downloading = false;
                downloadStatus = STATUS_DONE;
                EnvStore.markInstalled(EnvSetupActivity.this, pack.id);
                progressBar.setProgress(100);
                statusView.setText(getString(R.string.env_status_done_size,
                        humanSize(EnvStore.packBytes(EnvSetupActivity.this, pack.id))));
                primaryButton.setEnabled(true);
                primaryButton.setText(R.string.env_enter);
                primaryButton.setOnClickListener(view -> goMain());
            }

            @Override
            public void onError(String message) {
                downloading = false;
                downloadStatus = STATUS_ERROR;
                progressBar.setVisibility(View.GONE);
                statusView.setText(getString(R.string.env_status_error, message));
                primaryButton.setEnabled(true);
                primaryButton.setText(R.string.env_retry);
                Toast.makeText(EnvSetupActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void goBack() {
        if (step == STEP_PACK) {
            step = STEP_SYSTEM;
        } else if (step == STEP_SYSTEM) {
            step = STEP_DEVICE;
        }
        render();
    }

    private void goMain() {
        startActivity(new Intent(this, MainActivity.class));
        overridePendingTransition(0, 0);
        finish();
    }

    // ---- 下面是纯代码拼的小控件，保持和权限页同一套白底风格 ----

    private View card(String title, String desc, String extra, boolean selected,
                      View.OnClickListener onClick) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(16), dp(20), dp(16));
        box.setBackgroundResource(selected
                ? R.drawable.card_option_selected : R.drawable.card_option);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(12);
        box.setLayoutParams(params);

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        titleView.setTextColor(0xFF1B2748);
        titleView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        box.addView(titleView);

        TextView descView = new TextView(this);
        descView.setText(desc);
        descView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        descView.setTextColor(0xFF8A94AD);
        descView.setPadding(0, dp(6), 0, 0);
        descView.setLineSpacing(dp(3), 1f);
        box.addView(descView);

        if (extra != null && extra.length() > 0) {
            TextView extraView = new TextView(this);
            extraView.setText(extra);
            extraView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            extraView.setTextColor(0xFF2F6BFF);
            extraView.setPadding(0, dp(8), 0, 0);
            box.addView(extraView);
        }

        if (onClick != null) {
            box.setOnClickListener(onClick);
        }
        return box;
    }

    private View note(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        view.setTextColor(0xFF8A94AD);
        view.setLineSpacing(dp(3), 1f);
        view.setGravity(Gravity.START);
        view.setPadding(dp(4), dp(4), dp(4), dp(10));
        return view;
    }

    private String join(String[] values) {
        StringBuilder builder = new StringBuilder();
        for (String value : values) {
            if (builder.length() > 0) {
                builder.append("、");
            }
            builder.append(value);
        }
        return builder.toString();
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

    private int dp(int value) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics());
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
