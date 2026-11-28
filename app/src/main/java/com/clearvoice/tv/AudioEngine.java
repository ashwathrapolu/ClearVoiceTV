package com.clearvoice.tv;

import android.media.audiofx.AudioEffect;
import android.media.audiofx.DynamicsProcessing;
import android.media.audiofx.Equalizer;

/** Best-effort legacy output-mix attachment. No playback capture or re-routing. */
@SuppressWarnings("deprecation")
final class AudioEngine implements AutoCloseable {
    private DynamicsProcessing dp;
    private Equalizer eq;
    private String fallbackReason="";
    String start(Profile p) {
        close();
        try {
            DynamicsProcessing.Config config = new DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION, 2,
                false, 0, true, Profile.CUTOFFS.length, false, 0, true).build();
            dp = new DynamicsProcessing(0, 0, config);
            if (!dp.hasControl()) throw new IllegalStateException("Dynamics effect is controlled by another app");
            update(p);
            checkEnabled(dp);
            return status();
        } catch (RuntimeException e) { fallbackReason=describe(e); close(); }
        try {
            eq = new Equalizer(0,0);
            if (!eq.hasControl()) throw new IllegalStateException("Equalizer is controlled by another app");
            if (eq.getNumberOfBands()<=0) throw new IllegalStateException("No EQ bands");
            update(p); checkEnabled(eq);
            return status();
        } catch (RuntimeException e) {
            close(); throw new IllegalStateException("Dynamics: "+fallbackReason+"; EQ: "+describe(e),e);
        }
    }
    private static void checkEnabled(AudioEffect effect) {
        int code=effect.setEnabled(true);
        if (code!=AudioEffect.SUCCESS || !effect.getEnabled() || !effect.hasControl())
            throw new IllegalStateException("Effect could not be enabled ("+code+")");
    }
    void update(Profile p) {
        if (dp!=null) {
            if (!dp.hasControl()) throw new IllegalStateException("Lost dynamics effect control");
            dp.setInputGainAllChannelsTo(p.headroom());
            for (int i=0;i<Profile.CUTOFFS.length;i++) {
                dp.setMbcBandAllChannelsTo(i,new DynamicsProcessing.MbcBand(true,Profile.CUTOFFS[i],
                    15f,180f,p.ratio(),p.threshold(),4f,-90f,1f,0f,p.bandGain(i)));
            }
            dp.setLimiterAllChannelsTo(new DynamicsProcessing.Limiter(true,true,0,2f,100f,10f,-2f,0f));
        } else if (eq!=null) {
            if (!eq.hasControl()) throw new IllegalStateException("Lost EQ control");
            short[] range=eq.getBandLevelRange();
            for (short i=0;i<eq.getNumberOfBands();i++) {
                float hz=eq.getCenterFreq(i)/1000f;
                short level=(short)Math.max(range[0],Math.min(range[1],Math.round(p.eqGain(hz)*100f)));
                eq.setBandLevel(i,level);
            }
        } else throw new IllegalStateException("No audio effect attached");
    }
    boolean healthy() {
        AudioEffect e=dp!=null?dp:eq;
        try { return e!=null && e.hasControl() && e.getEnabled(); } catch (RuntimeException ex) { return false; }
    }
    String status() {
        if (dp!=null) return "Dynamics + limiter attached to output mix. Audibility not verified.";
        if (eq!=null) return "EQ-only fallback. Compression unavailable. Dynamics: "+fallbackReason;
        return "No audio effect attached.";
    }
    static String describe(Throwable e) { return e.getClass().getSimpleName()+(e.getMessage()==null?"":": "+e.getMessage()); }
    private static void release(AudioEffect e) {
        if(e==null)return;
        try { if(e.hasControl()) e.setEnabled(false); } catch(RuntimeException ignored){}
        try { e.release(); } catch(RuntimeException ignored){}
    }
    @Override public void close() { release(dp); release(eq); dp=null; eq=null; }
}
