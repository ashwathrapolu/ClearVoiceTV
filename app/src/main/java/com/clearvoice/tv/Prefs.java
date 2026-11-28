package com.clearvoice.tv;
import android.content.Context;
import android.content.SharedPreferences;
final class Prefs {
    static SharedPreferences store(Context c) { return c.getSharedPreferences("clearvoice", Context.MODE_PRIVATE); }
    static Profile load(Context c) { SharedPreferences s=store(c); return new Profile(s.getInt("voice",65),s.getInt("background",40),s.getInt("compression",50)); }
    static void save(Context c, Profile p) { store(c).edit().putInt("voice",p.voice).putInt("background",p.background).putInt("compression",p.compression).apply(); }
}
