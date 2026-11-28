package com.clearvoice.tv;

import android.app.*;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

public final class AudioService extends Service {
    static final String ENABLE="com.clearvoice.tv.ENABLE", UPDATE="com.clearvoice.tv.UPDATE", STOP="com.clearvoice.tv.STOP";
    static volatile boolean active=false, starting=false;
    static volatile String message="Off • Original audio";
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final AudioEngine engine=new AudioEngine();
    private boolean foreground=false;
    private final Runnable monitor=new Runnable(){ public void run(){
        if (!active) return;
        if (!engine.healthy()) { fail("Audio effect was disabled or control was lost. Try enabling again."); return; }
        handler.postDelayed(this,2000);
    }};
    @Override public void onCreate(){ super.onCreate();
        NotificationChannel channel=new NotificationChannel("audio","Dialogue enhancement",NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        String action=intent==null?null:intent.getAction();
        if (STOP.equals(action) || action==null) { message="Off • Original audio"; stopSelf(); return START_NOT_STICKY; }
        if (!ENABLE.equals(action)&&!UPDATE.equals(action)) { stopSelf(); return START_NOT_STICKY; }
        if (UPDATE.equals(action)&&!active) { stopSelf(); return START_NOT_STICKY; }
        try {
            if (!foreground) { startForeground(1,notification("Checking output-mix support…")); foreground=true; }
            if (ENABLE.equals(action)) { message=engine.start(Prefs.load(this)); active=true; starting=false; }
            else { engine.update(Prefs.load(this)); message=engine.status(); }
            getSystemService(NotificationManager.class).notify(1,notification(message));
            handler.removeCallbacks(monitor); handler.postDelayed(monitor,2000);
        } catch (RuntimeException e) { fail(AudioEngine.describe(e)); }
        return START_NOT_STICKY;
    }
    private Notification notification(String text){
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,AudioService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this,"audio").setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setContentTitle("ClearVoice TV").setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text))
            .setContentIntent(open).setOngoing(true).addAction(new Notification.Action.Builder(null,"Turn off",stop).build()).build();
    }
    private void fail(String why){ message="Not active • "+why; active=false; starting=false; engine.close(); stopSelf(); }
    @Override public void onDestroy(){ handler.removeCallbacksAndMessages(null); engine.close(); active=false; starting=false; if(foreground)stopForeground(STOP_FOREGROUND_REMOVE); super.onDestroy(); }
    @Override public IBinder onBind(Intent intent){ return null; }
}
