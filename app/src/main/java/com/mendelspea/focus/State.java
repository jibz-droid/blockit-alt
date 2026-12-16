package com.mendelspea.focus;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.*;
import java.util.*;

/** Local state only. All callers run on the application's main thread. */
final class State {
    static final long MIN=60_000L;
    final SharedPreferences p;
    State(Context c){p=c.getSharedPreferences("pea_state",Context.MODE_PRIVATE);}
    boolean active(){return p.getBoolean("active",false);}
    boolean resting(){return p.getBoolean("resting",false);}
    boolean strict(){return p.getBoolean("session_strict",false);}
    long end(){return p.getLong("end",0);}
    long start(){return p.getLong("start",0);}
    long remaining(){return Math.max(0,end()-System.currentTimeMillis());}
    int round(){return p.getInt("round",1);}
    int rounds(){return p.getInt("rounds",1);}
    boolean full(){return p.getBoolean("full",true);}
    Set<String> apps(){return new HashSet<>(p.getStringSet(full()?"allowed":"blocked",Collections.emptySet()));}
    void setApps(Set<String> a){p.edit().putStringSet(full()?"allowed":"blocked",new HashSet<>(a)).apply();}
    void begin(int work,int rest,int rounds,boolean strict){
        if(active()) return;
        long now=System.currentTimeMillis();
        p.edit().putBoolean("active",true).putBoolean("resting",false).putBoolean("session_strict",strict)
            .putInt("extensions",0).putInt("work",work).putInt("rest",rest).putInt("rounds",rounds).putInt("round",1)
            .putLong("start",now).putLong("end",now+work*MIN).commit();
    }
    boolean extend(){
        advance();
        if(!active() || resting()) return false;
        int count=p.getInt("extensions",0);
        if(count>=4) return false;
        return p.edit().putInt("extensions",count+1).putLong("end",end()+15*MIN).commit();
    }
    private void record(SharedPreferences.Editor e,long from,long to){
        // Split completed focus time at local midnight for accurate daily totals.
        int guard=0;
        while(to>from && guard++<370){
            LocalDate day=Instant.ofEpochMilli(from).atZone(ZoneId.systemDefault()).toLocalDate();
            long midnight=day.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
            long until=Math.min(to,midnight);
            if(until<=from) break;
            String k="history_"+day;
            e.putLong(k,p.getLong(k,0)+until-from);
            from=until;
        }
    }
    void advance(){
        long now=System.currentTimeMillis(); int guard=0;
        while(active() && now>=end() && guard++<50){
            long boundary=end();
            SharedPreferences.Editor e=p.edit();
            if(!resting()){
                record(e,start(),boundary);
                if(round()>=rounds()) e.putBoolean("active",false).putBoolean("resting",false);
                else if(p.getInt("rest",5)>0) e.putBoolean("resting",true).putLong("start",boundary).putLong("end",boundary+p.getInt("rest",5)*MIN);
                else e.putInt("round",round()+1).putLong("start",boundary).putLong("end",boundary+p.getInt("work",25)*MIN);
            } else e.putBoolean("resting",false).putInt("round",round()+1).putLong("start",boundary).putLong("end",boundary+p.getInt("work",25)*MIN);
            e.commit();
        }
    }
    void stop(){advance(); if(!active())return; SharedPreferences.Editor e=p.edit(); if(!resting())record(e,start(),Math.min(System.currentTimeMillis(),end())); e.putBoolean("active",false).putBoolean("resting",false).commit();}
    long day(LocalDate d){return p.getLong("history_"+d,0);}
    long total(){long sum=0;for(Map.Entry<String,?> entry:p.getAll().entrySet())if(entry.getKey().startsWith("history_")&&entry.getValue() instanceof Long)sum+=(Long)entry.getValue();return sum;}
    int streak(){LocalDate d=LocalDate.now(); if(day(d)<MIN)d=d.minusDays(1);int n=0;while(day(d)>=MIN&&n<10000){n++;d=d.minusDays(1);}return n;}
    static String clock(long ms){long s=(Math.max(0,ms)+999)/1000;return String.format(Locale.US,"%02d:%02d",s/60,s%60);}
}
