package com.velum.app;

import android.content.Intent;
import android.net.Uri;
import android.provider.AlarmClock;
import android.provider.CalendarContract;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "VelumSchedule")
public class VelumSchedulePlugin extends Plugin {
    @com.getcapacitor.PluginMethod
    public void alarm(PluginCall call) {
        Intent intent = new Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_MESSAGE, call.getString("title", "Velum reminder"))
            .putExtra(AlarmClock.EXTRA_HOUR, call.getInt("hour", 9))
            .putExtra(AlarmClock.EXTRA_MINUTES, call.getInt("minute", 0));
        open(call, intent);
    }

    @com.getcapacitor.PluginMethod
    public void timer(PluginCall call) {
        Intent intent = new Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_MESSAGE, call.getString("title", "Velum timer"))
            .putExtra(AlarmClock.EXTRA_LENGTH, call.getInt("seconds", 300));
        open(call, intent);
    }

    @com.getcapacitor.PluginMethod
    public void calendar(PluginCall call) {
        Intent intent = new Intent(Intent.ACTION_INSERT)
            .setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, call.getString("title", "Velum event"));
        if (call.getLong("start") != null) intent.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, call.getLong("start"));
        if (call.getLong("end") != null) intent.putExtra(CalendarContract.EXTRA_EVENT_END_TIME, call.getLong("end"));
        if (call.getString("notes") != null) intent.putExtra(CalendarContract.Events.DESCRIPTION, call.getString("notes"));
        open(call, intent);
    }

    private void open(PluginCall call, Intent intent) {
        try { getActivity().startActivity(intent); call.resolve(); }
        catch (Exception e) { call.reject("No compatible Clock or Calendar app is available", e); }
    }
}
