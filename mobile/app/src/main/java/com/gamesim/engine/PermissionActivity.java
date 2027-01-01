package com.gamesim.engine;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.gamesim.engine.permission.PermissionCatalog;
import com.gamesim.engine.permission.PermissionItem;
import com.gamesim.engine.permission.PermissionRequester;
import com.gamesim.engine.permission.PermissionRow;
import com.gamesim.engine.permission.PermissionScanner;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 权限页：进来只是「让你先看一眼清单」，不会自己弹系统框；
 * 点了「开始逐个授权」之后，才一项一项拉起真实的系统授权界面。
 * 七项没全部开完，绝不自动进主界面，也不会把流程记成已完成。
 */
public class PermissionActivity extends Activity {

    public static final String EXTRA_AUTO_FLOW = "extra_auto_flow";
    public static final String PREFS_NAME = "gamesim_prefs";
    public static final String PREF_FLOW_DONE = "permission_flow_done";

    private final List<PermissionItem> items = new ArrayList<>();
    private final Map<String, PermissionRow> rows = new LinkedHashMap<>();
    private final Set<String> attempted = new HashSet<>();

    private LinearLayout container;
    private Button actionButton;
    private TextView hintView;
    private int cursor = -1;
    private boolean chainActive;
    private boolean startedOnce;
    private boolean autoFlow;
    private boolean backPressedOnce;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_permission);

        autoFlow = getIntent().getBooleanExtra(EXTRA_AUTO_FLOW, false);
        container = findViewById(R.id.perm_container);
        actionButton = findViewById(R.id.perm_action);
        hintView = findViewById(R.id.perm_hint);

        for (PermissionItem item : PermissionCatalog.items()) {
            items.add(item);
            PermissionRow row = new PermissionRow(this, item, view -> onRowAction(item));
            rows.put(item.key, row);
            container.addView(row);
        }

        actionButton.setOnClickListener(view -> {
            if (missingCount() == 0) {
                enterMain();
            } else {
                startFlow();
            }
        });

        // 这里只做一次真实扫描并把清单摆出来，不主动弹任何系统框。
        refreshStatus();
    }

    /** 从第一项开始顺序走系统授权。 */
    private void startFlow() {
        chainActive = true;
        startedOnce = true;
        attempted.clear();
        cursor = -1;
        step();
    }

    /** 手动点某一行的「开启」，单独处理这一项。 */
    private void onRowAction(PermissionItem item) {
        chainActive = false;
        cursor = -1;
        attempted.add(item.key);
        trigger(item);
    }

    /** 找到下一个还没授权、本轮还没试过的项，拉起真实系统入口。 */
    private void step() {
        refreshStatus();
        for (int i = cursor + 1; i < items.size(); i++) {
            PermissionItem item = items.get(i);
            cursor = i;
            if (PermissionScanner.isGranted(this, item.key)) {
                continue;
            }
            if (attempted.contains(item.key)) {
                continue;
            }
            attempted.add(item.key);
            trigger(item);
            return;
        }
        finishFlow();
    }

    private void trigger(PermissionItem item) {
        if (PermissionItem.KEY_SHORTCUT.equals(item.key)) {
            // 系统「添加到主屏幕」确认框，成不成由系统说了算
            PermissionRequester.requestPinShortcut(this);
            afterSettled();
            return;
        }

        Intent settingsIntent = PermissionRequester.settingsIntent(this, item.key);
        if (settingsIntent != null) {
            startActivityForResult(settingsIntent, PermissionRequester.REQ_SETTINGS);
            return;
        }

        String[] permissions = PermissionRequester.runtimePermissions(item.key);
        if (permissions == null || permissions.length == 0) {
            afterSettled();
            return;
        }
        requestPermissions(permissions, PermissionRequester.REQ_RUNTIME);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != PermissionRequester.REQ_RUNTIME) {
            return;
        }
        refreshStatus();
        if (deniedAndSilent(permissions)) {
            // 系统已不再弹授权窗（「不再询问」/ 连续拒绝）→ 只能去设置页手动开
            startActivityForResult(PermissionRequester.appDetailsIntent(this),
                    PermissionRequester.REQ_SETTINGS);
            return;
        }
        afterSettled();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PermissionRequester.REQ_SETTINGS) {
            refreshStatus();
            afterSettled();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 从系统设置页返回时，状态立刻按真实结果刷新
        if (!chainActive) {
            refreshStatus();
        }
    }

    /** 全部未授权且系统不会再弹窗。 */
    private boolean deniedAndSilent(String[] permissions) {
        if (permissions == null) {
            return false;
        }
        boolean anyGranted = false;
        boolean anyRationale = false;
        for (String permission : permissions) {
            if (checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
                anyGranted = true;
            } else if (shouldShowRequestPermissionRationale(permission)) {
                anyRationale = true;
            }
        }
        return !anyGranted && !anyRationale;
    }

    private void afterSettled() {
        refreshStatus();
        if (chainActive) {
            step();
        }
    }

    /** 一轮走完：真的全部开好了才放行，少了任何一项都停在这一页。 */
    private void finishFlow() {
        chainActive = false;
        refreshStatus();
        int missing = missingCount();
        if (missing == 0) {
            enterMain();
            return;
        }
        Toast.makeText(this, getString(R.string.perm_toast_still_missing, missing),
                Toast.LENGTH_LONG).show();
    }

    private void enterMain() {
        markFlowDone();
        startActivity(new Intent(this, MainActivity.class));
        overridePendingTransition(0, 0);
        finish();
    }

    private int missingCount() {
        int missing = 0;
        for (PermissionItem item : items) {
            if (!PermissionScanner.isGranted(this, item.key)) {
                missing++;
            }
        }
        return missing;
    }

    @Override
    public void onBackPressed() {
        int missing = missingCount();
        if (autoFlow && missing > 0) {
            if (!backPressedOnce) {
                // 第一次按返回不放行，只提醒还差几项
                backPressedOnce = true;
                Toast.makeText(this, getString(R.string.perm_toast_still_missing, missing),
                        Toast.LENGTH_LONG).show();
                return;
            }
            // 再按一次才先回主界面，但不标记完成，下次进来还会提醒授权
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        super.onBackPressed();
    }

    private void refreshStatus() {
        StringBuilder missingNames = new StringBuilder();
        int missing = 0;
        for (PermissionItem item : items) {
            boolean granted = PermissionScanner.isGranted(this, item.key);
            PermissionRow row = rows.get(item.key);
            if (row != null) {
                row.render(granted);
            }
            if (!granted) {
                missing++;
                if (missingNames.length() > 0) {
                    missingNames.append("、");
                }
                missingNames.append(item.title);
            }
        }

        if (missing == 0) {
            hintView.setText(R.string.perm_hint_ready);
            actionButton.setText(R.string.perm_action_enter);
        } else if (startedOnce) {
            hintView.setText(getString(R.string.perm_hint_missing, missing, missingNames.toString()));
            actionButton.setText(getString(R.string.perm_action_continue, missing));
        } else {
            hintView.setText(getString(R.string.perm_hint_before_start, missing,
                    missingNames.toString()));
            actionButton.setText(R.string.perm_action_start);
        }
    }

    private void markFlowDone() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putBoolean(PREF_FLOW_DONE, true).apply();
    }
}
