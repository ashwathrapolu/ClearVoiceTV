package com.clearvoice.tv;

/** Pure Java mapping, intentionally independent of Android for host tests. */
final class Profile {
    final int voice, background, compression;
    static final float[] CUTOFFS = {180f, 500f, 1500f, 4000f, 8000f, 16000f};
    Profile(int voice, int background, int compression) {
        this.voice = clamp(voice); this.background = clamp(background); this.compression = clamp(compression);
    }
    private static int clamp(int x) { return Math.max(0, Math.min(100, x)); }
    static Profile movie() { return new Profile(65, 40, 50); }
    static Profile night() { return new Profile(75, 70, 85); }
    static Profile speech() { return new Profile(90, 85, 60); }
    static Profile neutral() { return new Profile(0, 0, 0); }
    float ratio() { return 1f + 3f * compression / 100f; }
    float threshold() { return -12f - 14f * compression / 100f; }
    float bandGain(int band) {
        float v = voice / 100f, b = background / 100f;
        switch (band) {
            case 0: return -9f*b;
            case 1: return -4f*b;
            case 2: return 3f*v;
            case 3: return 5f*v;
            case 4: return -1.5f*b + 0.5f*v;
            default: return -5f*b;
        }
    }
    float headroom() { return -5f * voice / 100f; }
    // EQ fallback uses relative cuts only, avoiding positive gains without a limiter.
    float eqGain(float centerHz) {
        int i=0; while (i<CUTOFFS.length-1 && centerHz>CUTOFFS[i]) i++;
        return Math.min(0f, bandGain(i)+headroom());
    }
}
