package com.mendelspea.focus;
import android.app.*;
import android.content.*;
import java.time.*;

public final class ScheduleReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i){refresh(c);}
    static void refresh(Context c){
        State s=new State(c);s.advance();
        long now=System.currentTimeMillis(), next=s.active()?s.end():Long.MAX_VALUE;
        if(s.p.getBoolean("routine_on",false)){
            ZonedDateTime z=ZonedDateTime.now();
            ZonedDateTime today=z.toLocalDate().atTime(s.p.getInt("routine_hour",9),s.p.getInt("routine_minute",0)).atZone(z.getZone());
            int duration=s.p.getInt("routine_duration",60);
            long begin=today.toInstant().toEpochMilli(), finish=begin+duration*State.MIN;
            String date=z.toLocalDate().toString();
            if(now>=begin && now<finish && !s.active() && !date.equals(s.p.getString("routine_last","")) && FocusService.enabled(c)){
                s.p.edit().putString("routine_last",date).commit();
                s.begin((int)Math.max(1,(finish-now+State.MIN-1)/State.MIN),0,1,s.p.getBoolean("strict_pref",true));
                next=Math.min(next,s.end());
            }
            long candidate=now<begin?begin:today.plusDays(1).toInstant().toEpochMilli();
            next=Math.min(next,candidate);
        }
        AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi=PendingIntent.getBroadcast(c,77,new Intent(c,ScheduleReceiver.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
        if(next!=Long.MAX_VALUE) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,Math.max(now+1000,next),pi);
    }
}
