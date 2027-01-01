package com.gamesim.engine.permission;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.gamesim.engine.R;

/** 权限清单里的一行：名称 + 用途 + 真实状态 + 开启入口。 */
public class PermissionRow extends LinearLayout {

    private final TextView statusView;
    private final TextView actionView;

    public PermissionRow(Context context, PermissionItem item, View.OnClickListener onAction) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(dp(20), dp(16), dp(20), dp(16));

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(VERTICAL);
        texts.setLayoutParams(new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        TextView title = new TextView(context);
        title.setText(item.title);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTextColor(0xFF1B2748);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        texts.addView(title);

        TextView desc = new TextView(context);
        desc.setText(item.desc);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        desc.setTextColor(0xFF8A94AD);
        desc.setPadding(0, dp(6), 0, 0);
        texts.addView(desc);

        addView(texts);

        statusView = new TextView(context);
        statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        statusView.setPadding(dp(8), 0, dp(12), 0);
        addView(statusView);

        actionView = new TextView(context);
        actionView.setText(R.string.perm_action_open);
        actionView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        actionView.setTextColor(0xFF2F6BFF);
        actionView.setPadding(dp(12), dp(6), dp(4), dp(6));
        actionView.setOnClickListener(onAction);
        addView(actionView);
    }

    /** 根据真实扫描结果刷新文字。 */
    public void render(boolean granted) {
        if (granted) {
            statusView.setText(R.string.perm_status_granted);
            statusView.setTextColor(0xFF17A673);
            actionView.setVisibility(GONE);
        } else {
            statusView.setText(R.string.perm_status_missing);
            statusView.setTextColor(0xFFE08A2E);
            actionView.setVisibility(VISIBLE);
        }
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics());
    }
}
