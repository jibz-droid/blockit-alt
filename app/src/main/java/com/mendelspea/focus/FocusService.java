package com.mendelspea.focus;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.os.*;
import android.provider.Settings;
import android.telecom.TelecomManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import java.util.*;

public final class FocusService extends AccessibilityService {
    private final Handler h=new Handler(Looper.getMainLooper());
    private final Set<String> exempt=new HashSet<>(), homes=new HashSet<>();
    private State s;
    private String foreground="";
    private long lastLaunch,eventTime;
    private static FocusService connected;
    static void onBlockPaused(){
        FocusService service=connected;
        if(service!=null&&service.homes.contains(service.foreground)
                &&SystemClock.elapsedRealtime()-service.eventTime<500)
            service.h.post(service::evaluate);
    }
    static boolean enabled(Context c){
        String list=Settings.Secure.getString(c.getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if(list==null)return false;
        ComponentName wanted=new ComponentName(c,FocusService.class);
        for(String item:list.split(":"))if(wanted.equals(ComponentName.unflattenFromString(item)))return true;
        return false;
    }
    @Override protected void onServiceConnected(){
        super.onServiceConnected();connected=this;s=new State(this);
        exempt.addAll(Arrays.asList(getPackageName(),"com.android.systemui","com.android.settings","android","com.android.phone","com.android.server.telecom","com.android.emergency","com.google.android.dialer","com.android.dialer","com.android.permissioncontroller","com.google.android.permissioncontroller","com.android.incallui",
            "com.android.credentialmanager",
            "com.android.systemui.biometrics","com.android.biometrics","com.google.android.gms",
            "com.android.settings.intelligence","com.android.keyguard","com.android.intentresolver",
            "com.android.packageinstaller","com.google.android.packageinstaller","com.android.nfc"));
        for(Intent intent:new Intent[]{new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING)}){
            ResolveInfo app=getPackageManager().resolveActivity(intent,android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
            if(app!=null && app.activityInfo!=null)exempt.add(app.activityInfo.packageName);
        }
        Intent home=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for(ResolveInfo r:getPackageManager().queryIntentActivities(home,0)) homes.add(r.activityInfo.packageName);
        TelecomManager t=(TelecomManager)getSystemService(TELECOM_SERVICE);
        if(t!=null && t.getDefaultDialerPackage()!=null)exempt.add(t.getDefaultDialerPackage());
        InputMethodManager im=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
        if(im!=null)for(InputMethodInfo info:im.getEnabledInputMethodList())exempt.add(info.getPackageName());
        ScheduleReceiver.refresh(this);h.removeCallbacks(tick);h.post(tick);
    }
    private final Runnable tick=new Runnable(){public void run(){
        if(s!=null){boolean was=s.active(),rest=s.resting();int round=s.round();s.advance();if(was!=s.active()||rest!=s.resting()||round!=s.round())ScheduleReceiver.refresh(FocusService.this);evaluate();}
        h.postDelayed(this,1000);
    }};
    @Override public void onAccessibilityEvent(AccessibilityEvent e){
        if(s==null||e.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED||e.getPackageName()==null)return;
        String pkg=e.getPackageName().toString();
        eventTime=SystemClock.elapsedRealtime();
        foreground=pkg;
        // A system prompt can be hosted by a vendor package. Only use the
        // event's class and app identity, never the window contents.
        if(!exempt.contains(pkg)&&e.getClassName()!=null){
            String type=e.getClassName().toString().toLowerCase(Locale.ROOT);
            if(type.contains("biometric")||type.contains("fingerprint")||type.contains("confirmdevicecredential")
                    ||type.contains("faceauth")||type.contains("credentialselector")||type.contains("keyguard")
                    ||type.contains("authcontainer")||type.contains("grantpermissions")){
                try{
                    int flags=getPackageManager().getApplicationInfo(pkg,0).flags;
                    if((flags&(android.content.pm.ApplicationInfo.FLAG_SYSTEM|android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0){
                        foreground="";return;
                    }
                }catch(android.content.pm.PackageManager.NameNotFoundException hidden){
                    foreground="";return;
                }
            }
        }
        evaluate();
    }
    private void evaluate(){
        if(s==null||!s.active()||s.remaining()==0||s.resting()||foreground.isEmpty()||exempt.contains(foreground)||LockActivity.visible)return;
        PowerManager power=(PowerManager)getSystemService(POWER_SERVICE);
        KeyguardManager keyguard=(KeyguardManager)getSystemService(KEYGUARD_SERVICE);
        if((power!=null&&!power.isInteractive())||(keyguard!=null&&keyguard.isKeyguardLocked()))return;
        boolean blocked=homes.contains(foreground)?s.full():s.full()?!s.apps().contains(foreground):s.apps().contains(foreground);
        if(!blocked)return;
        long now=SystemClock.elapsedRealtime();if(now-lastLaunch<100)return;lastLaunch=now;
        try{startActivity(new Intent(this,LockActivity.class).addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION|Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));}catch(RuntimeException ignored){}
    }
    @Override public void onInterrupt(){foreground="";}
    @Override public boolean onUnbind(Intent intent){
        if(connected==this)connected=null;h.removeCallbacksAndMessages(null);
        if(s!=null)Silence.sync(this,s);
        return super.onUnbind(intent);
    }
    @Override public void onDestroy(){if(connected==this)connected=null;h.removeCallbacksAndMessages(null);super.onDestroy();}
}
