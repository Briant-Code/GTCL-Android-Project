package com.gtcustomlauncher;

import android.app.*;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import org.luaj.vm2.*;
import org.luaj.vm2.lib.OneArgFunction;
import org.luaj.vm2.lib.VarArgFunction;
import org.luaj.vm2.lib.jse.JsePlatform;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    final int BG=0xFF0C111C, CARD=0xFF172033, ACC=0xFF6597FF, FG=0xFFF0F4FC, MUTED=0xFF9AAAC3;
    LinearLayout body; EditText editor; String output="GTCL console siap.\n"; File scripts; ExecutorService worker=Executors.newSingleThreadExecutor();
    public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);scripts=new File(getFilesDir(),"scripts");scripts.mkdirs(); shell(); home();}
    void shell(){LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(16),dp(16),dp(16),dp(10));root.setBackgroundColor(BG);
        TextView brand=txt("GT CUSTOM LAUNCHER   •   v2.0",19,FG,true);root.addView(brand);root.addView(txt("Modern Lua workspace · No root",11,MUTED,false));
        body=new LinearLayout(this);body.setOrientation(1);ScrollView sc=new ScrollView(this);sc.addView(body);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout nav=new LinearLayout(this);String[] pages={"Home","Editor","Scripts","Console","API"};for(String p:pages){Button x=small(p);x.setOnClickListener(v->page(p));nav.addView(x,new LinearLayout.LayoutParams(0,dp(48),1));}root.addView(nav);setContentView(root);}
    void page(String p){body.removeAllViews();switch(p){case "Home":home();break;case "Editor":editorPage();break;case "Scripts":scriptsPage();break;case "Console":consolePage();break;case "API":apiPage();break;}}
    void home(){cardTitle("Dashboard","Build. Script. Explore.","GTCL memiliki Lua runtime, editor, penyimpanan script, console, dan API milik sendiri.");Button launch=primary("BUKA GROWTOPIA");launch.setOnClickListener(v->{Intent i=getPackageManager().getLaunchIntentForPackage("com.rtsoft.growtopia");if(i==null)new AlertDialog.Builder(this).setMessage("Growtopia resmi tidak ditemukan. Pastikan game sudah terpasang.").setPositiveButton("OK",null).show();else startActivity(i);});body.addView(launch,margin(0,10,0,10));cardTitle("MODULES","Lua Engine · Script Hub · Console","Semua modul berjalan di aplikasi GTCL.");cardTitle("INTEGRATION","Sandbox + API yang diizinkan","GTCL Lua API berjalan mandiri. Integrasi internal Growtopia memerlukan antarmuka resmi/izin yang sesuai.");}
    void editorPage(){cardTitle("Lua Editor","SCRIPT WORKSPACE","Tulis Lua lalu jalankan di sandbox GTCL.");editor=new EditText(this);editor.setGravity(Gravity.TOP|Gravity.START);editor.setTextColor(FG);editor.setHintTextColor(MUTED);editor.setTypeface(Typeface.MONOSPACE);editor.setTextSize(13);editor.setMinLines(12);editor.setPadding(dp(12),dp(12),dp(12),dp(12));editor.setBackground(bg(CARD,12));editor.setText("print('Hello from GTCL v2.0')\ngtcl.log('API aktif')\ngtcl.notify('Script selesai')\nprint('Versi: '..gtcl.version())");body.addView(editor,margin(0,10,0,10));Button run=primary("RUN SCRIPT");run.setOnClickListener(v->runLua(editor.getText().toString()));body.addView(run);Button save=small("SAVE SCRIPT");save.setOnClickListener(v->save(editor.getText().toString()));body.addView(save);}
    void runLua(String code){output="Running...\n";page("Console");worker.execute(()->{StringBuilder log=new StringBuilder();try{Globals g=JsePlatform.standardGlobals();String[] blocked={"io","os","package","debug","luajava","dofile","loadfile","require"};for(String k:blocked)g.set(k,LuaValue.NIL);
        g.set("print",new VarArgFunction(){public Varargs invoke(Varargs a){for(int n=1;n<=a.narg();n++){if(n>1)log.append('\t');log.append(a.arg(n).tojstring());}log.append('\n');return LuaValue.NONE;}});
        LuaTable api=new LuaTable();api.set("version",new OneArgFunction(){public LuaValue call(LuaValue a){return LuaValue.valueOf("2.0");}});api.set("appName",new OneArgFunction(){public LuaValue call(LuaValue a){return LuaValue.valueOf("GT Custom Launcher");}});api.set("log",new OneArgFunction(){public LuaValue call(LuaValue a){log.append("[GTCL] ").append(a.tojstring()).append('\n');return LuaValue.NONE;}});api.set("notify",new OneArgFunction(){public LuaValue call(LuaValue a){log.append("[NOTIFY] ").append(a.tojstring()).append('\n');return LuaValue.NONE;}});g.set("gtcl",api);g.load(code,"GTCL script").call();if(log.length()==0)log.append("Script selesai tanpa output.\n");log.append("\n[GTCL] Eksekusi selesai.");
        }catch(Throwable e){log.append("\n[ERROR] ").append(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage());}String result=log.toString();runOnUiThread(()->{output=result;page("Console");});});}
    void scriptsPage(){cardTitle("Script Manager","LOCAL LUA SCRIPTS","Script disimpan privat di penyimpanan aplikasi GTCL.");Button create=primary("BUAT SCRIPT BARU");create.setOnClickListener(v->editorPage());body.addView(create,margin(0,8,0,8));File[] list=scripts.listFiles((d,n)->n.endsWith(".lua"));if(list==null||list.length==0)body.addView(txt("Belum ada script tersimpan.",13,MUTED,false));else{Arrays.sort(list);for(File f:list){LinearLayout row=new LinearLayout(this);TextView name=txt(f.getName(),13,FG,true);row.addView(name,new LinearLayout.LayoutParams(0,dp(48),1));Button open=small("OPEN"),del=small("DEL");row.addView(open);row.addView(del);open.setOnClickListener(v->{try{String s=new String(java.nio.file.Files.readAllBytes(f.toPath()),StandardCharsets.UTF_8);editorPage();editor.setText(s);}catch(Exception e){toast(e.getMessage());}});del.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("Hapus "+f.getName()+"?").setPositiveButton("Hapus",(d,w)->{f.delete();scriptsPage();}).setNegativeButton("Batal",null).show());body.addView(row);}}}
    void save(String code){EditText name=new EditText(this);name.setSingleLine(true);name.setHint("namascript.lua");new AlertDialog.Builder(this).setTitle("Simpan script").setView(name).setPositiveButton("Simpan",(d,w)->{String n=name.getText().toString().trim().replaceAll("[^a-zA-Z0-9._-]","_");if(n.isEmpty())n="script";if(!n.endsWith(".lua"))n+=".lua";try(FileOutputStream o=new FileOutputStream(new File(scripts,n))){o.write(code.getBytes(StandardCharsets.UTF_8));toast("Tersimpan: "+n);}catch(Exception e){toast(e.getMessage());}}).setNegativeButton("Batal",null).show();}
    void consolePage(){cardTitle("Console","OUTPUT & ERROR","Hasil eksekusi script terakhir.");TextView t=txt(output,12,FG,false);t.setTypeface(Typeface.MONOSPACE);t.setPadding(dp(12),dp(12),dp(12),dp(12));t.setBackground(bg(0xFF080D16,10));body.addView(t);Button clear=small("CLEAR");clear.setOnClickListener(v->{output="";consolePage();});body.addView(clear);}
    void apiPage(){cardTitle("GTCL Lua API","BUILT-IN FUNCTIONS","Fungsi berikut tersedia di setiap script.");apiRow("print(value)","Tulis output ke Console.");apiRow("gtcl.log(message)","Catat pesan dengan label GTCL.");apiRow("gtcl.notify(message)","Catat notifikasi lokal di Console (bukan notifikasi sistem).");apiRow("gtcl.version()","Mengembalikan versi API: 2.0.");apiRow("gtcl.appName()","Mengembalikan nama aplikasi.");cardTitle("Integration policy","SUPPORTED INTERFACES","API custom GTCL dapat diperluas. Integrasi Growtopia hanya melalui API resmi atau antarmuka yang diizinkan; tidak ada injeksi proses, bypass proteksi, atau manipulasi server.");}
    void apiRow(String a,String b){body.addView(txt(a,14,0xFFA9C4FF,true),margin(0,12,0,3));body.addView(txt(b,12,MUTED,false));}
    void cardTitle(String title,String subtitle,String desc){LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(15),dp(15),dp(15),dp(15));c.setBackground(bg(CARD,15));c.addView(txt(title.toUpperCase(),10,MUTED,true));c.addView(txt(subtitle,20,FG,true),margin(0,7,0,5));c.addView(txt(desc,12,MUTED,false));body.addView(c,margin(0,0,0,10));}
    TextView txt(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    Button primary(String s){Button b=small(s);b.setTextColor(Color.WHITE);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(ACC));return b;}
    Button small(String s){Button b=new Button(this);b.setText(s);b.setTextSize(10);b.setAllCaps(false);b.setTextColor(FG);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF263650));return b;}
    GradientDrawable bg(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
    LinearLayout.LayoutParams margin(int l,int t,int r,int b){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(dp(l),dp(t),dp(r),dp(b));return p;}
    int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
}
