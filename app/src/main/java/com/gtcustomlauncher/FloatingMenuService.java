package com.gtcustomlauncher;

import android.app.Service;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.IBinder;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.*;
import android.text.InputType;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;
import org.luaj.vm2.lib.OneArgFunction;
import org.luaj.vm2.lib.jse.JsePlatform;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

public class FloatingMenuService extends Service {
    private WindowManager wm;
    private WindowManager.LayoutParams bubbleParams, panelParams;
    private TextView bubble, console;
    private LinearLayout panel;
    private EditText editor;
    private boolean panelVisible = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService luaWorker = Executors.newSingleThreadExecutor();
    private Future<?> runningTask;
    private final AtomicBoolean stopRequested = new AtomicBoolean(false);
    private final StringBuilder logBuffer = new StringBuilder("GTCL Floating Console siap.\\n");
    private File scriptsDir;

    private int dp(float n) { return (int)(n * getResources().getDisplayMetrics().density + 0.5f); }

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        scriptsDir = new File(getFilesDir(), "scripts");
        if (!scriptsDir.exists()) scriptsDir.mkdirs();
        createBubble();
    }

    private WindowManager.LayoutParams params(int w, int h, int gravity) {
        int type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        return new WindowManager.LayoutParams(w, h, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
    }

    private GradientDrawable bg(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private Button button(String value, boolean primary) {
        Button b = new Button(this);
        b.setText(value); b.setTextSize(10); b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
            primary ? Color.rgb(75, 125, 235) : Color.rgb(48, 61, 84)));
        return b;
    }

    private void createBubble() {
        bubble = text("GT", 15, Color.WHITE, true);
        bubble.setGravity(Gravity.CENTER);
        bubble.setBackground(bg(Color.rgb(65, 119, 235), 30));
        bubbleParams = params(dp(54), dp(54), Gravity.TOP | Gravity.START);
        bubbleParams.x = dp(12); bubbleParams.y = dp(180);
        bubbleParams.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
        bubble.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY; int startX, startY; long downTime;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = e.getRawX(); downY = e.getRawY();
                        startX = bubbleParams.x; startY = bubbleParams.y;
                        downTime = System.currentTimeMillis(); return true;
                    case MotionEvent.ACTION_MOVE:
                        bubbleParams.x = startX + (int)(e.getRawX() - downX);
                        bubbleParams.y = startY + (int)(e.getRawY() - downY);
                        try { wm.updateViewLayout(bubble, bubbleParams); } catch (Exception ignored) {}
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (Math.abs(e.getRawX()-downX) < dp(8) &&
                            Math.abs(e.getRawY()-downY) < dp(8)) togglePanel();
                        return true;
                }
                return false;
            }
        });
        wm.addView(bubble, bubbleParams);
    }

    private void togglePanel() {
        if (panelVisible) { hidePanel(); return; }
        showPanel();
    }

    private void showPanel() {
        if (panel != null) { try { wm.removeView(panel); } catch (Exception ignored) {} }
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(12), dp(14), dp(12));
        panel.setBackground(bg(Color.rgb(18, 25, 39), 18));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text("GTCL FLOATING MENU", 14, Color.WHITE, true);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        Button close = button("TUTUP", false);
        head.addView(close);
        close.setOnClickListener(v -> hidePanel());
        panel.addView(head);

        TextView hint = text("Lua berjalan di sandbox GTCL, terpisah dari proses game.", 10,
            Color.rgb(160, 174, 198), false);
        panel.addView(hint);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button run = button("RUN LUA", true);
        Button scripts = button("SCRIPT HUB", false);
        Button launch = button("GROWTOPIA", false);
        Button stop = button("STOP LUA", false);
        actions.addView(run, new LinearLayout.LayoutParams(0, dp(46), 1));
        actions.addView(scripts, new LinearLayout.LayoutParams(0, dp(46), 1));
        actions.addView(launch, new LinearLayout.LayoutParams(0, dp(46), 1));
        actions.addView(stop, new LinearLayout.LayoutParams(0, dp(46), 1));
        panel.addView(actions);

        editor = new EditText(this);
        editor.setText("-- GTCL Floating Lua\\nprint('GTCL berjalan di atas aplikasi')\\ngtcl.log('Floating Executor aktif')");
        editor.setTextColor(Color.WHITE);
        editor.setHintTextColor(Color.GRAY);
        editor.setTextSize(11);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setMinLines(5);
        editor.setPadding(dp(10), dp(10), dp(10), dp(10));
        editor.setBackground(bg(Color.rgb(8, 13, 22), 10));
        panel.addView(editor, new LinearLayout.LayoutParams(-1, dp(132)));

        console = text(logBuffer.toString(), 10, Color.rgb(181, 204, 232), false);
        console.setTypeface(Typeface.MONOSPACE);
        console.setPadding(dp(8), dp(8), dp(8), dp(8));
        console.setBackground(bg(Color.rgb(8, 13, 22), 10));
        ScrollView logScroll = new ScrollView(this);
        logScroll.addView(console);
        panel.addView(logScroll, new LinearLayout.LayoutParams(-1, dp(86)));

        run.setOnClickListener(v -> executeLua(editor.getText().toString()));
        scripts.setOnClickListener(v -> showScripts());
        launch.setOnClickListener(v -> openGrowtopia());
        stop.setOnClickListener(v -> stopLua());

        panelParams = params(-1, -2, Gravity.CENTER);
        panelParams.width = getResources().getDisplayMetrics().widthPixels - dp(28);
        panelParams.height = -2;
        panelParams.gravity = Gravity.CENTER;
        panelParams.flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL;
        wm.addView(panel, panelParams);
        panelVisible = true;
    }

    private void hidePanel() {
        if (panel != null) {
            try { wm.removeView(panel); } catch (Exception ignored) {}
            panel = null;
        }
        panelVisible = false;
    }

    private void executeLua(String code) {
        stopRequested.set(false);
        appendLog("Starting Lua script...");
        runningTask = luaWorker.submit(() -> {
            StringBuilder output = new StringBuilder();
            try {
                Globals g = JsePlatform.standardGlobals();
                String[] blocked = {"io", "os", "package", "debug", "luajava", "dofile", "loadfile", "require"};
                for (String key : blocked) g.set(key, LuaValue.NIL);
                g.set("print", new VarArgFunction() {
                    @Override public Varargs invoke(Varargs a) {
                        for (int i=1;i<=a.narg();i++) { if (i>1) output.append('\\t'); output.append(a.arg(i).tojstring()); }
                        output.append('\\n'); return LuaValue.NONE;
                    }
                });
                g.set("Sleep", new OneArgFunction() {
                    @Override public LuaValue call(LuaValue a) {
                        try {
                            long ms = Math.max(0, Math.min(60000, a.checklong()));
                            if (stopRequested.get()) throw new InterruptedException();
                            Thread.sleep(ms);
                            if (stopRequested.get()) throw new InterruptedException();
                            return LuaValue.NIL;
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            throw new RuntimeException("Script stopped");
                        }
                    }
                });
                g.set("sleep", g.get("Sleep"));
                g.load(code, "Floating Lua script").call();
                if (output.length()==0) output.append("Script finished.\\n");
                output.append("Execution completed.");
            } catch (Throwable e) {
                output.append("[Lua] ").append(e.getMessage()==null ? e.getClass().getSimpleName() : e.getMessage());
            }
            appendLog(output.toString());
        });
    }

    private void stopLua() {
        stopRequested.set(true);
        if (runningTask != null) runningTask.cancel(true);
        appendLog("Stop requested. Use Sleep(milliseconds) inside loops.");
    }

    private void appendLog(String value) {
        handler.post(() -> {
            logBuffer.append(value).append("\\n");
            if (logBuffer.length() > 7000) logBuffer.delete(0, logBuffer.length()-7000);
            if (console != null) console.setText(logBuffer.toString());
        });
    }

    private void showScripts() {
        File[] files = scriptsDir.listFiles((dir, name) -> name.endsWith(".lua"));
        if (files == null || files.length == 0) {
            appendLog("Script Hub: belum ada file .lua tersimpan dari editor utama.");
            return;
        }
        String[] names = new String[files.length];
        for (int i=0;i<files.length;i++) names[i]=files[i].getName();
        new AlertDialog.Builder(this).setTitle("GTCL Script Hub")
            .setItems(names, (d, which) -> {
                try {
                    String code = new String(java.nio.file.Files.readAllBytes(files[which].toPath()), StandardCharsets.UTF_8);
                    if (editor != null) editor.setText(code);
                    appendLog("Script dimuat: " + names[which] + ". Tekan RUN LUA.");
                } catch (Exception e) { appendLog("Gagal membaca script: " + e.getMessage()); }
            }).setNegativeButton("Tutup", null).show();
    }

    private void openGrowtopia() {
        String target = getSharedPreferences("launcher_settings", MODE_PRIVATE).getString("target_package", "com.rtsoft.growtopia");
        Intent i = getPackageManager().getLaunchIntentForPackage(target);
        if (i == null) appendLog("Aplikasi target tidak ditemukan: " + target);
        else {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override public void onDestroy() {
        try { if (bubble != null) wm.removeView(bubble); } catch (Exception ignored) {}
        hidePanel();
        stopRequested.set(true);
        luaWorker.shutdownNow();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
