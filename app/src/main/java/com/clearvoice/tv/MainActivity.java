package com.clearvoice.tv;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public final class MainActivity extends Activity {
    private static final int BG=0xff101419, PANEL=0xff1b222a, TEXT=0xfff1f4f5, MUTED=0xffa8b4bf, ACCENT=0xffb9ef75;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private TextView status, selected, voiceValue, backgroundValue, compressionValue;
    private Button toggle;
    private SeekBar voice, background, compression;
    private boolean syncing=false;
    private final Runnable refresh=new Runnable(){ public void run(){ renderStatus(); ui.postDelayed(this,500); }};
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.setClipToPadding(false);
        scroll.setBackgroundColor(BG); scroll.setPadding(dp(32),dp(22),dp(32),dp(20));
        LinearLayout page=column(); scroll.addView(page,new ScrollView.LayoutParams(-1,-2));
        LinearLayout header=row(); header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout brand=column(); brand.addView(label("CLEARVOICE / TV",13,ACCENT,true));
        brand.addView(label("Make every word clearer.",27,TEXT,true));
        header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        toggle=button("Enable"); header.addView(toggle,new LinearLayout.LayoutParams(dp(170),dp(52)));
        toggle.setOnClickListener(v->toggleAudio()); page.addView(header); gap(page,12);
        status=label("Off • Original audio",15,MUTED,false); status.setPadding(dp(14),dp(12),dp(14),dp(12));
        status.setBackground(round(PANEL,12,0)); page.addView(status,new LinearLayout.LayoutParams(-1,-2)); gap(page,14);
        selected=label("PRESETS",13,ACCENT,true); page.addView(selected); gap(page,7);
        LinearLayout presets=row(); addPreset(presets,"Movie",Profile.movie()); addPreset(presets,"Night",Profile.night()); addPreset(presets,"Speech",Profile.speech()); addPreset(presets,"Neutral",Profile.neutral()); page.addView(presets);
        gap(page,13);
        LinearLayout controls=column(); controls.setPadding(dp(16),dp(10),dp(16),dp(10)); controls.setBackground(round(PANEL,14,0));
        voiceValue=label("",16,ACCENT,true); voice=addSlider(controls,"Dialogue clarity","Emphasizes speech-range frequencies",voiceValue);
        backgroundValue=label("",16,ACCENT,true); background=addSlider(controls,"Background reduction","Cuts bass and upper-frequency energy; not music isolation",backgroundValue);
        compressionValue=label("",16,ACCENT,true); compression=addSlider(controls,"Loud sound control","Reduces peaks when the dynamics engine is available",compressionValue);
        page.addView(controls); gap(page,14);
        LinearLayout actions=row(); Button retry=button("Recheck audio engine"), help=button("Compatibility & help");
        actions.addView(retry,new LinearLayout.LayoutParams(0,dp(48),1)); LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(0,dp(48),1); hp.leftMargin=dp(10); actions.addView(help,hp); page.addView(actions);
        retry.setOnClickListener(v->enableAudio()); help.setOnClickListener(v->showHelp());
        gap(page,12); page.addView(label("Experimental • Android 9+ • Offline • No microphone or account",13,MUTED,false));
        setContentView(scroll); setProfile(Prefs.load(this),false); renderStatus(); toggle.requestFocus();
    }
    private void toggleAudio(){
        if(AudioService.active || AudioService.starting){
            stopService(new Intent(this,AudioService.class)); AudioService.message="Off • Original audio"; AudioService.starting=false; renderStatus();
        } else enableAudio();
    }
    private void enableAudio(){
        if(AudioService.starting)return;
        try {
            AudioService.starting=true; AudioService.message="Checking audio engine…";
            startForegroundService(new Intent(this,AudioService.class).setAction(AudioService.ENABLE)); renderStatus();
            if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED && !Prefs.store(this).getBoolean("asked_notifications",false)){
                Prefs.store(this).edit().putBoolean("asked_notifications",true).apply();
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},100);
            }
        } catch(RuntimeException e){ AudioService.starting=false; AudioService.message="Could not start • "+AudioEngine.describe(e); renderStatus(); }
    }
    private void showHelp(){
        new android.app.AlertDialog.Builder(this).setTitle("Test your TV")
        .setMessage("Device: "+Build.MANUFACTURER+" "+Build.MODEL+"\nAndroid "+Build.VERSION.RELEASE+" (API "+Build.VERSION.SDK_INT+")\n\n1. Enable ClearVoice and open YouTube or another streaming app using Home.\n2. Play a dialogue-heavy scene. Compare the same scene with ClearVoice off and on.\n3. If there is no change, try PCM / stereo output in TV sound settings and turn off competing sound enhancements.\n4. Recheck the engine after changing output.\n\nAn attached effect is not proof that every app's audio is processed. HDMI inputs, passthrough, offloaded and protected audio may bypass it. No AI separation in this version. The service stops if Android kills it; enable again after reboot.")
        .setPositiveButton("OK",null).show();
    }
    private void renderStatus(){
        if(toggle==null)return;
        toggle.setText(AudioService.starting?"Cancel":AudioService.active?"Turn off":"Enable");
        status.setText(AudioService.message); status.setTextColor(AudioService.active?ACCENT:MUTED);
    }
    private void addPreset(LinearLayout row,String name,Profile p){
        Button b=button(name); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1); if(row.getChildCount()>0)lp.leftMargin=dp(8); row.addView(b,lp);
        b.setOnClickListener(v->setProfile(p,true));
    }
    private SeekBar addSlider(LinearLayout parent,String name,String detail,TextView value){
        LinearLayout top=row(); top.setGravity(Gravity.CENTER_VERTICAL); top.addView(label(name,17,TEXT,true),new LinearLayout.LayoutParams(0,-2,1)); top.addView(value); parent.addView(top);
        parent.addView(label(detail,13,MUTED,false));
        SeekBar bar=new SeekBar(this); bar.setMax(100); bar.setKeyProgressIncrement(5); bar.setFocusable(true); bar.setContentDescription(name);
        bar.setProgressTintList(ColorStateList.valueOf(ACCENT)); bar.setThumbTintList(ColorStateList.valueOf(ACCENT)); bar.setProgressBackgroundTintList(ColorStateList.valueOf(0xff53616d));
        bar.setBackground(focusBackground(PANEL)); bar.setPadding(dp(10),dp(4),dp(10),dp(4)); parent.addView(bar,new LinearLayout.LayoutParams(-1,dp(38)));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int progress,boolean fromUser){ if(fromUser&&!syncing)onControlsChanged(); }
            public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}
        }); gap(parent,6); return bar;
    }
    private void setProfile(Profile p,boolean persist){ syncing=true; voice.setProgress(p.voice); background.setProgress(p.background); compression.setProgress(p.compression); syncing=false; updateLabels(p); if(persist)saveAndApply(p); }
    private void onControlsChanged(){ Profile p=new Profile(voice.getProgress(),background.getProgress(),compression.getProgress()); updateLabels(p); saveAndApply(p); }
    private void updateLabels(Profile p){
        voiceValue.setText(p.voice+"%"); backgroundValue.setText(p.background+"%"); compressionValue.setText(p.compression+"%");
        String name=matches(p,Profile.movie())?"Movie":matches(p,Profile.night())?"Night":matches(p,Profile.speech())?"Speech":matches(p,Profile.neutral())?"Neutral":"Custom";
        selected.setText("PRESETS  /  "+name.toUpperCase(java.util.Locale.ROOT));
    }
    private static boolean matches(Profile a,Profile b){return a.voice==b.voice&&a.background==b.background&&a.compression==b.compression;}
    private void saveAndApply(Profile p){ Prefs.save(this,p); if(AudioService.active){ try{startService(new Intent(this,AudioService.class).setAction(AudioService.UPDATE));}catch(RuntimeException e){AudioService.message="Update failed • "+AudioEngine.describe(e); renderStatus();} } }
    @Override protected void onResume(){super.onResume();ui.removeCallbacks(refresh);ui.post(refresh);}
    @Override protected void onPause(){ui.removeCallbacks(refresh);super.onPause();}
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);return l;}
    private void gap(LinearLayout l,int h){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(h)));}
    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private GradientDrawable round(int fill,int radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(2),stroke);return d;}
    private StateListDrawable focusBackground(int normal){StateListDrawable d=new StateListDrawable();d.addState(new int[]{android.R.attr.state_pressed},round(0xff34472c,10,ACCENT));d.addState(new int[]{android.R.attr.state_focused},round(0xff293b29,10,ACCENT));d.addState(new int[]{},round(normal,10,0));return d;}
    private Button button(String text){Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextColor(TEXT);b.setTextSize(15);b.setFocusable(true);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(dp(10),0,dp(10),0);b.setBackground(focusBackground(PANEL));return b;}
}
