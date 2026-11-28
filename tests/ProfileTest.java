package com.clearvoice.tv;
public final class ProfileTest {
    public static void main(String[] args) {
        Profile neutral=Profile.neutral();
        for(int i=0;i<6;i++) check(neutral.bandGain(i)==0,"neutral band");
        check(neutral.ratio()==1f,"neutral compression");
        Profile p=Profile.speech();
        check(p.bandGain(3)>0 && p.bandGain(0)<0,"speech emphasis");
        check(Profile.night().ratio()>Profile.movie().ratio(),"night compression");
        check(new Profile(-5,105,200).voice==0 && new Profile(-5,105,200).background==100,"clamping");
        for(int v=0;v<=100;v+=5) for(int b=0;b<=100;b+=5) for(int c=0;c<=100;c+=5){
            Profile q=new Profile(v,b,c);
            check(q.ratio()>=1 && q.ratio()<=4,"ratio bounds");
            for(int i=0;i<6;i++){
                check(q.bandGain(i)+q.headroom()<=0.001,"headroom");
                check(q.eqGain(Profile.CUTOFFS[i])<=0,"fallback no positive gain");
            }
        }
        System.out.println("PASS: preset behavior, bounds, headroom and fallback (9,261 slider combinations)");
    }
    static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
