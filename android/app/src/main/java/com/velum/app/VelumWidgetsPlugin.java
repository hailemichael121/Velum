package com.velum.app;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.os.Build;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "VelumWidgets")
public class VelumWidgetsPlugin extends Plugin {

    @PluginMethod
    public void sync(PluginCall call) {
        String tasks = call.getString("tasks", "[]");
        String habits = call.getString("habits", "[]");
        String theme = call.getString("theme", "paper");
        VelumWidgets.save(getContext(), tasks, habits, theme);
        VelumWidgets.refreshAll(getContext());
        call.resolve();
    }

    @PluginMethod
    public void pin(PluginCall call) {
        JSObject result = new JSObject();
        result.put("supported", false);
        result.put("requested", false);
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            call.resolve(result);
            return;
        }
        AppWidgetManager manager = AppWidgetManager.getInstance(getContext());
        if (!manager.isRequestPinAppWidgetSupported()) {
            call.resolve(result);
            return;
        }
        String widget = call.getString("widget", "today");
        ComponentName provider = "next".equals(widget)
            ? new ComponentName(getContext(), VelumNextWidgetProvider.class)
            : "streaks".equals(widget)
                ? new ComponentName(getContext(), VelumStreakWidgetProvider.class)
                : new ComponentName(getContext(), VelumTodayWidgetProvider.class);
        boolean requested;
        try {
            requested = manager.requestPinAppWidget(provider, null, null);
        } catch (Exception error) {
            requested = false;
        }
        result.put("supported", true);
        result.put("requested", requested);
        call.resolve(result);
    }
}
