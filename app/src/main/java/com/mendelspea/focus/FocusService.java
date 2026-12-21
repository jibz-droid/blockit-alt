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
    private long lastLaunch;
    static boolean enabled(Context c){
        String list=Settings.Secure.getString(c.getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if(list==null)return false;
        ComponentName wanted=new ComponentName(c,FocusService.class);
        for(String item:list.split(":"))if(wanted.equals(ComponentName.unflattenFromString(item)))return true;
        return false;
    }
    @Override protected void onServiceConnected(){
        super.onServiceConnected();s=new State(this);
        exempt.addAll(Arrays.asList(getPackageName(),"com.android.systemui","com.android.settings","android","com.android.phone","com.android.server.telecom","com.android.emergency","com.google.android.dialer","com.android.dialer","com.android.permissioncontroller","com.google.android.permissioncontroller","com.android.incallui"));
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
        foreground=e.getPackageName().toString();
        evaluate();
        // Home may report its window just before our activity receives onPause.
        h.removeCallbacks(recheck);
        if(s.active() && homes.contains(foreground))h.postDelayed(recheck,120);
    }
    private final Runnable recheck=this::evaluate;
    private void evaluate(){
        if(s==null||!s.active()||s.resting()||foreground.isEmpty()||exempt.contains(foreground)||LockActivity.visible)return;
        PowerManager power=(PowerManager)getSystemService(POWER_SERVICE);
        KeyguardManager keyguard=(KeyguardManager)getSystemService(KEYGUARD_SERVICE);
        if((power!=null&&!power.isInteractive())||(keyguard!=null&&keyguard.isKeyguardLocked()))return;
        boolean blocked=homes.contains(foreground)?s.full():s.full()?!s.apps().contains(foreground):s.apps().contains(foreground);
        if(!blocked)return;
        long now=SystemClock.elapsedRealtime();if(now-lastLaunch<220)return;lastLaunch=now;
        try{startActivity(new Intent(this,LockActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));}catch(RuntimeException ignored){}
    }
    @Override public void onInterrupt(){foreground="";}
    @Override public boolean onUnbind(Intent intent){
        h.removeCallbacksAndMessages(null);
        if(s!=null)Silence.sync(this,s);
        return super.onUnbind(intent);
    }
    @Override public void onDestroy(){h.removeCallbacksAndMessages(null);super.onDestroy();}
}
