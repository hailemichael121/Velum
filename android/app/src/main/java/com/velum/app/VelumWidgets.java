package com.velum.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

final class VelumWidgets {
    static final String PREFS = "velum_widgets";
    static final String KEY_TASKS = "tasks";
    static final String KEY_HABITS = "habits";
    static final String KEY_THEME = "theme";

    private VelumWidgets() {}

    static void save(Context context, String tasksJson, String habitsJson, String theme) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TASKS, tasksJson)
            .putString(KEY_HABITS, habitsJson)
            .putString(KEY_THEME, theme)
            .commit();
    }

    static void refreshAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName today = new ComponentName(context, VelumTodayWidgetProvider.class);
        ComponentName next = new ComponentName(context, VelumNextWidgetProvider.class);
        updateToday(context, manager, manager.getAppWidgetIds(today));
        updateNext(context, manager, manager.getAppWidgetIds(next));
        ComponentName streaks = new ComponentName(context, VelumStreakWidgetProvider.class);
        updateStreaks(context, manager, manager.getAppWidgetIds(streaks));
    }

    static void updateToday(Context context, AppWidgetManager manager, int[] ids) {
        if (ids == null || ids.length == 0) return;
        Snapshot snap = load(context);
        int accent = accent(snap.theme);
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_today);
        views.setTextViewText(
            R.id.widget_today_count,
            snap.total == 0 ? "Nothing planned" : snap.done + " of " + snap.total + " done"
        );
        views.setTextViewText(
            R.id.widget_today_next,
            snap.next == null
                ? (snap.total == 0 ? "Tap to add your first task" : "All clear. Nice work.")
                : "Next: " + snap.next.title
        );
        views.setTextColor(R.id.widget_today_label, accent);
        views.setImageViewBitmap(R.id.widget_today_bg, backgroundBitmap(snap.theme));
        views.setImageViewBitmap(R.id.widget_today_ring, ringBitmap(snap.percent(), accent));
        views.setOnClickPendingIntent(R.id.widget_today_root, openApp(context, 10));
        manager.updateAppWidget(ids, views);
    }

    static void updateNext(Context context, AppWidgetManager manager, int[] ids) {
        if (ids == null || ids.length == 0) return;
        Snapshot snap = load(context);
        int accent = accent(snap.theme);
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_next);
        views.setTextViewText(R.id.widget_next_title, snap.next == null ? "All clear" : snap.next.title);
        views.setTextViewText(
            R.id.widget_next_meta,
            snap.next == null
                ? (snap.total == 0 ? "Tap to add a task" : "Nothing is waiting right now")
                : (snap.next.tag.isEmpty() ? "Open task" : snap.next.tag)
        );
        views.setTextColor(R.id.widget_next_label, accent);
        views.setImageViewBitmap(R.id.widget_next_bg, backgroundBitmap(snap.theme));
        views.setOnClickPendingIntent(R.id.widget_next_root, openApp(context, 11));
        manager.updateAppWidget(ids, views);
    }

    static void updateStreaks(Context context, AppWidgetManager manager, int[] ids) {
        if (ids == null || ids.length == 0) return;
        Snapshot snap = load(context);
        int accent = accent(snap.theme);
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_streaks);
        String title = "Your habit calendar";
        String meta = "Add a repeating todo to start a streak";
        try {
            JSONArray habits = new JSONArray(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_HABITS, "[]"));
            if (habits.length() > 0) {
                JSONObject habit = habits.getJSONObject(0);
                title = habit.optString("title", habit.optString("t", title));
                meta = habit.optInt("streak", 0) + " day streak";
            }
        } catch (Exception ignored) {}
        views.setTextViewText(R.id.widget_streak_title, title);
        views.setTextViewText(R.id.widget_streak_meta, meta);
        views.setTextColor(R.id.widget_streak_label, accent);
        views.setImageViewBitmap(R.id.widget_streak_bg, backgroundBitmap(snap.theme));
        views.setImageViewBitmap(R.id.widget_streak_calendar, streakCalendarBitmap(context, accent));
        views.setOnClickPendingIntent(R.id.widget_streak_root, openApp(context, 12));
        manager.updateAppWidget(ids, views);
    }

    static Bitmap streakCalendarBitmap(Context context, int accent) {
        int width = 720, height = 260, cell = 27, gap = 7;
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.FILL);
        String raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_HABITS, "[]");
        int[] levels = new int[56];
        try {
            JSONArray habits = new JSONArray(raw);
            if (habits.length() > 0) {
                JSONArray days = habits.getJSONObject(0).optJSONArray("days");
                if (days != null) for (int i = 0; i < Math.min(56, days.length()); i++) levels[i] = days.optInt(i, 0);
            }
        } catch (Exception ignored) {}
        for (int i = 0; i < 56; i++) {
            int col = i / 7, row = i % 7;
            int level = levels[i];
            paint.setColor(level == 0 ? Color.parseColor("#DDE0E4") : blend(Color.WHITE, accent, level / 4f));
            canvas.drawRoundRect(new RectF(col * (cell + gap), row * (cell + gap), col * (cell + gap) + cell, row * (cell + gap) + cell), 6, 6, paint);
        }
        return bitmap;
    }

    static int blend(int a, int b, float amount) {
        float t = Math.max(0f, Math.min(1f, amount));
        return Color.rgb((int)(Color.red(a) + (Color.red(b) - Color.red(a)) * t), (int)(Color.green(a) + (Color.green(b) - Color.green(a)) * t), (int)(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }

    static PendingIntent openApp(Context context, int requestCode) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    static int background(String theme) {
        if ("mist".equals(theme)) return Color.parseColor("#EAF3FC");
        if ("sage".equals(theme)) return Color.parseColor("#E9F5EE");
        if ("sand".equals(theme)) return Color.parseColor("#FBF3E6");
        if ("lilac".equals(theme)) return Color.parseColor("#F3EEFB");
        if ("rose".equals(theme)) return Color.parseColor("#FBEEEE");
        return Color.WHITE;
    }

    static Bitmap backgroundBitmap(String theme) {
        int width = 720;
        int height = 360;
        float radius = 68f;
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(background(theme));
        canvas.drawRoundRect(new RectF(0, 0, width, height), radius, radius, paint);
        return bitmap;
    }

    static int accent(String theme) {
        if ("mist".equals(theme)) return Color.parseColor("#1F4E79");
        if ("sage".equals(theme)) return Color.parseColor("#1F5C45");
        if ("sand".equals(theme)) return Color.parseColor("#8A5A2B");
        if ("lilac".equals(theme)) return Color.parseColor("#5B2B6F");
        if ("rose".equals(theme)) return Color.parseColor("#8A3B3B");
        return Color.parseColor("#1C1C1E");
    }

    static Bitmap ringBitmap(int percent, int accent) {
        int size = 192;
        int stroke = 16;
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setStrokeCap(Paint.Cap.ROUND);
        RectF rect = new RectF(stroke, stroke, size - stroke, size - stroke);
        paint.setColor(Color.parseColor("#E4E7EB"));
        canvas.drawArc(rect, -90f, 360f, false, paint);
        paint.setColor(accent);
        canvas.drawArc(rect, -90f, percent * 3.6f, false, paint);
        return bitmap;
    }

    static Snapshot load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Snapshot snap = new Snapshot();
        snap.theme = prefs.getString(KEY_THEME, "paper");
        List<Item> items = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(prefs.getString(KEY_TASKS, "[]"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.getJSONObject(i);
                Item item = new Item();
                item.id = object.optString("id", "");
                item.title = object.optString("t", "");
                item.tag = object.optString("g", "");
                item.done = object.optBoolean("d", false);
                item.created = object.optLong("c", 0);
                item.finished = object.optLong("f", 0);
                if (object.has("o") && !object.isNull("o")) item.order = object.optLong("o");
                items.add(item);
            }
        } catch (Exception ignored) {
            /* Corrupt cache falls back to an empty state. */
        }
        snap.total = items.size();
        Item best = null;
        long bestOrder = Long.MAX_VALUE;
        for (Item item : items) {
            if (item.done) {
                snap.done++;
                continue;
            }
            long order = item.order != null ? item.order : -item.created;
            if (best == null || order < bestOrder) {
                best = item;
                bestOrder = order;
            }
        }
        snap.next = best;
        return snap;
    }

    static final class Item {
        String id = "";
        String title = "";
        String tag = "";
        boolean done;
        long created;
        long finished;
        Long order;
    }

    static final class Snapshot {
        String theme = "paper";
        int total;
        int done;
        Item next;

        int percent() {
            return total == 0 ? 0 : Math.round(done * 100f / total);
        }
    }
}
