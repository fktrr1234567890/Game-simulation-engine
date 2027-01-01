package com.gamesim.engine;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;

import com.gamesim.engine.env.EnvStore;

/** 启动页：白底 + 图标 + 「让游戏随时随地，立即开玩」，停 2 秒后按流程进下一页。 */
public class SplashActivity extends Activity {

    private static final long SPLASH_DURATION_MS = 2000L;

    private final Handler handler = new Handler();

    private final Runnable enterNext = new Runnable() {
        @Override
        public void run() {
            routeNext();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // 白底 ↔ 深色状态栏图标
        getWindow().getDecorView().setSystemUiVisibility(
                android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                        | android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        handler.postDelayed(enterNext, SPLASH_DURATION_MS);
    }

    /** 首次进入先走权限页（自动逐项申请），之后先看环境装好没，最后才是主界面。 */
    private void routeNext() {
        boolean firstRun = !getSharedPreferences(PermissionActivity.PREFS_NAME, MODE_PRIVATE)
                .getBoolean(PermissionActivity.PREF_FLOW_DONE, false);
        if (firstRun) {
            startActivity(new android.content.Intent(this, PermissionActivity.class)
                    .putExtra(PermissionActivity.EXTRA_AUTO_FLOW, true));
            return;
        }
        if (!EnvStore.isReady(this)) {
            // 权限过了但环境还没装，先带用户选设备 / 系统并下载环境包
            startActivity(new android.content.Intent(this, EnvSetupActivity.class));
            return;
        }
        startActivity(new android.content.Intent(this, MainActivity.class));
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(enterNext);
        super.onDestroy();
    }
}
