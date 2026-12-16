package com.mendelspea.focus;

import android.accessibilityservice.AccessibilityService;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.*;
import android.telecom.TelecomManager;
import java.util.*;

public final class FocusService extends AccessibilityService {
    private final Handler h=new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private View overlay; private TextView countdown;
    private String foreground="";
    private Set<String> exempt=new HashSet<>();
    private State s;
    static boolean enabled(Context c){
        String list=Settings.Secure.getString(c.getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if(list==null)return false;
        ComponentName wanted=new ComponentName(c,FocusService.class);
        for(String item:list.split(":"))if(wanted.equals(ComponentName.unflattenFromString(item)))return true;
        return false;
    }
    @Override protected void onServiceConnected(){
        super.onServiceConnected();s=new State(this);wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        exempt.addAll(Arrays.asList(getPackageName(),"com.android.systemui","com.android.settings","android","com.android.phone","com.android.server.telecom","com.android.emergency","com.google.android.dialer","com.android.dialer","com.android.permissioncontroller","com.google.android.permissioncontroller","com.android.incallui"));
        Intent home=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for(ResolveInfo r:getPackageManager().queryIntentActivities(home,0))exempt.add(r.activityInfo.packageName);
        TelecomManager t=(TelecomManager)getSystemService(TELECOM_SERVICE); if(t!=null){String dialer=t.getDefaultDialerPackage();if(dialer!=null)exempt.add(dialer);}
        ScheduleReceiver.refresh(this);h.removeCallbacks(tick);h.post(tick);
    }
    private final Runnable tick=new Runnable(){public void run(){if(s!=null){boolean was=s.active(),rest=s.resting();int round=s.round();s.advance();if(was!=s.active()||rest!=s.resting()||round!=s.round())ScheduleReceiver.refresh(FocusService.this);evaluate();if(countdown!=null)countdown.setText(State.clock(s.remaining()));}h.postDelayed(this,1000);}};
    @Override public void onAccessibilityEvent(AccessibilityEvent e){
        if(s==null||e.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED||e.getPackageName()==null)return;
        String pkg=e.getPackageName().toString();String cls=e.getClassName()==null?"":e.getClassName().toString();
        // Ignore transient events from our accessibility overlay, not our own Activity.
        if(pkg.equals(getPackageName())&&!cls.equals(MainActivity.class.getName()))return;
        foreground=pkg;evaluate();
    }
    private void evaluate(){if(s==null||!s.active()||s.resting()||foreground.isEmpty()||exempt.contains(foreground)){hide();return;}boolean chosen=s.apps().contains(foreground);if(s.full()?!chosen:chosen)show();else hide();}
    private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private TextView text(String text,int size,int color){TextView v=new TextView(this);v.setText(text);v.setTextColor(color);v.setTextSize(size);v.setGravity(Gravity.CENTER);return v;}
    private void show(){
        if(overlay!=null||wm==null)return;
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setGravity(Gravity.CENTER);root.setPadding(dp(32),dp(24),dp(32),dp(24));root.setBackgroundColor(Color.rgb(18,20,22));root.setClickable(true);
        root.addView(text("MENDEL'S PEA  /  FOCUS",13,0xffb8c8ae));
        TextView title=text("This can wait.",30,0xfff0f1f2);title.setPadding(0,dp(24),0,dp(12));root.addView(title);
        countdown=text(State.clock(s.remaining()),56,0xffb8bcc2);root.addView(countdown);
        root.addView(text("Your focus session is still running.",16,0xffa6adb3));
        Button home=new Button(this);home.setText("Return home");home.setOnClickListener(v->{hide();foreground="";performGlobalAction(GLOBAL_ACTION_HOME);});root.addView(home);
        Button emergency=new Button(this);emergency.setText("Open focus controls");emergency.setOnClickListener(v->{hide();foreground="";try{startActivity(new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception ex){performGlobalAction(GLOBAL_ACTION_HOME);}});root.addView(emergency);
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
        try{wm.addView(root,lp);overlay=root;}catch(RuntimeException ex){countdown=null;}
    }
    private void hide(){if(overlay!=null){try{wm.removeViewImmediate(overlay);}catch(RuntimeException ignored){}overlay=null;countdown=null;}}
    @Override public void onInterrupt(){hide();}
    @Override public void onDestroy(){h.removeCallbacksAndMessages(null);hide();super.onDestroy();}
}
