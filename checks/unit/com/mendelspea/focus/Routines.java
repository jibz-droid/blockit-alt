package com.mendelspea.focus;
import android.content.*;
import android.app.AlarmManager;
import java.time.*;
import java.util.*;
class Silence { static void sync(Context c,State s){} }
class FocusService {static boolean granted=true;static boolean enabled(Context c){return granted;} }
public class Routines {
 public static void main(String[] args) {
    Instant now=Instant.now();
    int offset=60-LocalTime.now(ZoneId.of("UTC")).toSecondOfDay()/60;if(offset< -720)offset+=1440;
    TimeZone.setDefault(TimeZone.getTimeZone(ZoneOffset.ofTotalSeconds(offset*60)));
    System.out.println("Simulated local time is "+ZonedDateTime.now());
    Context ctx=new Context();State s=new State(ctx);
    int bit=1<<(LocalDate.now().minusDays(1).getDayOfWeek().getValue()-1);
    for(int n=0;n<2;n++){ String k=ScheduleReceiver.key(n);
        s.p.edit().putInt(k+"days",bit).putInt(k+"hour",23).putInt(k+"minute",0).putInt(k+"duration",180).putBoolean(k+"on",true).apply();
    }
    FocusService.granted=false;ScheduleReceiver.refresh(ctx);
    Check.check(!s.active(),"no routine without consent");
    FocusService.granted=true;ScheduleReceiver.refresh(ctx);
    Check.check(s.active()&&s.remaining()<=60*State.MIN&&s.remaining()>58*State.MIN,"previous weekday overnight");
    Check.check(s.end()==AlarmManager.next,"alarm targets end time");
    long end=s.end();long anchor=s.start();AlarmManager.next=0;
    new ScheduleReceiver().onReceive(ctx,new Intent(ctx,ScheduleReceiver.class));
    s=new State(ctx);Check.check(s.active()&&s.end()==end&&s.start()==anchor&&AlarmManager.next==end,"restore deadlines and alarms on boot");
    Check.check(s.p.getInt("session_bag",-1)==0,"overlap does not replace active routine");
    long past=System.currentTimeMillis()-1000;
    s.p.edit().putLong("start",past-State.MIN).putLong("end",past).putBoolean("routine1_on",false).commit();
    ScheduleReceiver.refresh(ctx);
    Check.check(!s.active(),"finished routine does not restart on same date");
    long next=AlarmManager.next;
    Check.check(next>System.currentTimeMillis()+6*24*60*State.MIN,"next weekly start");
    AlarmManager.exact=true;ScheduleReceiver.refresh(ctx);Check.check(next==AlarmManager.next,"exact and fallback timing");
 }
}
