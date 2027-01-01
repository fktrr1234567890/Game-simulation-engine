package com.gamesim.engine;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

import com.gamesim.engine.permission.PermissionCatalog;
import com.gamesim.engine.permission.PermissionItem;
import com.gamesim.engine.permission.PermissionRequester;
import com.gamesim.engine.permission.PermissionRow;
import com.gamesim.engine.permission.PermissionScanner;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 权限页：一进来先扫一遍真实授权状态，再逐项把用户带到系统里真授权：
 * 运行时权限调系统授权弹窗，特殊权限直接打开系统设置页。
 */
public class PermissionActivity extends Activity {

    public static final String EXTRA_AUTO_FLOW = "extra_auto_flow";
    public static final String PREFS_NAME = "gamesim_prefs";
    public static final String PREF_FLOW_DONE = "permission_flow_done";

    private final List<PermissionItem> items = new ArrayList<>();
    private final Map<String, PermissionRow> rows = new LinkedHashMap<>();

    private LinearLayout container;
    private Button actionButton;
    private int cursor = -1;
    private boolean chainActive;
    private boolean autoFlow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_permission);

        autoFlow = getIntent().getBooleanExtra(EXTRA_AUTO_FLOW, false);
        container = findViewById(R.id.perm_container);
        actionButton = findViewById(R.id.perm_action);

        for (PermissionItem item : PermissionCatalog.items()) {
            items.add(item);
            PermissionRow row = new PermissionRow(this, item, view -> onRowAction(item));
            rows.put(item.key, row);
            container.addView(row);
        }

        actionButton.setOnClickListener(view -> startFlow());
        refreshStatus();

        if (autoFlow && !isFlowDone()) {
            container.post(this::startFlow);
        }
    }

    /** 从第一项开始顺序走系统授权。 */
    private void startFlow() {
        chainActive = true;
        cursor = -1;
        step();
    }

    private void onRowAction(PermissionItem item) {
        chainActive = false;
        cursor = -1;
        trigger(item);
    }

    /** 找到下一个未授权的项并触发真实的系统入口。 */
    private void step() {
        refreshStatus();
        for (int i = cursor + 1; i < items.size(); i++) {
            PermissionItem item = items.get(i);
            cursor = i;
            if (PermissionScanner.isGranted(this, item.key)) {
                continue;
            }
            trigger(item);
            return;
        }
        finishFlow();
    }

    private void trigger(PermissionItem item) {
        if (PermissionItem.KEY_SHORTCUT.equals(item.key)) {
            // 系统「添加到主屏幕」确认框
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
            // 系统已不再弹授权窗（用户选了「不再询问」/ 连续拒绝）→ 只能去设置页手动开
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

    private void finishFlow() {
        chainActive = false;
        refreshStatus();
        actionButton.setText(R.string.perm_action_recheck);
        if (autoFlow) {
            markFlowDone();
            startActivity(new Intent(this, MainActivity.class));
            overridePendingTransition(0, 0);
            finish();
        }
    }

    @Override
    public void onBackPressed() {
        if (autoFlow) {
            // 不想现在授权也不能卡死在权限页
            markFlowDone();
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        super.onBackPressed();
    }

    private void refreshStatus() {
        for (PermissionItem item : items) {
            PermissionRow row = rows.get(item.key);
            if (row != null) {
                row.render(PermissionScanner.isGranted(this, item.key));
            }
        }
    }

    private boolean isFlowDone() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        return prefs.getBoolean(PREF_FLOW_DONE, false);
    }

    private void markFlowDone() {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                .putBoolean(PREF_FLOW_DONE, true)
                .apply();
    }
}
