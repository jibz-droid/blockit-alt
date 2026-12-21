package android.app;
import android.content.*;
public class PendingIntent {
 public static final int FLAG_UPDATE_CURRENT=1,FLAG_IMMUTABLE=2;
 public static PendingIntent getBroadcast(Context c,int i,Intent t,int flags){return new PendingIntent();}
}
