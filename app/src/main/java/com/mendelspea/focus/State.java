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
    long end(){return p.getLong("end",0);}
    long start(){return p.getLong("start",0);}
    long remaining(){return Math.max(0,end()-System.currentTimeMillis());}
    int round(){return p.getInt("round",1);}
    int rounds(){return p.getInt("rounds",1);}
    boolean full(){return p.getBoolean("full",true);}
    Set<String> bag(int n){
        Set<String> entries=p.getStringSet("bag_"+n,Collections.emptySet());
        Set<String> ordered=new LinkedHashSet<>(Arrays.asList(p.getString("bag_order"+n,"").split(",")));
        ordered.retainAll(entries);ordered.addAll(entries);
        return ordered;
    }
    Set<String> apps(){
        int bag=p.getInt("session_bag",-1);
        if(full() && active() && bag>=0 && bag<3)return bag(bag);
        if(full() && p.contains("bag_index"))return bag(p.getInt("bag_index",0));
        String key=!full()?"blocked":"allowed";
        return new HashSet<>(p.getStringSet(key,Collections.emptySet()));
    }
    void setApps(Set<String> a){p.edit().putStringSet(full()?"allowed":"blocked",new HashSet<>(a)).apply();}
    void begin(int work,int rest,int rounds){
        begin(work,rest,rounds,-1,0);
    }
    void begin(int work,int rest,int rounds,int bag,long deadline){
        if(active() || work<1 || work>720 || rest<0 || rest>120 || rounds<1 || rounds>12) return;
        long now=System.currentTimeMillis();
        String k=bag>=0?ScheduleReceiver.key(bag):"";
        // Both clocks survive recreation. Only the main deadline controls blocking.
        p.edit().putLong("pomo_anchor",now).putLong("pomo_offset",0L).putBoolean("pomo_paused",false)
            .putInt("pomo_work",bag>=0?p.getInt(k+"focus",25):25)
            .putInt("pomo_rest",bag>=0?p.getInt(k+"pause",5):5)
            .putBoolean("active",true).putBoolean("resting",false)
            .putInt("session_bag",bag).putInt("extensions",0).putInt("work",work).putInt("rest",rest).putInt("rounds",rounds).putInt("round",1)
            .putLong("start",now).putLong("end",deadline>0?deadline:now+work*MIN).commit();
    }
    boolean extend(){
        advance();
        if(!active() || resting()) return false;
        int count=p.getInt("extensions",0);
        if(count>=4) return false;
        return p.edit().putInt("extensions",count+1).putLong("end",end()+15*MIN).commit();
    }
    private void record(SharedPreferences.Editor e,long from,long to){
        // Merge within this edit before persisting, including the repeated hour at DST fall-back.
        ZoneId zone=ZoneId.systemDefault();
        Map<String,Long> changes=new HashMap<>();
        while(from<to){
            ZonedDateTime z=Instant.ofEpochMilli(from).atZone(zone);
            long boundary=z.withMinute(0).withSecond(0).withNano(0).plusHours(1).toInstant().toEpochMilli();
            long until=Math.min(to,boundary);
            if(until<=from) break;
            LocalDate day=z.toLocalDate();
            changes.merge("history_"+day,until-from,Long::sum);
            changes.merge("hour_"+day+"_"+z.getHour(),until-from,Long::sum);
            from=until;
        }
        for(Map.Entry<String,Long> delta:changes.entrySet()){
            String k=delta.getKey();
            e.putLong(k,p.getLong(k,0)+delta.getValue());
        }
    }
    long hour(LocalDate day,int hour){return p.getLong("hour_"+day+"_"+hour,0);}
    void advance(){
        long now=System.currentTimeMillis(); int guard=0;
        while(active() && now>=end() && guard++<50){
            long boundary=end();
            SharedPreferences.Editor e=p.edit();
            if(!resting()){
                record(e,start(),boundary);
                if(round()>=rounds()) e.putBoolean("active",false).putBoolean("resting",false);
                else if(p.getInt("rest",5)>0) e.putBoolean("resting",true).putLong("start",boundary).putLong("end",boundary+p.getInt("rest",5)*MIN);
                else e.putInt("extensions",0).putInt("round",round()+1).putLong("start",boundary).putLong("end",boundary+p.getInt("work",25)*MIN);
            } else e.putBoolean("resting",false).putInt("extensions",0).putInt("round",round()+1).putLong("start",boundary).putLong("end",boundary+p.getInt("work",25)*MIN);
            e.commit();
        }
    }
    boolean routine(){return active()&&p.getInt("session_bag",-1)>=0;}
    boolean paused(){return p.getBoolean("pomo_paused",false);}
    private long position(long now){
        return p.getLong("pomo_offset",0)+(paused()?0:Math.max(0,now-p.getLong("pomo_anchor",start())));
    }
    static final class Phase {
        final boolean rest; final long left; final int number;
        Phase(long elapsed,long focus,long pause){
            long cycle=focus+pause,within=elapsed%cycle;
            rest=within>=focus;left=(rest?cycle:focus)-within;
            number=1+(int)(elapsed/cycle);
        }
    }
    Phase phase(long now){
        return new Phase(position(now),Math.max(1,p.getInt("pomo_work",25))*MIN,Math.max(1,p.getInt("pomo_rest",5))*MIN);
    }
    enum Action { PLAY_PAUSE, NEXT, RESET }
    void control(Action action,long now){
        if(!routine()||now>=end())return;
        long pos=position(now);
        boolean hold=paused();
        switch(action){
            case PLAY_PAUSE:hold=!hold;break;
            case NEXT:pos+=phase(now).left;break;
            case RESET:pos=0;break;
        }
        p.edit().putLong("pomo_offset",pos).putLong("pomo_anchor",now).putBoolean("pomo_paused",hold).apply();
    }
    long day(LocalDate d){return p.getLong("history_"+d,0);}
    long total(){long sum=0;for(Map.Entry<String,?> entry:p.getAll().entrySet())if(entry.getKey().startsWith("history_")&&entry.getValue() instanceof Long)sum+=(Long)entry.getValue();return sum;}
    int streak(){LocalDate d=LocalDate.now(); if(day(d)<5*MIN)d=d.minusDays(1);int n=0;while(day(d)>=5*MIN&&n<10000){n++;d=d.minusDays(1);}return n;}
    static String clock(long ms){long s=(Math.max(0,ms)+999)/1000;return String.format(Locale.US,"%02d:%02d",s/60,s%60);}
}
