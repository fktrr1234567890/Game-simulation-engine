package com.gamesim.engine;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import com.gamesim.engine.env.EnvCatalog;
import com.gamesim.engine.env.EnvPack;
import com.gamesim.engine.env.EnvStore;

/**
 * 主界面：显示当前装好的游戏环境，并提供进入游戏选择 / 换环境 / 复查权限的入口。
 */
public class MainActivity extends Activity {

    private TextView envMeta;
    private TextView envTitle;
    private TextView envDesc;
    private TextView launchButton;
    private EnvPack pack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        envMeta = findViewById(R.id.main_env_meta);
        envTitle = findViewById(R.id.main_env_title);
        envDesc = findViewById(R.id.main_env_desc);
        launchButton = findViewById(R.id.btn_launch);

        // 权限过了但环境还没装好，直接带去选设备 / 系统并下载环境包
        if (!EnvStore.isReady(this)) {
            startActivity(new Intent(this, EnvSetupActivity.class));
            overridePendingTransition(0, 0);
            finish();
            return;
        }

        findViewById(R.id.btn_permission).setOnClickListener(
                view -> startActivity(new Intent(this, PermissionActivity.class)));
        findViewById(R.id.btn_change_env).setOnClickListener(
                view -> startActivity(new Intent(this, EnvSetupActivity.class)));
        launchButton.setOnClickListener(view -> {
            if (pack == null) {
                startActivity(new Intent(this, EnvSetupActivity.class));
                return;
            }
            // 进游戏选择页：左边列表（第一个是 Steam），右边帧率 / 设置 / 启动
            startActivity(new Intent(this, GamePickerActivity.class));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        bindEnv();
    }

    private void bindEnv() {
        String installedId = EnvStore.installedId(this);
        pack = installedId == null ? null : EnvCatalog.packById(installedId);

        if (pack == null || !EnvStore.isReady(this)) {
            envMeta.setText(R.string.main_env_none);
            envTitle.setText(R.string.main_env_none);
            envDesc.setText(R.string.env_pack_missing);
            launchButton.setText(R.string.main_change_env);
            return;
        }

        envMeta.setText(getString(R.string.main_current_env,
                EnvCatalog.deviceTitle(pack.device) + " · " + pack.system));
        envTitle.setText(pack.title);
        String size = humanSize(EnvStore.packBytes(this, pack.id));
        envDesc.setText(pack.desc + "\n包含游戏：" + join(pack.games)
                + "\n环境包：" + pack.files().length + " 个文件 · " + size + "（已装在本机）");
        launchButton.setText(R.string.main_launch);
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
}
