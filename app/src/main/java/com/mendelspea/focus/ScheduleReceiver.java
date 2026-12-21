package com.mendelspea.focus;
import android.app.*;
import android.content.*;
import android.os.Build;
import java.time.*;

public final class ScheduleReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){refresh(c);}
    static String key(int slot){return slot==0?"routine_":"routine"+slot+"_";}
    static void refresh(Context c){
        State s=new State(c);s.advance();
        long now=System.currentTimeMillis(),next=s.active()?s.end():Long.MAX_VALUE;
        ZonedDateTime z=ZonedDateTime.now();
        for(int slot=0;slot<4;slot++){
            String k=key(slot);
            if(!s.p.getBoolean(k+"on",false))continue;
            int days=s.p.getInt(k+"days",127);
            int duration=Math.max(1,Math.min(720,s.p.getInt(k+"duration",60)));
            LocalTime time=LocalTime.of(s.p.getInt(k+"hour",0),s.p.getInt(k+"minute",0));
            // Include yesterday to correctly handle routines crossing midnight.
            for(int offset=-1;offset<=7;offset++){
                LocalDate day=z.toLocalDate().plusDays(offset);
                if((days&(1<<(day.getDayOfWeek().getValue()-1)))==0)continue;
                long begin=day.atTime(time).atZone(z.getZone()).toInstant().toEpochMilli(), finish=begin+duration*State.MIN;
                String date=day.toString();
                if(begin>s.p.getLong("manual_stop",0)&&now>=begin&&now<finish&&!s.active()&&!date.equals(s.p.getString(k+"last",""))&&FocusService.enabled(c)){
                    if(s.full()||!s.apps().isEmpty()){
                        s.p.edit().putString(k+"last",date).commit();
                        s.begin((int)Math.max(1,(finish-now+State.MIN-1)/State.MIN),0,1,s.p.getBoolean("strict_pref",true),slot,finish);
                        next=Math.min(next,finish);
                    }
                }
                if(begin>now)next=Math.min(next,begin);
            }
        }
        Silence.sync(c,s);
        AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi=PendingIntent.getBroadcast(c,77,new Intent(c,ScheduleReceiver.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        if(am==null)return;
        am.cancel(pi);
        if(next==Long.MAX_VALUE)return;
        long target=Math.max(now+1000,next);
        try{
            if(Build.VERSION.SDK_INT<31 || am.canScheduleExactAlarms()){
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,target,pi);
                return;
            }
        } catch(SecurityException revoked){ /* Access changed while scheduling. */ }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,target,pi);
    }
}
