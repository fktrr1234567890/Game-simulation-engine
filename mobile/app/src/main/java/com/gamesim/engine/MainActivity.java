package com.gamesim.engine;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/**
 * 主界面占位：后续功能待指令补充，这里只保持白底风格一致，
 * 并预留一个可以随时重新检查权限的入口。
 */
public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        findViewById(R.id.btn_permission).setOnClickListener(
                view -> startActivity(new Intent(this, PermissionActivity.class)));
    }
}
