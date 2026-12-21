package android.app;
public class AlarmManager {
 public static final int RTC_WAKEUP=0;
 public static long next; public static boolean exact=false;
 public boolean canScheduleExactAlarms(){return exact;}
 public void cancel(PendingIntent pi){ next=0; }
 public void setAndAllowWhileIdle(int type,long target,PendingIntent pi){next=target;}
 public void setExactAndAllowWhileIdle(int type,long target,PendingIntent pi){next=target;}
}
