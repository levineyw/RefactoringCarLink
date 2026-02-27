package com.bicv.carlink.app.floating;

import android.app.ActivityManager;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.Lifecycle;

import com.ucar.vehiclesdk.UCarAdapter;
import com.ucar.vehiclesdk.UCarCommon;
import com.bicv.carlink.R;

import java.util.Objects;

public class UCarFullScreenSurfaceActivity extends AppCompatActivity {
    private static final String TAG = "UCarFullScreenSurfaceActivity";
    public static final String INTENT_KEY_APP_ID = "appId";
    public static final String INTENT_KEY_APP_NAME = "appName";
    public static final String INTENT_KEY_APP_ICON = "appIcon";
    public static final String INTENT_KEY_TRANSITION_BITMAP = "bitmap";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        changeStatusBarColor(ContextCompat.getColor(getApplicationContext(), R.color.black));
        setContentView(R.layout.layout_ucar_floating_surface_translucent_bar);
        Objects.requireNonNull(getSupportActionBar()).hide();
        handleIntent(getIntent());
    }

    private void changeStatusBarColor(int color) {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        getWindow().setStatusBarColor(color);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        Log.d(TAG, "onNewIntent");
        handleIntent(intent);
        setIntent(intent);
        UCarFloatingWindowManager.getInstance().onActivityLifecycleChanged(this, Lifecycle.Event.ON_RESUME);
    }

    private void handleIntent(Intent intent) {
        int appId = intent.getIntExtra(INTENT_KEY_APP_ID, -1);
        if (appId == -1) {
            finishAndRemoveTask();
            return;
        }
        String appName = intent.getStringExtra(INTENT_KEY_APP_NAME);
        byte[] appIcon = intent.getByteArrayExtra(INTENT_KEY_APP_ICON);
        setTaskDescription(new ActivityManager.TaskDescription(appName, BitmapFactory.decodeByteArray(appIcon, 0, appIcon.length)));
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
    }

    @Override
    public void onPause() {
        super.onPause();
        Log.d(TAG, "onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop");
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "onDestroy");
    }

    @Override
    public void onBackPressed() {
        //super.onBackPressed();
    }

    @Override
    public void finishAndRemoveTask() {
        findViewById(R.id.ll_floating_surface_container).setVisibility(View.GONE);
        super.finishAndRemoveTask();
    }

    // 厂家需要通过其系统支持的方式获取方向盘按键事件
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        Log.i(TAG, "onKeyDown: " + event.toString());
        UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_DOWN,
                UCarCommon.KeyCodeType.fromInt(event.getKeyCode()), event.getMetaState());
        return super.onKeyDown(keyCode, event);
    }

    // 厂家需要通过其系统支持的方式获取方向盘按键事件
    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        Log.i(TAG, "onKeyUp: " + event.toString() + ", event action: " + event.getAction() + ". event key code: " + event.getKeyCode());
        UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_UP,
                UCarCommon.KeyCodeType.fromInt(event.getKeyCode()), event.getMetaState());
        return super.onKeyUp(keyCode, event);
    }
}
