package com.gamesim.engine;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

/**
 * 启动页：纯白背景，居中显示应用图标，图标下方一行标语。
 * 停留 2000ms 后自动进入主界面。
 */
public class SplashActivity extends Activity {

    private static final long SPLASH_DURATION_MS = 2000L;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable enterMain = new Runnable() {
        @Override
        public void run() {
            if (isFinishing()) {
                return;
            }
            startActivity(new Intent(SplashActivity.this, MainActivity.class));
            overridePendingTransition(0, 0);
            finish();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // 白底 ↔ 深色状态栏图标
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        handler.postDelayed(enterMain, SPLASH_DURATION_MS);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(enterMain);
        super.onDestroy();
    }
}
