package com.gtcustomlauncher;

import android.app.*;
import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import java.util.List;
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
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import android.provider.Settings;
import android.net.Uri;

public class MainActivity extends Activity {
    final int BG=0xFF0C111C, CARD=0xFF172033, ACC=0xFF6597FF, FG=0xFFF0F4FC, MUTED=0xFF9AAAC3;
    LinearLayout body; EditText editor; String output="GTCL console siap.\n"; File scripts; ExecutorService worker=Executors.newSingleThreadExecutor();
    private volatile Future<?> runningTask;
    private final AtomicBoolean stopRequested = new AtomicBoolean(false);
    public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);scripts=new File(getFilesDir(),"scripts");scripts.mkdirs(); shell(); home();}
    void shell(){LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(16),dp(16),dp(16),dp(10));root.setBackgroundColor(BG);
        TextView brand=txt("GT CUSTOM LAUNCHER   •   v4.0",19,FG,true);root.addView(brand);root.addView(txt("Modern Lua workspace · No root",11,MUTED,false));
        body=new LinearLayout(this);body.setOrientation(1);ScrollView sc=new ScrollView(this);sc.addView(body);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout nav=new LinearLayout(this);String[] pages={"Home","Lua Manager","Editor","Console","API","Package"};for(String p:pages){Button x=small(p);x.setOnClickListener(v->page(p));nav.addView(x,new LinearLayout.LayoutParams(0,dp(48),1));}root.addView(nav);setContentView(root);}
    void page(String p){body.removeAllViews();switch(p){case "Home":home();break;case "Editor":editorPage();break;case "Scripts":case "Lua Manager":scriptsPage();break;case "Console":consolePage();break;case "API":apiPage();break;case "Package":packagePage();break;}}
    void home(){
        cardTitle("Dashboard","Lua Manager · Floating","Kelola file .lua, jalankan script Lua standar, dan buka floating editor.");
        Button manager=primary("OPEN LUA MANAGER");manager.setOnClickListener(v->page("Lua Manager"));body.addView(manager,margin(0,8,0,8));
        Button floating=small("START FLOATING MENU");floating.setOnClickListener(v->startFloating());body.addView(floating,margin(0,0,0,10));
        Button launch=primary("OPEN TARGET APP");launch.setOnClickListener(v->launchTarget());body.addView(launch,margin(0,0,0,10));
        String pkg=prefs().getString("target_package","com.rtsoft.growtopia");String name=prefs().getString("game_name","Growtopia");
        cardTitle("TARGET APP",name,pkg);Button settings=small("PACKAGE PATH SETTINGS");settings.setOnClickListener(v->page("Package"));body.addView(settings);
    }
    void startFloating(){
        if(!Settings.canDrawOverlays(this)){Intent i=new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()));startActivity(i);toast("Izinkan tampil di atas aplikasi, lalu tekan Start Floating lagi.");return;}
        startService(new Intent(this,FloatingMenuService.class));toast("Floating Menu started.");
    }
    SharedPreferences prefs(){return getSharedPreferences("launcher_settings",MODE_PRIVATE);}
    void packagePage(){
        String pkg=prefs().getString("target_package","com.rtsoft.growtopia");
        String name=prefs().getString("game_name","Growtopia");
        cardTitle("Package Path","TARGET APPLICATION","Atur aplikasi yang dibuka oleh tombol Open Target App.");
        body.addView(txt("Current Package: "+pkg,13,FG,true),margin(0,6,0,6));
        body.addView(txt("Game Name: "+name,13,MUTED,false),margin(0,0,0,10));
        Button choose=primary("CHANGE PACKAGE PATH · PILIH APLIKASI");
        choose.setOnClickListener(v->chooseInstalledApp());body.addView(choose,margin(0,4,0,8));
        Button manual=small("CHANGE PACKAGE · INPUT PACKAGE ID");
        manual.setOnClickListener(v->editPackage());body.addView(manual,margin(0,0,0,8));
        Button rename=small("CHANGE NAME GAME");
        rename.setOnClickListener(v->editGameName());body.addView(rename,margin(0,0,0,8));
        Button open=small("OPEN TARGET APP");open.setOnClickListener(v->launchTarget());body.addView(open,margin(0,0,0,8));
        Button reset=small("RESET TO GROWTOPIA");reset.setOnClickListener(v->{prefs().edit().putString("target_package","com.rtsoft.growtopia").putString("game_name","Growtopia").apply();packagePage();});body.addView(reset);
    }
    void chooseInstalledApp(){
        Intent query=new Intent(Intent.ACTION_MAIN);query.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps=getPackageManager().queryIntentActivities(query,0);
        java.util.Collections.sort(apps,(a,b)->String.valueOf(a.loadLabel(getPackageManager())).compareToIgnoreCase(String.valueOf(b.loadLabel(getPackageManager()))));
        java.util.ArrayList<ResolveInfo> filtered=new java.util.ArrayList<>();
        java.util.ArrayList<String> labels=new java.util.ArrayList<>();
        for(ResolveInfo r:apps){String p=r.activityInfo.packageName;if(p.equals(getPackageName()))continue;filtered.add(r);labels.add(String.valueOf(r.loadLabel(getPackageManager()))+"  ·  "+p);}
        if(filtered.isEmpty()){toast("Tidak ada aplikasi yang bisa dibuka.");return;}
        new AlertDialog.Builder(this).setTitle("Pilih aplikasi target").setItems(labels.toArray(new String[0]),(d,w)->{
            ResolveInfo r=filtered.get(w);String p=r.activityInfo.packageName;String n=String.valueOf(r.loadLabel(getPackageManager()));
            prefs().edit().putString("target_package",p).putString("game_name",n).apply();packagePage();toast("Target diubah: "+n);
        }).setNegativeButton("Batal",null).show();
    }
    void editPackage(){
        EditText input=new EditText(this);input.setSingleLine(true);input.setHint("contoh: com.rtsoft.growtopia");input.setText(prefs().getString("target_package","com.rtsoft.growtopia"));
        new AlertDialog.Builder(this).setTitle("Change Package").setMessage("Masukkan package ID aplikasi target.").setView(input).setPositiveButton("Simpan",(d,w)->{
            String p=input.getText().toString().trim();if(!p.matches("[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)+")){toast("Format package ID tidak valid.");return;}
            prefs().edit().putString("target_package",p).apply();packagePage();toast("Package disimpan.");
        }).setNegativeButton("Batal",null).show();
    }
    void editGameName(){
        EditText input=new EditText(this);input.setSingleLine(true);input.setHint("Nama game");input.setText(prefs().getString("game_name","Growtopia"));
        new AlertDialog.Builder(this).setTitle("Change Name Game").setView(input).setPositiveButton("Simpan",(d,w)->{
            String n=input.getText().toString().trim();if(n.isEmpty()){toast("Nama tidak boleh kosong.");return;}
            prefs().edit().putString("game_name",n).apply();packagePage();
        }).setNegativeButton("Batal",null).show();
    }
    void launchTarget(){
        String p=prefs().getString("target_package","com.rtsoft.growtopia");
        Intent i=getPackageManager().getLaunchIntentForPackage(p);
        if(i==null){new AlertDialog.Builder(this).setMessage("Aplikasi tidak ditemukan atau tidak memiliki launcher activity: "+p).setPositiveButton("OK",null).show();return;}
        try{startActivity(i);}catch(Exception e){toast("Gagal membuka aplikasi: "+e.getMessage());}
    }
    void editorPage(){
        cardTitle("Lua Editor","STANDARD LUA FILE","Gunakan sintaks Lua biasa. Simpan sebagai file .lua di Lua Manager.");
        editor=new EditText(this);editor.setGravity(Gravity.TOP|Gravity.START);editor.setTextColor(FG);editor.setHintTextColor(MUTED);editor.setTypeface(Typeface.MONOSPACE);editor.setTextSize(13);editor.setMinLines(14);editor.setPadding(dp(12),dp(12),dp(12),dp(12));editor.setBackground(bg(CARD,12));
        editor.setText("print('Hello Lua')\\nfor i = 1, 5 do\\n  print('Step '..i)\\n  Sleep(300)\\nend");
        body.addView(editor,margin(0,10,0,10));
        Button run=primary("RUN LUA");run.setOnClickListener(v->runLua(editor.getText().toString()));body.addView(run);
        Button save=small("SAVE .LUA");save.setOnClickListener(v->save(editor.getText().toString()));body.addView(save);
        Button stop=small("STOP SCRIPT");stop.setOnClickListener(v->stopLua());body.addView(stop);
    }
    void runLua(String code){
        stopRequested.set(false);output="Starting Lua script...\\n";page("Console");
        runningTask=worker.submit(()->{
            StringBuilder log=new StringBuilder();
            try{
                Globals g=JsePlatform.standardGlobals();
                String[] blocked={"io","os","package","debug","luajava","dofile","loadfile","require"};
                for(String k:blocked)g.set(k,LuaValue.NIL);
                g.set("print",new VarArgFunction(){public Varargs invoke(Varargs a){for(int n=1;n<=a.narg();n++){if(n>1)log.append('\t');log.append(a.arg(n).tojstring());}log.append('\n');return LuaValue.NONE;}});
                g.set("Sleep",new OneArgFunction(){public LuaValue call(LuaValue a){try{long ms=Math.max(0,Math.min(60000,a.checklong()));if(stopRequested.get())throw new InterruptedException();Thread.sleep(ms);if(stopRequested.get())throw new InterruptedException();return LuaValue.NIL;}catch(InterruptedException e){Thread.currentThread().interrupt();throw new RuntimeException("Script stopped");}}});
                g.set("sleep",g.get("Sleep"));
                g.load(code,"Lua Manager script").call();
                if(log.length()==0)log.append("Script finished.\\n");
                log.append("\\n[Lua] Completed.");
            }catch(Throwable e){log.append("\\n[Lua] ").append(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage());}
            String result=log.toString();runOnUiThread(()->{output=result;page("Console");});
        });
    }
    void stopLua(){stopRequested.set(true);if(runningTask!=null)runningTask.cancel(true);output+="\\n[Lua] Stop requested.";page("Console");toast("Stop requested. Gunakan Sleep() berkala dalam loop.");}
    void scriptsPage(){
        cardTitle("Lua Manager","SAVED .LUA SCRIPTS","Script disimpan di folder privat aplikasi. Pilih file untuk Run, Edit, atau Delete.");
        Button newScript=primary("NEW LUA SCRIPT");newScript.setOnClickListener(v->editorPage());body.addView(newScript,margin(0,8,0,6));
        Button importScript=small("IMPORT .LUA FROM STORAGE");importScript.setOnClickListener(v->{Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);pick.addCategory(Intent.CATEGORY_OPENABLE);pick.setType("*/*");startActivityForResult(pick,411);});body.addView(importScript,margin(0,0,0,8));
        File[] list=scripts.listFiles((d,n)->n.toLowerCase().endsWith(".lua"));
        if(list==null||list.length==0){body.addView(txt("No saved .lua files yet.",13,MUTED,false));return;}
        Arrays.sort(list,(a,b)->a.getName().compareToIgnoreCase(b.getName()));
        for(File f:list){
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
            TextView name=txt(f.getName(),12,FG,true);row.addView(name,new LinearLayout.LayoutParams(0,dp(48),1));
            Button run=small("RUN"),edit=small("EDIT"),del=small("DEL");row.addView(run);row.addView(edit);row.addView(del);
            run.setOnClickListener(v->{try{runLua(new String(java.nio.file.Files.readAllBytes(f.toPath()),StandardCharsets.UTF_8));}catch(Exception e){toast(e.getMessage());}});
            edit.setOnClickListener(v->{try{editorPage();editor.setText(new String(java.nio.file.Files.readAllBytes(f.toPath()),StandardCharsets.UTF_8));}catch(Exception e){toast(e.getMessage());}});
            del.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("Delete "+f.getName()+"?").setPositiveButton("Delete",(d,w)->{f.delete();scriptsPage();}).setNegativeButton("Cancel",null).show());
            body.addView(row,margin(0,0,0,4));
        }
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==411&&resultCode==RESULT_OK&&data!=null&&data.getData()!=null){
            android.net.Uri uri=data.getData();
            try(InputStream in=getContentResolver().openInputStream(uri)){
                String raw=uri.getLastPathSegment();if(raw==null)raw="imported.lua";int cut=raw.lastIndexOf('/');if(cut>=0)raw=raw.substring(cut+1);
                raw=raw.replaceAll("[^a-zA-Z0-9._-]","_");if(!raw.toLowerCase().endsWith(".lua"))raw+=".lua";
                File out=new File(scripts,raw);if(in==null)throw new IOException("File tidak dapat dibaca.");
                try(FileOutputStream stream=new FileOutputStream(out)){byte[] buf=new byte[8192];int n;while((n=in.read(buf))>0)stream.write(buf,0,n);}
                toast("Imported: "+raw);page("Lua Manager");
            }catch(Exception e){toast("Import gagal: "+e.getMessage());}
        }
    }
    void save(String code){EditText name=new EditText(this);name.setSingleLine(true);name.setHint("namascript.lua");new AlertDialog.Builder(this).setTitle("Simpan script").setView(name).setPositiveButton("Simpan",(d,w)->{String n=name.getText().toString().trim().replaceAll("[^a-zA-Z0-9._-]","_");if(n.isEmpty())n="script";if(!n.endsWith(".lua"))n+=".lua";try(FileOutputStream o=new FileOutputStream(new File(scripts,n))){o.write(code.getBytes(StandardCharsets.UTF_8));toast("Tersimpan: "+n);}catch(Exception e){toast(e.getMessage());}}).setNegativeButton("Batal",null).show();}
    void consolePage(){cardTitle("Console","OUTPUT & ERROR","Hasil eksekusi script terakhir.");TextView t=txt(output,12,FG,false);t.setTypeface(Typeface.MONOSPACE);t.setPadding(dp(12),dp(12),dp(12),dp(12));t.setBackground(bg(0xFF080D16,10));body.addView(t);Button clear=small("CLEAR");clear.setOnClickListener(v->{output="";consolePage();});body.addView(clear);}
    void apiPage(){cardTitle("Lua Runtime","STANDARD LUA + SAFE HELPERS","File .lua berjalan dengan LuaJ. Helper Sleep() disediakan untuk jeda dan penghentian script yang kooperatif.");apiRow("print(value)","Tulis output ke Console.");apiRow("print(value)","Cetak teks ke Lua Console.");apiRow("Sleep(milliseconds)","Jeda eksekusi Lua; gunakan di dalam loop agar script dapat dihentikan.");cardTitle("Integration policy","SUPPORTED INTERFACES","API custom GTCL dapat diperluas. Integrasi Growtopia hanya melalui API resmi atau antarmuka yang diizinkan; tidak ada injeksi proses, bypass proteksi, atau manipulasi server.");}
    void apiRow(String a,String b){body.addView(txt(a,14,0xFFA9C4FF,true),margin(0,12,0,3));body.addView(txt(b,12,MUTED,false));}
    void cardTitle(String title,String subtitle,String desc){LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(15),dp(15),dp(15),dp(15));c.setBackground(bg(CARD,15));c.addView(txt(title.toUpperCase(),10,MUTED,true));c.addView(txt(subtitle,20,FG,true),margin(0,7,0,5));c.addView(txt(desc,12,MUTED,false));body.addView(c,margin(0,0,0,10));}
    TextView txt(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    Button primary(String s){Button b=small(s);b.setTextColor(Color.WHITE);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(ACC));return b;}
    Button small(String s){Button b=new Button(this);b.setText(s);b.setTextSize(10);b.setAllCaps(false);b.setTextColor(FG);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF263650));return b;}
    GradientDrawable bg(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
    LinearLayout.LayoutParams margin(int l,int t,int r,int b){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(dp(l),dp(t),dp(r),dp(b));return p;}
    int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    protected void onDestroy(){stopRequested.set(true);worker.shutdownNow();super.onDestroy();}
}
