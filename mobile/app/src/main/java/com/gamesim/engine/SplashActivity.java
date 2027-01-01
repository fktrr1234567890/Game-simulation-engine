package com.gamesim.engine;

import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.app.Activity;

public class SplashActivity extends Activity {

    private static final long SPLASH_DURATION_MS = 2000L;

    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());

    private final Runnable enterNext = new Runnable() {
        @Override
        public void run() {
            if (isFinishing()) {
                return;
            }
            routeNext();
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
                android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                        | android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        handler.postDelayed(enterNext, SPLASH_DURATION_MS);
    }

    /** 首次进入先走权限页（自动逐项申请），之后直接进主界面。 */
    private void routeNext() {
        boolean firstRun = !getSharedPreferences(PermissionActivity.PREFS_NAME, MODE_PRIVATE)
                .getBoolean(PermissionActivity.PREF_FLOW_DONE, false);
        if (firstRun) {
            startActivity(new android.content.Intent(this, PermissionActivity.class)
                    .putExtra(PermissionActivity.EXTRA_AUTO_FLOW, true));
        } else {
            startActivity(new android.content.Intent(this, MainActivity.class));
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(enterNext);
        super.onDestroy();
    }
}
