package com.velum.app;

import android.os.Bundle;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(VelumWidgetsPlugin.class);
        registerPlugin(VelumSchedulePlugin.class);
        super.onCreate(savedInstanceState);
    }
}
