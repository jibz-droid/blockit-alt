package android.content;
public class Context{
    public static final int MODE_PRIVATE=0;
    public static final String ALARM_SERVICE="alarm"; public Object getSystemService(String key){return new android.app.AlarmManager();}
    private final SharedPreferences prefs=new SharedPreferences();
    public SharedPreferences getSharedPreferences(String n,int m){return prefs;}
}
