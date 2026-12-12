package com.gtcustomlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.content.Intent;
import android.content.pm.PackageManager;
import org.luaj.vm2.Globals;
import org.luaj.vm2.lib.jse.JsePlatform;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private final int bg = Color.rgb(14, 18, 28);
    private final int panel = Color.rgb(25, 32, 47);
    private final int accent = Color.rgb(80, 150, 255);
    private EditText editor;
    private TextView console;
    private TextView status;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private File scriptsDir;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        scriptsDir = new File(getFilesDir(), "scripts");
        if (!scriptsDir.exists()) scriptsDir.mkdirs();
        buildUi();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(bg);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(24));
        scroll.addView(root);

        TextView brand = new TextView(this);
        brand.setText("GT CUSTOM LAUNCHER");
        brand.setTextColor(Color.WHITE);
        brand.setTextSize(22);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(brand);

        TextView subtitle = new TextView(this);
        subtitle.setText("GTCL  •  Android  •  No Root");
        subtitle.setTextColor(0xFF9EABC2);
        subtitle.setTextSize(12);
        root.addView(subtitle, margin(0, 4, 0, 18));

        status = new TextView(this);
        status.setText("Lua runtime siap • Mode sandbox");
        status.setTextColor(0xFF7DDEA8);
        status.setTextSize(13);
        status.setPadding(dp(12), dp(12), dp(12), dp(12));
        status.setBackgroundColor(panel);
        root.addView(status, margin(0, 0, 0, 14));

        Button launch = button("BUKA GROWTOPIA");
        launch.setOnClickListener(v -> launchGrowtopia());
        root.addView(launch, match());

        TextView editorTitle = heading("Lua Script Editor");
        root.addView(editorTitle, margin(0, 20, 0, 8));

        editor = new EditText(this);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setTextColor(Color.WHITE);
        editor.setHintTextColor(0xFF8190A8);
        editor.setHint("-- Tulis Lua di sini\nprint('Hello from GTCL!')");
        editor.setTextSize(14);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setPadding(dp(12), dp(12), dp(12), dp(12));
        editor.setMinLines(9);
        editor.setBackgroundColor(panel);
        root.addView(editor, match());

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button run = button("JALANKAN");
        Button save = button("SIMPAN");
        Button load = button("BUKA SCRIPT");
        actions.addView(run, new LinearLayout.LayoutParams(0, dp(48), 1));
        actions.addView(save, new LinearLayout.LayoutParams(0, dp(48), 1));
        actions.addView(load, new LinearLayout.LayoutParams(0, dp(48), 1));
        root.addView(actions, margin(0, 10, 0, 0));
        run.setOnClickListener(v -> runLua());
        save.setOnClickListener(v -> saveScript());
        load.setOnClickListener(v -> chooseScript());

        root.addView(heading("Lua Console"), margin(0, 20, 0, 8));
        console = new TextView(this);
        console.setText("GTCL console siap.\n");
        console.setTextColor(0xFFB8C7DC);
        console.setTextSize(12);
        console.setTypeface(Typeface.MONOSPACE);
        console.setPadding(dp(12), dp(12), dp(12), dp(12));
        console.setMinHeight(dp(110));
        console.setBackgroundColor(Color.rgb(8, 11, 18));
        root.addView(console, match());

        TextView note = new TextView(this);
        note.setText("Catatan: Lua berjalan di sandbox GTCL, bukan di dalam proses Growtopia. Fitur ini tidak mengubah game atau server.");
        note.setTextColor(0xFF8E9BB0);
        note.setTextSize(11);
        root.addView(note, margin(0, 14, 0, 0));

        setContentView(scroll);
    }

    private void launchGrowtopia() {
        String pkg = "com.rtsoft.growtopia";
        PackageManager pm = getPackageManager();
        Intent intent = pm.getLaunchIntentForPackage(pkg);
        if (intent == null) {
            new AlertDialog.Builder(this).setTitle("Growtopia tidak ditemukan")
                .setMessage("Pastikan Growtopia resmi sudah terpasang. Jika package game berbeda pada perangkatmu, launcher perlu disesuaikan.")
                .setPositiveButton("OK", null).show();
            return;
        }
        startActivity(intent);
    }

    private void runLua() {
        final String code = editor.getText().toString();
        console.setText("Menjalankan script...\n");
        worker.execute(() -> {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            String result;
            try {
                Globals globals = JsePlatform.standardGlobals();
                PrintStream stream = new PrintStream(bytes, true, "UTF-8");
                globals.STDOUT = stream;
                globals.STDERR = stream;
                globals.load(code, "GTCL script").call();
                stream.flush();
                result = bytes.toString("UTF-8");
                if (result.isEmpty()) result = "Script selesai tanpa output.";
            } catch (Throwable e) {
                result = bytes.toString() + "\nERROR: " + e.getMessage();
            }
            final String output = result;
            runOnUiThread(() -> console.setText(output));
        });
    }

    private void saveScript() {
        EditText name = new EditText(this);
        name.setSingleLine(true);
        name.setHint("contoh: script_saya.lua");
        new AlertDialog.Builder(this).setTitle("Simpan script")
            .setView(name).setPositiveButton("Simpan", (d, w) -> {
                String filename = name.getText().toString().trim();
                if (filename.isEmpty()) filename = "script_saya.lua";
                filename = filename.replaceAll("[^a-zA-Z0-9._-]", "_");
                if (!filename.endsWith(".lua")) filename += ".lua";
                try (FileOutputStream out = new FileOutputStream(new File(scriptsDir, filename))) {
                    out.write(editor.getText().toString().getBytes(StandardCharsets.UTF_8));
                    console.setText("Tersimpan: " + filename);
                } catch (Exception e) { console.setText("Gagal menyimpan: " + e.getMessage()); }
            }).setNegativeButton("Batal", null).show();
    }

    private void chooseScript() {
        File[] files = scriptsDir.listFiles((dir, name) -> name.endsWith(".lua"));
        if (files == null || files.length == 0) {
            console.setText("Belum ada script tersimpan.");
            return;
        }
        Arrays.sort(files);
        String[] names = new String[files.length];
        for (int i = 0; i < files.length; i++) names[i] = files[i].getName();
        new AlertDialog.Builder(this).setTitle("Pilih script")
            .setItems(names, (d, which) -> {
                try {
                    byte[] data = java.nio.file.Files.readAllBytes(files[which].toPath());
                    editor.setText(new String(data, StandardCharsets.UTF_8));
                    console.setText("Dibuka: " + names[which]);
                } catch (Exception e) { console.setText("Gagal membuka: " + e.getMessage()); }
            }).setNegativeButton("Tutup", null).show();
    }

    private TextView heading(String text) {
        TextView t = new TextView(this); t.setText(text); t.setTextColor(Color.WHITE);
        t.setTextSize(17); t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    private Button button(String text) {
        Button b = new Button(this); b.setText(text); b.setTextColor(Color.WHITE);
        b.setTextSize(11); b.setAllCaps(false); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));
        return b;
    }
    private LinearLayout.LayoutParams match() {
        return new LinearLayout.LayoutParams(-1, -2);
    }
    private LinearLayout.LayoutParams margin(int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(dp(l), dp(t), dp(r), dp(b)); return p;
    }
    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    @Override protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
}
