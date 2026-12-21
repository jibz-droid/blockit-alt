package com.mendelspea.focus;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class MainActivity extends FullScreenActivity {
    private int BG,PANEL,TEXT,MUTED,CARD,BORDER,WHITE;
    private static final int ORANGE=0xfff65310;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private State s;
    private TimerLayout layout;
    private LinearLayout root,top;
    private FrameLayout stage;
    private Motion.Rail navigation;
    private TextView streakCounter;
    private int visibleTab=-1;
    private boolean draggingTab;
    private final List<LinearLayout> presets=new ArrayList<>();
    private DurationRuler ruler;
    private android.animation.ValueAnimator tileAnimation;
    private int tab,work,rest,cycles,bag,routine,period=1,band;
    private LocalDate date=LocalDate.now();
    private PixelDigits pixel;
    private TextView statsLabel;
    private HistoryDial statsDial;
    private HistoryStrip statsData;
    private TextView phase;
    private boolean shownActive,shownRest,shownEnabled,dark;
    private int shownRound;
    private float downX,downY;
    private boolean paging;
    private View startControl;
    private final String[] tabs={"Timer","Bag","Routines","Statistics"};

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        s=new State(this);layout=new TimerLayout(this);
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        work=s.p.getInt("pref_work",15);rest=s.p.getInt("pref_rest",5);cycles=s.p.getInt("pref_cycles",1);
        band=s.p.getInt("band",work<=60?60:work<=180?180:720);
        bag=Math.max(0,Math.min(2,s.p.getInt("bag_index",0)));
        if(!s.p.contains("bag_0"))s.p.edit().putStringSet("bag_0",s.p.getStringSet("allowed",Collections.emptySet())).apply();
        if(b!=null){tab=b.getInt("tab");routine=b.getInt("routine");period=b.getInt("period",1);}
    }
    @Override public void onSaveInstanceState(Bundle b){
        b.putInt("tab",tab);b.putInt("routine",routine);b.putInt("period",period);super.onSaveInstanceState(b);
    }
    @Override public void onResume(){
        super.onResume();ScheduleReceiver.refresh(this);render();handler.removeCallbacks(tick);handler.post(tick);
        if(s.active()&&!s.resting()&&s.full()&&shownEnabled)openLock();
    }
    @Override public void onPause(){handler.removeCallbacks(tick);super.onPause();}
    private final Runnable tick=new Runnable(){public void run(){
        s.advance();
        if(shownActive!=s.active()||shownRest!=s.resting()||shownRound!=s.round()||shownEnabled!=FocusService.enabled(MainActivity.this)){
            ScheduleReceiver.refresh(MainActivity.this);render();
            if(s.active()&&!s.resting()&&shownEnabled&&s.full())openLock();
        }else if(pixel!=null&&tab==0&&s.active()){
            pixel.setValue(hours(s.remaining()));
            phase.setText((s.resting()?"BREAK":"FOCUS")+"   "+State.clock(s.remaining()));
        }
        handler.postDelayed(this,500);
    }};
    boolean night(){return dark;}
    private void openLock(){
        startActivity(new Intent(this,LockActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP));
        overridePendingTransition(Motion.enabled(this)?R.anim.pea_enter:0,Motion.enabled(this)?R.anim.pea_fade_out:0);
    }
    int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    void buzz(View v){if(s.p.getBoolean("haptic",true))v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);}
    void message(String t){Toast.makeText(this,t,Toast.LENGTH_SHORT).show();}
    GradientDrawable shape(int color,int radius){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;
    }
    GradientDrawable outline(int radius){
        GradientDrawable g=shape(BG,radius);g.setStroke(Math.max(1,dp(.85f)),BORDER);return g;
    }
    TextView center(String value,int size,int color){
        TextView t=new TextView(this);t.setText(value);t.setTextColor(color);t.setTextSize(size);
        t.setGravity(Gravity.CENTER);t.setIncludeFontPadding(false);t.setMaxLines(1);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setTypeface(Typeface.create("sans-serif-medium",0));return t;
    }
    TextView tap(String value,int color,int ink,Runnable r){
        TextView t=center(value,13,ink);t.setBackground(shape(color,14));action(t,r);return t;
    }
    void action(View v,Runnable r){Motion.press(v);v.setOnClickListener(x->{buzz(x);r.run();});}
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    void weight(LinearLayout l,View v,float w){
        boolean vert=l.getOrientation()==LinearLayout.VERTICAL;
        l.addView(v,new LinearLayout.LayoutParams(vert?-1:0,vert?0:-1,w));
    }
    void gap(LinearLayout l,float n){weight(l,new View(this),n);}
    void fixed(LinearLayout p,View child,int w,int h){
        p.addView(child,new LinearLayout.LayoutParams(w>0?dp(w):w,h>0?dp(h):h));
    }
    LinearLayout tile(int color){
        LinearLayout l=column();l.setGravity(Gravity.CENTER);l.setBackground(shape(color,16));return l;
    }
    String hours(long ms){long n=(Math.max(0,ms)+59999)/60000;return hm((int)n);}
    String hm(int minutes){return String.format(Locale.US,"%02d:%02d",minutes/60,minutes%60);}
    String duration(int m){return m<60?m+" min":m/60+"h"+(m%60>0?" "+m%60+"m":"");}
    private boolean isNight(int theme){
        return theme==1 || (theme==2 && (getResources().getConfiguration().uiMode&48)==32);
    }
    private void palette(){
        dark=isNight(s.p.getInt("theme",0));
        BG=dark?0xff171615:0xffe8e8e5;PANEL=dark?0xff21201f:0xffdededb;
        CARD=dark?0xff2c2a29:0xfffdfdfd;TEXT=dark?0xfff1efeb:0xff393834;
        MUTED=dark?0xffa7a3a1:0xff787372;BORDER=dark?0xff4a4746:0xffb7b5b3;
        WHITE=dark?0xff171615:0xfffafafa;
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(dark?0:
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        if(Build.VERSION.SDK_INT>=29)getWindow().setNavigationBarContrastEnforced(false);
    }
    private void render(){
        startControl=null;
        boolean previous=dark;palette();
        if(stage==null || dark!=previous)buildShell();
        int dir=visibleTab<0?0:Integer.compare(tab,visibleTab);
        visibleTab=tab;navigation.select(tab);
        if(tileAnimation!=null)tileAnimation.cancel();
        presets.clear();ruler=null;
        streakCounter.setText(""+s.streak());
        shownActive=s.active();shownRest=s.resting();shownRound=s.round();shownEnabled=FocusService.enabled(this);
        pixel=null;phase=null;statsData=null;statsLabel=null;statsDial=null;
        LinearLayout screen=column();
        top=tile(CARD);top.setBackground(shape(CARD,layout.radius));root=column();
        layout.clockAndBody(screen,top,root);
        switch(tab){case 1:appsPage();break;case 2:routinePage();break;case 3:statsPage();break;default:focusPage();}
        screen.setBackgroundColor(BG);Motion.exchange(stage,screen,dir,tab==1||tab==2||(statsData!=null&&statsData.peak>0));
    }
    private void buildShell(){
        LinearLayout header=row(),counter=row();
        int target=Math.max(48,layout.unit(48));
        counter.setBackground(shape(CARD,target));counter.setGravity(Gravity.CENTER);
        Art flame=new Art(this,Art.TOWER,TEXT,"Focus streak");flame.scale=.73f;
        fixed(counter,flame,layout.unit(21),layout.unit(24));
        streakCounter=layout.type("",14,TEXT,false);
        fixed(counter,streakCounter,layout.unit(20),layout.unit(27));
        action(counter,this::streak);fixed(header,counter,target,target);
        Art logo=new Art(this,Art.BRAND,TEXT,"Mendel's Pea");weight(header,logo,1);
        ImageView settings=new ImageView(this);settings.setContentDescription("Settings");
        settings.setImageResource(R.drawable.line_gear);settings.setColorFilter(TEXT);
        settings.setBackground(shape(CARD,target));int inset=(dp(target)-dp(layout.unit(24)))/2;
        settings.setPadding(inset,inset,inset,inset);action(settings,this::settingsDialog);
        fixed(header,settings,target,target);
        stage=new FrameLayout(this){
            @Override public boolean onInterceptTouchEvent(MotionEvent e){
                // Prevent actions reaching a stale control under the sliding page.
                return (e.getActionMasked()==MotionEvent.ACTION_DOWN && getChildCount()>1)
                    || super.onInterceptTouchEvent(e);
            }
        };
        navigation=new Motion.Rail(this,tab,CARD,TEXT,WHITE,TEXT);
        for(int i=0;i<4;i++){
            final int n=i;Art icon=new Art(this,i,TEXT,tabs[i]);icon.scale=.61f;
            navigation.item(icon,()->switchTab(n));
        }
        navigation.setBackground(shape(CARD,layout.dockHeight));
        LinearLayout page=layout.wrap(BG,header,stage,navigation);
        setContentView(page);page.requestApplyInsets();
    }
    private void switchTab(int n){
        if(n==tab || n<0 || n>=4)return;
        tab=n;render();
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        if(root==null||!root.isLaidOut())return super.dispatchTouchEvent(e);
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            downX=e.getX();downY=e.getY();int[] loc=new int[2];root.getLocationOnScreen(loc);
            float x=(downX-loc[0])/root.getWidth(),y=(downY-loc[1])/root.getHeight();
            draggingTab=false;
            paging=y<1&&(y<0||tab==1||tab==0&&x<.81f&&startControl!=null&&downY-loc[1]<startControl.getTop()||tab==2&&y<.68f);
            if(tab==3)paging=y>=0&&y<.29f;
        }
        float dx=e.getX()-downX,dy=e.getY()-downY;
        if(paging&&action==MotionEvent.ACTION_MOVE&&!draggingTab&&Math.abs(dx)>dp(15)&&Math.abs(dx)>1.7f*Math.abs(dy)){
            MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(cancel);cancel.recycle();draggingTab=true;stage.animate().cancel();
        }
        if(draggingTab){
            if(action==MotionEvent.ACTION_MOVE && Motion.enabled(this)){
                stage.setTranslationX(Math.signum(dx)*Math.min(dp(42),Math.abs(dx)*.26f));
            }else if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
                draggingTab=false;paging=false;
                stage.animate().translationX(0).setInterpolator(Motion.EASE).setDuration(Motion.enabled(this)?245:0).start();
                if(action==MotionEvent.ACTION_UP&&Math.abs(dx)>dp(54))switchTab(tab+(dx>0?-1:1));
            }
            return true;
        }
        return super.dispatchTouchEvent(e);
    }
    private void streak(){
        Sheet m=new Sheet(this,dark,"Your streak");
        m.note("Five focused minutes keep your streak going each day.");
        m.row(R.drawable.line_leaf,"Current streak",s.streak()+" days",null,0,0);
        m.row(R.drawable.line_timer,"Today",duration((int)(s.day(LocalDate.now())/State.MIN)),null,0,0);
        m.row(R.drawable.line_chart,"All time",duration((int)(s.total()/State.MIN)),null,0,0);
        m.primary("Open history",()->m.then(()->switchTab(3)));m.show();
    }
    private void focusPage(){
        pixel=new PixelDigits(this,TEXT);pixel.hero=true;
        pixel.setValue(hours(s.active()?s.remaining():work*State.MIN));weight(top,pixel,1);
        if(s.active()){
            LinearLayout block=tile(PANEL);
            phase=center((s.resting()?"BREAK":"FOCUS")+"   "+State.clock(s.remaining()),24,TEXT);
            block.addView(phase);fixed(block,new View(this),1,12);
            block.addView(center("Round "+s.round()+" / "+s.rounds(),14,MUTED));
            weight(root,block,3);gap(root,.1f);
            if(!shownEnabled)weight(root,tap("Enable session blocking",TEXT,WHITE,this::enable),1);
            else if(!s.resting())weight(root,tap("Open active block",TEXT,WHITE,this::openLock),1);

            return;
        }
        LinearLayout grid=row(),left=column(),first=row(),second=row();
        FrameLayout stack=new FrameLayout(this);
        int saved=s.p.getInt("custom",720);
        weight(first,durationTile("15","Minutes",15,60),1);layout.space(first);
        weight(first,durationTile("45","Minutes",45,60),1);
        weight(second,durationTile("3","Hours",180,180),1);layout.space(second);
        LinearLayout custom=durationTile(hm(saved),"Custom",saved,720);
        custom.setOnLongClickListener(v->{s.p.edit().putInt("custom",work).apply();band=720;
            saveConfig();message("Preset saved");updateDuration();return true;});
        weight(second,custom,1);weight(left,first,1);layout.space(left);weight(left,second,1);
        stack.addView(left,new FrameLayout.LayoutParams(-1,-1));
        Art tomato=new Art(this,Art.TOMATO,cycles>1?WHITE:TEXT,"Custom Pomodoro");
        tomato.scale=.48f;
        int dia=Math.max(50,layout.unit(55));
        GradientDrawable button=shape(cycles>1?ORANGE:CARD,dia);
        button.setStroke(dp(layout.unit(4)),BG);
        tomato.setBackground(button);action(tomato,this::pomodoroDialog);
        stack.addView(tomato,new FrameLayout.LayoutParams(dp(dia),dp(dia),Gravity.CENTER));
        weight(grid,stack,1);layout.space(grid);
        LinearLayout rail=column();ruler=new DurationRuler();ruler.setBackground(shape(PANEL,layout.radius));
        weight(rail,ruler,1);layout.space(rail);
        LinearLayout arrows=column();arrows.setBackground(shape(PANEL,layout.radius));
        for(int i=0;i<2;i++){
            final int delta=i==0?1:-1;
            Art a=new Art(this,i==0?Art.UP:Art.DOWN,MUTED,i==0?"Add a minute":"Subtract a minute");
            a.scale=.55f;action(a,()->{adjust(work+delta);saveConfig();updateDuration();});weight(arrows,a,1);
            if(i==0){View line=new View(this);line.setBackgroundColor(BORDER);
                LinearLayout.LayoutParams sep=new LinearLayout.LayoutParams(-1,dp(1));
                sep.leftMargin=sep.rightMargin=dp(layout.unit(11));arrows.addView(line,sep);}
        }
        fixed(rail,arrows,-1,Math.max(96,layout.unit(100)));
        fixed(grid,rail,Math.max(52,layout.unit(62)),-1);weight(root,grid,1);layout.space(root);
        String label=cycles>1?"START  ·  "+cycles+" ROUNDS":"SLIDE TO START";
        startControl=new SlideControl(this,PANEL,TEXT,TEXT,WHITE,label,this::startSession);
        fixed(root,startControl,-1,layout.barHeight);
        action(top,this::durationDialog);
        top.setContentDescription("Set duration in minutes");
    }
    private LinearLayout durationTile(String value,String caption,int minutes,int range){
        boolean selected=band==range&&(range!=60||minutes==15&&work<=30||minutes==45&&work>30);
        LinearLayout t=tile(PANEL);
        t.setBackground(shape(selected?(range==720?ORANGE:TEXT):PANEL,layout.radius));
        int inset=dp(layout.unit(9));t.setPadding(inset,0,inset,0);
        int pickedInk=range==720?0xff1c1816:WHITE;
        TextView number=layout.type(value,range==720?36:45,selected?pickedInk:TEXT,false);
        TextView unit=layout.type(caption.toUpperCase(Locale.US),13,selected?pickedInk:(dark?0xffbab7b1:0xff595854),true);
        fixed(t,number,-1,layout.unit(55));fixed(t,new Space(this),1,layout.unit(4));
        fixed(t,unit,-1,layout.unit(21));t.setSelected(selected);
        presets.add(t);
        action(t,()->{
            work=range==720?s.p.getInt("custom",720):minutes;band=range;saveConfig();updateDuration();
        });return t;
    }
    private void updateDuration(){
        if(pixel==null||ruler==null||presets.size()!=4)return;
        pixel.setValue(hm(work));ruler.sync();
        int selected=band==720?3:band==180?2:work<=30?0:1;
        if(tileAnimation!=null)tileAnimation.cancel();
        int[] previous=new int[4],title=new int[4],sub=new int[4];
        for(int i=0;i<4;i++){
            LinearLayout v=presets.get(i);
            previous[i]=((GradientDrawable)v.getBackground()).getColor().getDefaultColor();
            title[i]=((TextView)v.getChildAt(0)).getCurrentTextColor();
            sub[i]=((TextView)v.getChildAt(2)).getCurrentTextColor();
            v.setSelected(i==selected);
        }
        ((TextView)presets.get(3).getChildAt(0)).setText(hm(s.p.getInt("custom",720)));
        tileAnimation=Motion.run(root,210,f->{
            for(int i=0;i<presets.size();i++){
                LinearLayout v=presets.get(i);boolean picked=i==selected;
                ((GradientDrawable)v.getBackground()).setColor(Motion.mix(previous[i],picked?(i==3?ORANGE:TEXT):PANEL,f));
                ((TextView)v.getChildAt(0)).setTextColor(Motion.mix(title[i],picked?(i==3?0xff1c1816:WHITE):TEXT,f));
                ((TextView)v.getChildAt(2)).setTextColor(Motion.mix(sub[i],picked?(i==3?0xff1c1816:WHITE):(dark?0xffbab7b1:0xff595854),f));
            }
        },null);
    }
    private void adjust(int n){
        work=Math.max(1,Math.min(720,n));
        if(work>band)band=work<=180?180:720;
        if(pixel!=null)pixel.setValue(hm(work));
    }
    private void saveConfig(){
        s.p.edit().putInt("pref_work",work).putInt("pref_rest",rest).putInt("pref_cycles",cycles).putInt("band",band).apply();
    }
    private void durationDialog(){
        if(s.active())return;
        Sheet m=new Sheet(this,dark,"Set duration");
        EditText e=m.field("Minutes",String.valueOf(work),true);
        m.note("Choose from 1 minute to 12 hours.");
        m.primary("Set duration",()->{
            int value=valid(e,1,720);if(value<0||s.active())return;
            band=value<=60?60:value<=180?180:720;work=value;
            if(band==720)s.p.edit().putInt("custom",work).apply();
            saveConfig();updateDuration();m.dismiss();
        });m.show();
    }
    private final class DurationRuler extends View {
        final Paint p=new Paint(1);
        int initial,initialBand;
        boolean dragging,atEdge;
        int extra;
        float offset;
        long began;
        private void stopEdge(){
            removeCallbacks(roll);atEdge=false;offset=0;
        }
        private final Runnable roll=new Runnable(){public void run(){
            if(!dragging||!atEdge||ruler!=DurationRuler.this||!hasWindowFocus()||!isAttachedToWindow())return;
            long held=SystemClock.uptimeMillis()-began;
            int step=held<1800?1:held<3900?5:15;
            int before=work;
            adjust(work+step);extra+=work-before;
            if(work!=before&&work%15==0)buzz(DurationRuler.this);
            if(Motion.enabled(MainActivity.this))offset=(offset+.37f)%1;
            point=1;invalidate();
            if(work<720)postDelayed(this,held<1800?155:115);
        }};
        @Override protected void onDetachedFromWindow(){
            stopEdge();dragging=false;if(moving!=null)moving.cancel();super.onDetachedFromWindow();
        }
        @Override public void onWindowFocusChanged(boolean focused){
            super.onWindowFocusChanged(focused);
            if(!focused&&dragging&&ruler==this)finishDrag(false);
        }
        private void finishDrag(boolean keep){
            stopEdge();dragging=false;
            if(ruler!=this||pixel==null)return;
            if(!keep){band=initialBand;adjust(initial);}
            else{
                if(band==720)s.p.edit().putInt("custom",work).apply();
                saveConfig();
            }
            pixel.setInk(TEXT);updateDuration();
        }
        float point=(work-1f)/(band-1);
        android.animation.ValueAnimator moving;
        void sync(){
            if(moving!=null)moving.cancel();
            float from=point,to=(work-1f)/(band-1);
            moving=Motion.run(this,275,t->{point=from+t*(to-from);invalidate();},null);
        }
        DurationRuler(){super(MainActivity.this);setContentDescription("Duration ruler");setFocusable(true);}
        @Override protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight(),pad=dp(layout.unit(15));
            int ticks=Math.max(8,Math.round((h-2*pad)/dp(layout.unit(10))));
            p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(dp(1));
            for(int i=0;i<=ticks;i++){
                float y=pad+(h-2*pad)*(i-offset)/ticks;
                boolean major=i%5==0;
                p.setColor(MUTED);p.setAlpha(major?170:85);
                float half=w*(major?.245f:.145f);
                c.drawLine(w/2-half,y,w/2+half,y,p);
            }
            float y=pad+(h-2*pad)*point;
            p.setColor(ORANGE);p.setStrokeWidth(dp(layout.unit(4)));
            c.drawLine(w*.235f,y,w*.765f,y,p);
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    if(moving!=null)moving.cancel();
                    stopEdge();dragging=true;initial=work;initialBand=band;extra=0;pixel.setInk(ORANGE);break;
                case MotionEvent.ACTION_MOVE:if(!dragging)return true;break;
                case MotionEvent.ACTION_UP:if(dragging)finishDrag(true);return true;
                default:if(dragging)finishDrag(false);return true;
            }
            float pad=dp(layout.unit(15));
            float y=Math.max(0,Math.min(1,(e.getY()-pad)/Math.max(1,getHeight()-2*pad)));
            int old=work;
            if(y>=.985f){
                if(!atEdge){
                    adjust(initialBand+extra);atEdge=true;began=SystemClock.uptimeMillis();
                    if(work<720)postDelayed(roll,380);
                }
                point=1;
            }else{
                stopEdge();
                adjust(1+Math.round(y*(initialBand+extra-1)));
                point=y;
            }
            if(old!=work)buzz(this);invalidate();return true;
        }
    }
    private void enable(){
        Sheet m=new Sheet(this,dark,"Enable blocking");
        m.note("In Accessibility, turn on Mendel’s Pea blocking, then return to your timer. The service checks the foreground app during a block. It cannot read your screen.");
        m.primary("Open accessibility settings",()->m.then(()->system(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        m.show();
    }
    private void system(Intent intent){
        try{startActivity(intent);}catch(ActivityNotFoundException|SecurityException e){message("Open this option in Android Settings");}
    }
    private boolean ready(){
        if(!FocusService.enabled(this)){enable();return false;}
        if(!s.full()&&s.apps().isEmpty()){message("Choose at least one app to block");editApps(false);return false;}
        return true;
    }
    private void startSession(){
        if(s.active()||!ready())return;
        saveConfig();s.begin(work,rest,cycles);
        ScheduleReceiver.refresh(this);openLock();
    }
    private int valid(EditText e,int min,int max){
        try{int n=Integer.parseInt(e.getText().toString());if(n>=min&&n<=max)return n;}
        catch(NumberFormatException ignored){}
        e.setError("Enter "+min+" to "+max);return -1;
    }
    private void pomodoroDialog(){
        if(s.active()){message("Finish your session to edit rounds");return;}
        Sheet m=new Sheet(this,dark,"Pomodoro");
        m.note("All rounds run to completion. The last round ends with focus.");
        EditText[] input=new EditText[3];
        String[] labels={"Focus · minutes","Break · minutes","Rounds"};
        int[] values={work,rest,cycles},lo={1,0,1},hi={720,120,12};
        for(int i=0;i<3;i++){
            int n=i;LinearLayout line=m.horizontal();
            EditText e=m.input(labels[i],String.valueOf(values[i]),true);
            e.setGravity(Gravity.CENTER);e.setPadding(0,0,0,0);e.setBackground(null);e.setTextSize(16);
            input[n]=e;
            for(int d:new int[]{-1,1}){
                ImageView btn=m.icon(d<0?R.drawable.line_minus:R.drawable.line_plus,m.ink,20);
                btn.setContentDescription((d<0?"Decrease ":"Increase ")+labels[n]);
                btn.setBackground(m.fill(m.paper,20));m.button(btn,()->{
                    int value=valid(e,lo[n],hi[n]);if(value<0)return;
                    e.setText(""+Math.max(lo[n],Math.min(hi[n],value+d)));e.selectAll();
                });
                fixed(line,btn,34,34);if(d<0)fixed(line,e,43,40);
            }
            m.row(new int[]{R.drawable.line_timer,R.drawable.line_moon,R.drawable.line_repeat}[n],labels[n],null,line,111,42);
        }
        m.actions("Single round",()->{if(!s.active()){cycles=1;saveConfig();render();}m.dismiss();},"Apply",()->{
            int focus=valid(input[0],1,720),pause=valid(input[1],0,120),count=valid(input[2],1,12);
            if(focus<0||pause<0||count<0||s.active())return;
            work=focus;rest=pause;cycles=count;band=work<=60?60:work<=180?180:720;
            saveConfig();tab=0;render();m.dismiss();
        });m.show();
    }
    private void settingsDialog(){settings(0);}
    private boolean preference(String key,boolean value){
        if(s.active()&&key.equals("full")){
            message("Finish the current session first");return false;
        }
        s.p.edit().putBoolean(key,value).apply();
        if(key.equals("quiet"))Silence.sync(this,s);
        return true;
    }
    private void settings(int section){
        Sheet m=new Sheet(this,dark,"Settings");
        bindSettings(m,section);
        m.show();
    }
    private void bindSettings(Sheet m,int section){
        // Keep segment and close targets stationary when changing categories.
        int height=Math.min(dp(463),(int)(getResources().getDisplayMetrics().heightPixels*.68f));
        m.scroll.setLayoutParams(new LinearLayout.LayoutParams(-1,height,1));
        m.tabs(new String[]{"Focus","Display","Access"},section,i->{
            if(i==0){
                m.section("Blocking");
                m.toggle(R.drawable.line_shield,"Full-phone blocking","Allow only the apps in your bag",s.full(),on->{
                    if(!preference("full",on))return false;
                    if(tab==1)render();return true;
                });
                m.link(R.drawable.line_block,"Blocked apps","Used when full-phone mode is off",()->m.then(()->editApps(false)));
                m.section("Timer");
                m.link(R.drawable.line_repeat,"Pomodoro",work+" min focus  ·  "+rest+" min break  ·  "+cycles+(cycles==1?" round":" rounds"),()->m.then(this::pomodoroDialog));
                m.link(R.drawable.line_save,"Saved presets",null,()->m.then(this::presets));
                if(s.p.contains("routine3_hour")||s.p.contains("routine3_on"))
                    m.link(R.drawable.line_clock,"Routine 4","From an earlier version",()->m.then(()->{routine=3;tab=2;render();}));
            }else if(i==1){
                m.section("Appearance");
                int theme=s.p.getInt("theme",0);
                Motion.Rail rail=new Motion.Rail(this,theme,m.card,m.ink,m.paper,m.sub);
                String[] modes={"Light","Dark","System"};
                for(int j=0;j<3;j++){
                    int n=j;TextView t=center(modes[j],13,m.ink);
                    rail.item(t,()->{
                        if(n==s.p.getInt("theme",0))return;
                        rail.select(n);s.p.edit().putInt("theme",n).apply();
                        if(isNight(n)!=dark){render();m.retheme(dark,()->bindSettings(m,1));}
                    });
                }
                m.add(m.body,rail,51);
                m.section("Movement & touch");
                m.toggle(R.drawable.line_motion,"Reduce motion","Use instant transitions",s.p.getBoolean("reduce_motion",false),on->preference("reduce_motion",on));
                m.toggle(R.drawable.line_vibrate,"Haptic feedback",null,s.p.getBoolean("haptic",true),on->preference("haptic",on));
                m.section("During a block");
                m.toggle(R.drawable.line_sun,"Keep screen awake",null,s.p.getBoolean("awake",false),on->preference("awake",on));
                m.toggle(R.drawable.line_moon,"Dim when idle","Tap anywhere to wake the timer",s.p.getBoolean("auto_dim",true),on->preference("auto_dim",on));
            }else{
                m.section("System permissions");
                m.link(R.drawable.line_access,"Accessibility",shownEnabled?"Blocking service enabled":"Set up session blocking",()->m.then(this::enable));
                boolean exact=Build.VERSION.SDK_INT<31||getSystemService(AlarmManager.class).canScheduleExactAlarms();
                m.link(R.drawable.line_clock,"Routine timing",exact?"Exact alarms available":"Allow precise start times",()->{
                    if(Build.VERSION.SDK_INT>=31)m.then(()->system(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName()))));
                    else message("Exact alarms are available");
                });
                m.section("Interruptions");
                m.toggle(R.drawable.line_moon,"Silence during sessions","Use Do Not Disturb while focusing",s.p.getBoolean("quiet",false),on->{
                    if(on&&!getSystemService(NotificationManager.class).isNotificationPolicyAccessGranted()){
                        m.then(this::quietAccess);return false;
                    }
                    return preference("quiet",on);
                });
                m.section("Privacy");
                m.note("History and settings stay on this device. The blocking service uses app names and cannot read screen contents.");
            }
        });
    }
    private void quietAccess(){
        Sheet m=new Sheet(this,dark,"Silence during focus");
        m.note("Allow Do Not Disturb access, then switch this on again. Calls follow your existing Do Not Disturb rules.");
        m.primary("Open settings",()->m.then(()->system(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))));
        m.show();
    }
    private void presets(){
        if(s.active()){message("Finish your session to change presets");return;}
        Sheet m=new Sheet(this,dark,"Saved presets");
        m.note("Save your focus time, break length and rounds together.");
        for(int i=0;i<4;i++){
            String k="preset_"+i+"_";String title="Preset "+(i+1);
            boolean saved=s.p.contains(k+"work");
            m.link(saved?R.drawable.line_save:R.drawable.line_plus,title,saved?s.p.getString(k+"name",title):"Save current settings here",()->{
                if(s.active())return;
                if(!saved){savePreset(k);m.then(this::presets);}else m.then(()->editPreset(title,k));
            });
        }
        m.show();
    }
    private void savePreset(String k){
        s.p.edit().putString(k+"name",work+" min / "+rest+" min × "+cycles)
            .putInt(k+"work",work).putInt(k+"rest",rest).putInt(k+"cycles",cycles).apply();
    }
    private void editPreset(String title,String k){
        Sheet m=new Sheet(this,dark,title);m.note(s.p.getString(k+"name",title));
        m.link(R.drawable.line_timer,"Load preset",null,()->{
            if(s.active())return;
            work=s.p.getInt(k+"work",25);rest=s.p.getInt(k+"rest",5);cycles=s.p.getInt(k+"cycles",1);
            band=work<=60?60:work<=180?180:720;saveConfig();tab=0;render();m.dismiss();
        });
        m.link(R.drawable.line_save,"Replace with current settings",null,()->{savePreset(k);m.then(this::presets);});
        m.link(R.drawable.line_trash,"Delete preset",null,()->{
            s.p.edit().remove(k+"work").remove(k+"rest").remove(k+"cycles").remove(k+"name").apply();m.then(this::presets);
        });m.show();
    }
    private String bagName(int n){return s.p.getString("bagName"+n,"Bag "+(n+1));}
    private void rename(String key,String name){
        Sheet m=new Sheet(this,dark,key.startsWith("bag")?"Rename bag":"Rename routine");
        EditText e=m.field("Name",name,false);e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(18)});
        m.primary("Save name",()->{
            String text=e.getText().toString().trim();
            if(text.isEmpty()){e.setError("Enter a name");return;}
            s.p.edit().putString(key,text).apply();render();m.dismiss();
        });m.show();
    }
    private void chooseBag(int n){
        if(s.active()){message("Finish the current session first");return;}
        bag=n;s.p.edit().putInt("bag_index",n).putStringSet("allowed",s.bag(n)).apply();render();
    }
    private void appsPage(){
        BagArt artwork=new BagArt();weight(top,artwork,1);
        artwork.post(()->{if(artwork.isAttachedToWindow())Motion.run(artwork,365,f->{artwork.pop=f;artwork.invalidate();},null);});
        LinearLayout tray=tile(PANEL),buttons=row();
        tray.setPadding(dp(7),dp(7),dp(7),dp(7));
        for(int i=0;i<3;i++){
            final int n=i;
            TextView b=tap(bagName(i),bag==i?ORANGE:BG,bag==i?0xff461b07:MUTED,()->chooseBag(n));
            b.setTextSize(10);b.setOnLongClickListener(v->{rename("bagName"+n,bagName(n));return true;});
            weight(buttons,b,1);if(i<2)gap(buttons,.04f);
        }
        weight(tray,buttons,19);
        List<String> chosen=new ArrayList<>(s.bag(bag));
        for(int y=0;y<2;y++){
            gap(tray,3);LinearLayout slots=row();
            for(int x=0;x<3;x++){
                int i=y*3+x;LinearLayout cell=tile(BG);cell.setBackground(shape(BG,8));
                if(i<chosen.size()){
                    String pkg=chosen.get(i);
                    try{
                        ImageView icon=new ImageView(this);icon.setImageDrawable(getPackageManager().getApplicationIcon(pkg));
                        cell.setContentDescription(getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)));
                        fixed(cell,icon,25,25);
                    }catch(PackageManager.NameNotFoundException ex){cell.addView(center("Remove",11,MUTED));}
                    cell.setOnLongClickListener(v->{if(!s.active()){chosen.remove(pkg);saveBag(chosen);}return true;});
                }else cell.addView(center("+",26,MUTED));
                action(cell,()->editApps(true));weight(slots,cell,1);if(x<2)gap(slots,.04f);
            }
            weight(tray,slots,54);
        }
        weight(root,tray,140);gap(root,6);
        LinearLayout lower=row(),count=tile(BG),tools=column();count.setBackground(outline(16));
        Art bagIcon=new Art(this,Art.BAG,TEXT,"Packed apps");fixed(count,bagIcon,44,44);
        count.addView(center(chosen.size()+" / 6",17,TEXT));action(count,()->editApps(true));
        weight(lower,count,63);gap(lower,3);
        weight(tools,tap("Pack your bag",PANEL,TEXT,()->editApps(true)),1);gap(tools,.06f);
        weight(tools,tap("Rename",PANEL,TEXT,()->rename("bagName"+bag,bagName(bag))),1);
        weight(lower,tools,96);gap(lower,3);
        LinearLayout mode=tile(PANEL);mode.addView(center(s.full()?"Full phone":"Selected",14,TEXT));
        fixed(mode,new View(this),1,6);mode.addView(center("Blocking options",10,MUTED));
        action(mode,this::settingsDialog);weight(lower,mode,96);weight(root,lower,116);
    }
    private void saveBag(Collection<String> entries){
        if(s.active())return;
        Set<String> set=new LinkedHashSet<>(entries);
        s.p.edit().putStringSet("bag_"+bag,set).putStringSet("allowed",set)
            .putString("bag_order"+bag,String.join(",",set)).apply();render();
    }
    private void editApps(boolean allowed){
        if(s.active()){message("Finish the current session first");return;}
        Sheet m=new Sheet(this,dark,allowed?"Pack your bag":"Blocked apps");
        PackageManager pm=getPackageManager();
        List<String> selected=new ArrayList<>(allowed?s.bag(bag):s.p.getStringSet("blocked",Collections.emptySet()));
        m.scroll.setVisibility(View.GONE);
        EditText search=m.input("Search apps","",false);search.setTextSize(15);
        m.add(m.panel,search,47);m.gap(m.panel,10);
        FrameLayout slot=new FrameLayout(this);slot.setBackground(shape(m.card,18));slot.setClipToOutline(true);
        m.panel.addView(slot,new LinearLayout.LayoutParams(-1,(int)(getResources().getDisplayMetrics().heightPixels*.5f),1));
        ListView list=new ListView(this);list.setDivider(null);slot.addView(list,-1,-1);
        TextView empty=center("Loading apps…",14,m.sub);slot.addView(empty,-1,-1);list.setEmptyView(empty);
        TextView save=m.primary("Save",()->{
            if(s.active())return;
            if(allowed)saveBag(selected);
            else s.p.edit().putStringSet("blocked",new HashSet<>(selected)).apply();
            m.dismiss();
        });
        save.setEnabled(false);save.setAlpha(.5f);
        Runnable count=()->save.setText("Save   ·   "+selected.size()+(allowed?" / 6":" selected"));
        Map<String,String> labels=new LinkedHashMap<>();List<String> matches=new ArrayList<>();
        java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
        m.setOnDismissListener(d->worker.shutdownNow());
        android.util.LruCache<String,android.graphics.drawable.Drawable> cache=new android.util.LruCache<>(48);
        BaseAdapter adapter=new BaseAdapter(){
            public int getCount(){return matches.size();}
            public String getItem(int i){return matches.get(i);}
            public long getItemId(int i){return i;}
            public View getView(int i,View old,ViewGroup parent){
                String pkg=getItem(i);LinearLayout line=(LinearLayout)old;
                if(line==null){
                    line=row();line.setPadding(dp(14),dp(11),dp(16),dp(11));
                    fixed(line,new ImageView(MainActivity.this),31,31);
                    TextView label=center("",15,m.ink);label.setGravity(Gravity.CENTER_VERTICAL);
                    label.setPadding(dp(13),0,dp(8),0);line.addView(label,new LinearLayout.LayoutParams(0,dp(32),1));
                    fixed(line,center("",12,Color.WHITE),23,23);
                }
                ImageView icon=(ImageView)line.getChildAt(0);icon.setTag(pkg);
                if(cache.get(pkg)!=null){icon.clearColorFilter();icon.setImageDrawable(cache.get(pkg));}
                else {icon.setImageResource(R.drawable.line_apps);icon.setColorFilter(m.sub);}
                if(cache.get(pkg)==null&&!worker.isShutdown())worker.execute(()->{
                    try{
                        android.graphics.drawable.Drawable drawable=pm.getApplicationIcon(pkg);cache.put(pkg,drawable);
                        handler.post(()->{if(pkg.equals(icon.getTag())&&m.isShowing()){
                            icon.clearColorFilter();icon.setImageDrawable(drawable);
                        }});
                    }catch(PackageManager.NameNotFoundException ignored){}
                });
                ((TextView)line.getChildAt(1)).setText(labels.get(pkg));
                boolean on=selected.contains(pkg);TextView badge=(TextView)line.getChildAt(2);
                badge.setText(!on?"":allowed?""+(selected.indexOf(pkg)+1):"✓");
                GradientDrawable g=shape(on?ORANGE:m.card,20);if(!on)g.setStroke(dp(1.5f),m.track);badge.setBackground(g);
                return line;
            }
        };
        list.setAdapter(adapter);list.setOnItemClickListener((l,v,i,id)->{
            String pkg=matches.get(i);
            if(!selected.remove(pkg)){
                if(allowed&&selected.size()>=6){message("Choose up to six apps per bag");return;}
                selected.add(pkg);
            }
            buzz(v);count.run();adapter.notifyDataSetChanged();
            View badge=((LinearLayout)v).getChildAt(2);
            Motion.run(badge,215,t->{badge.setScaleX(.68f+.32f*t);badge.setScaleY(.68f+.32f*t);},null);
        });
        Runnable filter=()->{
            String term=search.getText().toString().toLowerCase(Locale.ROOT);matches.clear();
            for(String pkg:labels.keySet())if(labels.get(pkg).toLowerCase(Locale.ROOT).contains(term))matches.add(pkg);
            adapter.notifyDataSetChanged();
        };
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence x,int a,int b,int c){}
            public void afterTextChanged(android.text.Editable x){}
            public void onTextChanged(CharSequence x,int a,int b,int c){filter.run();}
        });
        m.show();
        worker.execute(()->{
            Map<String,String> found=new HashMap<>();
            for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
                if(Thread.interrupted())return;
                String pkg=r.activityInfo.packageName;if(!pkg.equals(getPackageName()))found.put(pkg,r.loadLabel(pm).toString());
            }
            List<String> names=new ArrayList<>(found.keySet());names.sort(Comparator.comparing(found::get,String.CASE_INSENSITIVE_ORDER));
            handler.post(()->{
                if(!m.isShowing())return;
                for(String pkg:names)labels.put(pkg,found.get(pkg));
                selected.retainAll(names);empty.setText("No matching apps");count.run();filter.run();save.setEnabled(true);save.setAlpha(1);
                list.setTranslationY(dp(12));list.animate().translationY(0).setInterpolator(Motion.EASE).setDuration(Motion.enabled(this)?205:0).start();
            });
        });
    }
    private final class BagArt extends View {
        final Paint paint=new Paint();
        final int[] counts={s.bag(0).size(),s.bag(1).size(),s.bag(2).size()};
        float pop=0;
        BagArt(){super(MainActivity.this);setContentDescription("App bags");}
        protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight(),u=Math.min(w/60f,h/25f);
            c.save();c.translate((w-50*u)/2,(h-16*u)/2);c.scale(u,u);
            for(int n=0;n<3;n++){
                float lift=n==bag?(1-pop)*2.5f:0;c.save();c.translate(0,lift);
                int col=n==bag?Motion.mix(MUTED,ORANGE,pop):MUTED;paint.setColor(col);
                c.drawRect(0,3,4,12,paint);c.drawRect(5,0,10,12,paint);c.drawRect(11,3,15,12,paint);
                paint.setColor(CARD);c.drawRect(6,1,9,2,paint);
                for(int j=0;j<3;j++){
                    float x=1.5f+4*j;paint.setColor(j<counts[n]?col:MUTED);
                    c.drawRect(x,13.4f,x+2.9f,16.3f,paint);
                    if(counts[n]>3){paint.setColor(j+3<counts[n]?col:BORDER);c.drawRect(x,17,x+2.9f,17.6f,paint);}
                }
                c.restore();c.translate(17.5f,0);
            }c.restore();
        }
    }

    private float routineFrom=-1;
    private void routineTimer(String k){
        Sheet m=new Sheet(this,dark,"Routine Pomodoro");
        m.note("Repeats during this routine. Breaks keep the block active. Changes apply to the next run.");
        EditText a=m.field("Focus minutes",String.valueOf(s.p.getInt(k+"focus",25)),true);
        EditText b=m.field("Break minutes",String.valueOf(s.p.getInt(k+"pause",5)),true);
        m.primary("Save intervals",()->{
            int focus=valid(a,1,180),pause=valid(b,1,60);
            if(focus<1||pause<1)return;
            s.p.edit().putInt(k+"focus",focus).putInt(k+"pause",pause).apply();
            m.then(this::render);
        });
        m.show();
    }
    private void routinePage(){
        String k=ScheduleReceiver.key(routine);
        int start=s.p.getInt(k+"hour",0)*60+s.p.getInt(k+"minute",0);
        int len=s.p.getInt(k+"duration",60),mask=s.p.getInt(k+"days",127);
        boolean enabled=s.p.getBoolean(k+"on",false);
        int end=(start+len)%1440;
        int ink=enabled?TEXT:dark?MUTED:0xffaba9a7;
        LinearLayout clocks=row();
        PixelDigits a=new PixelDigits(this,ink),b=new PixelDigits(this,ink);
        a.setValue(hm(start));b.setValue(hm(end));
        action(a,()->pickTime(true,start,end));action(b,()->pickTime(false,start,end));
        weight(clocks,a,1);gap(clocks,.04f);weight(clocks,b,1);
        gap(top,14);weight(top,clocks,45);gap(top,6);
        weight(top,new View(this){
            final Paint p=new Paint();
            protected void onDraw(Canvas c){
                float step=getWidth()*.92f/48;
                for(int i=0;i<48;i++){
                    float x=getWidth()*.04f+i*step;
                    boolean lit=(i*30-start+1440)%1440<len || i==start/30;
                    p.setColor(lit?(enabled?ORANGE:0xffffa580):BORDER);p.setAlpha(lit?255:140);
                    c.drawRect(x,0,x+step*.84f,Math.min(getHeight(),step*.84f),p);
                }
            }
        },5);gap(top,4);
        TextView pom=center("Pomodoro  ·  "+s.p.getInt(k+"focus",25)+" min  /  "+s.p.getInt(k+"pause",5)+" min   ›",12,TEXT);
        pom.setContentDescription("Routine Pomodoro");pom.setBackground(shape(PANEL,18));
        action(pom,()->routineTimer(k));LinearLayout pomRow=row();gap(pomRow,1);weight(pomRow,pom,3);gap(pomRow,1);
        weight(top,pomRow,25);gap(top,5);
        LinearLayout tabsRow=row();
        float from=routineFrom;routineFrom=-1;
        Motion.Rail tabsRail=new Motion.Rail(this,routine,BG,PANEL,TEXT,MUTED);
        weight(tabsRow,tabsRail,1);
        for(int i=0;i<(routine==3?4:3);i++){
            int n=i;String key=ScheduleReceiver.key(n);
            int time=s.p.getInt(key+"hour",0)*60+s.p.getInt(key+"minute",0);
            boolean on=s.p.getBoolean(key+"on",false);
            LinearLayout t=tile(Color.TRANSPARENT);
            String name=s.p.getString("routineName"+n,"Routine "+(n+1));
            weight(t,center(name.toUpperCase(Locale.US),9,n==routine?TEXT:MUTED),1);
            weight(t,center(hm(time),16,n==routine?TEXT:MUTED),1.2f);
            LinearLayout indicator=row();gap(indicator,1);View line=new View(this);
            line.setBackground(shape(on?ORANGE:BORDER,3));indicator.addView(line,new LinearLayout.LayoutParams(0,dp(2),2));gap(indicator,1);
            weight(t,indicator,1);t.setContentDescription("Routine "+(n+1));
            tabsRail.item(t,()->{
                if(n==routine)return;
                routineFrom=tabsRail.position;routine=n;render();
            });
            t.setOnLongClickListener(v->{rename("routineName"+n,name);return true;});
        }
        if(from>=0&&Motion.enabled(this)){
            tabsRail.position=from;tabsRail.index=-1;
            tabsRail.post(()->{if(tabsRail.isAttachedToWindow())tabsRail.select(routine);});
        }
        LinearLayout power=tile(PANEL);power.setPadding(dp(3),dp(3),dp(3),dp(3));
        power.setContentDescription(enabled?"Disable routine":"Enable routine");
        for(int i=0;i<2;i++){
            View paddle=new View(this);paddle.setBackground((i==0)==enabled?shape(enabled?ORANGE:MUTED,6):outline(6));
            weight(power,paddle,1);if(i==0)gap(power,.12f);
        }
        Runnable toggle=()->{
            int live=s.p.getInt(k+"days",127);
            if(!enabled&&(live==0||!ready())){if(live==0)message("Choose a weekday");return;}
            Runnable change=()->{
                s.p.edit().putBoolean(k+"on",!enabled).apply();
                ScheduleReceiver.refresh(this);render();
                if(s.active()&&s.full()&&!s.resting()&&shownEnabled)openLock();
            };
            if(!enabled){
                String policy=s.full()?"Allowed apps from "+bagName(routine==3?bag:routine):"Your list of blocked apps";
                Sheet m=new Sheet(this,dark,"Enable routine?");
                m.row(R.drawable.line_clock,hm(start)+" – "+hm(end),policy,null,0,0);
                m.note("This can start immediately. Blocks run to completion, including Pomodoro breaks.");
                m.actions("Cancel",m::dismiss,"Enable",()->m.then(change));m.show();
            }else change.run();
        };
        action(power,toggle);fixed(tabsRow,power,45,-1);weight(root,tabsRow,58);gap(root,2);
        LinearLayout panel=tile(PANEL);panel.setBackground(shape(PANEL,11));LinearLayout days=row();
        days.setPadding(dp(10),0,dp(10),0);
        for(int i=0;i<7;i++){
            int bit=1<<((i+6)%7);boolean selected=(mask&bit)!=0;
            LinearLayout day=column();weight(day,center("SMTWTFS".substring(i,i+1),17,MUTED),1);
            Motion.Toggle track=new Motion.Toggle(this,selected,BG,enabled?ORANGE:0xffed956f,BORDER,true);
            weight(day,track,2.6f);day.setSelected(selected);
            String name=DayOfWeek.of((i+6)%7+1).toString();
            day.setContentDescription(name+(selected?" on":" off"));
            action(day,()->{
                if(enabled){message("Turn the routine off to edit it");return;}
                int updated=s.p.getInt(k+"days",127)^bit;boolean on=(updated&bit)!=0;
                s.p.edit().putInt(k+"days",updated).apply();
                track.set(on);day.setSelected(on);day.setContentDescription(name+(on?" on":" off"));
            });
            weight(days,day,1);if(i<6)gap(days,.34f);
        }
        weight(panel,days,109);gap(panel,13);
        TextView status=center((enabled?"On":"Off")+"   ·   "+duration(len),12,enabled?ORANGE:MUTED);
        action(status,toggle);weight(panel,status,21);
        LinearLayout tracks=row();tracks.setPadding(dp(8),0,dp(8),0);
        weight(tracks,new TimeRail(true,start,end),1);gap(tracks,.05f);weight(tracks,new TimeRail(false,start,end),1);
        weight(panel,tracks,45);
        LinearLayout labels=row();weight(labels,center("START",9,MUTED),1);weight(labels,center("END",9,MUTED),1);
        weight(panel,labels,16);weight(root,panel,202);
        if(from>=0&&Motion.enabled(this)){
            int direction=Float.compare(routine,from);
            for(View v:new View[]{clocks,panel}){
                v.setTranslationX(dp(22)*direction);v.setAlpha(.52f);
                v.animate().translationX(0).alpha(1).setDuration(v==clocks?255:315).setInterpolator(Motion.EASE).start();
            }
        }
    }
    private void setClock(boolean first,int time,int start,int end){
        int a=first?time:start,b=first?end:time;
        int len=(b-a+1440)%1440;
        if(len<1||len>720){
            if(!first){message("Choose an end within 12 hours of the start");return;}
            len=(end-start+1440)%1440;
        }
        String k=ScheduleReceiver.key(routine);
        if(s.p.getBoolean(k+"on",false)){message("Turn the routine off to edit it");return;}
        s.p.edit().putInt(k+"hour",a/60).putInt(k+"minute",a%60).putInt(k+"duration",len).remove(k+"last").apply();
        render();
    }
    private void pickTime(boolean first,int start,int end){
        if(s.p.getBoolean(ScheduleReceiver.key(routine)+"on",false)){message("Turn the routine off to edit it");return;}
        Sheet m=new Sheet(this,dark,first?"Start time":"End time");int n=first?start:end;
        m.note("Enter a time using the 24-hour clock.");
        LinearLayout time=m.horizontal();m.add(m.body,time,84);
        EditText[] values=new EditText[2];
        for(int i=0;i<2;i++){
            EditText input=m.input(i==0?"Hour":"Minute",String.format(Locale.US,"%02d",i==0?n/60:n%60),true);
            input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(2)});
            input.setTextSize(34);input.setGravity(Gravity.CENTER);weight(time,input,1);values[i]=input;
            if(i==0)fixed(time,center(":",26,m.sub),32,-1);
        }
        m.gap(m.body,8);
        m.primary("Set time",()->{
            int hr=valid(values[0],0,23),min=valid(values[1],0,59);if(hr<0||min<0)return;
            int v=hr*60+min,len=Math.floorMod(v-start,1440);
            if(!first&&(len<1||len>720)){values[0].setError("Choose an end within 12 hours");return;}
            setClock(first,v,start,end);m.dismiss();
        });m.show();
    }
    private final class TimeRail extends View {
        final Paint p=new Paint(1);final int start,end;final boolean first;
        float down;int delta;
        TimeRail(boolean first,int start,int end){
            super(MainActivity.this);this.first=first;this.start=start;this.end=end;
            setBackground(outline(8));setContentDescription(first?"Start time":"End time");
            setOnClickListener(v->pickTime(first,start,end));
        }
        protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight();p.setColor(BORDER);p.setAlpha(115);p.setStrokeWidth(dp(.65f));
            for(int i=-14;i<=14;i++){float x=w/2+i*w/31;c.drawLine(x,h*.27f,x,h*.73f,p);}
            p.setColor(ORANGE);p.setStrokeWidth(dp(1.4f));c.drawLine(w/2,0,w/2,h*.26f,p);c.drawLine(w/2,h*.74f,w/2,h,p);
            if(delta!=0){
                p.setColor(TEXT);p.setTextSize(dp(17));p.setTextAlign(Paint.Align.CENTER);
                c.drawText(hm(Math.floorMod((first?start:end)+delta,1440)),w/2,h*.62f,p);
            }
        }
        public boolean onTouchEvent(MotionEvent e){
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:down=e.getX();return true;
                case MotionEvent.ACTION_MOVE:
                    int value=Math.round((down-e.getX())/dp(5))*5;
                    if(delta!=value){delta=value;buzz(this);invalidate();}return true;
                case MotionEvent.ACTION_UP:
                    int target=Math.floorMod((first?start:end)+delta,1440);
                    if(delta==0)performClick();else handler.post(()->setClock(first,target,start,end));
                    delta=0;invalidate();return true;
                default:delta=0;invalidate();return true;
            }
        }
    }
    private void statsPage(){
        statsData=new HistoryStrip();weight(top,statsData,1);
        statsLabel=center("",10,TEXT);weight(root,statsLabel,28);
        LinearLayout nav=row();nav.setBackground(outline(16));
        Art prev=new Art(this,Art.LEFT,MUTED,"Previous period"),next=new Art(this,Art.RIGHT,MUTED,"Next period");
        prev.scale=next.scale=.34f;action(prev,()->moveDate(-1));action(next,()->moveDate(1));
        fixed(nav,prev,54,-1);
        View line=new View(this);line.setBackgroundColor(BORDER);fixed(nav,line,1,-1);
        String title=period==0?date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy",Locale.US)):
            period==1?date.format(DateTimeFormatter.ofPattern("MMMM yyyy",Locale.US)):""+date.getYear();
        TextView t=center(title.toUpperCase(Locale.US),12,TEXT);
        action(t,()->{date=LocalDate.now();render();});weight(nav,t,1);
        View line2=new View(this);line2.setBackgroundColor(BORDER);fixed(nav,line2,1,-1);fixed(nav,next,54,-1);
        if(!canAdvance()){next.setAlpha(.35f);next.setEnabled(false);}
        weight(root,nav,36);gap(root,11);
        LinearLayout area=row(),selector=column();
        for(int i=0;i<3;i++){
            int n=i;TextView item=tap(new String[]{"Day","Month","Year"}[i],period==i?TEXT:PANEL,period==i?WHITE:TEXT,()->{period=n;render();});
            item.setTextSize(11);weight(selector,item,1);if(i<2)gap(selector,.045f);
        }
        weight(area,selector,43);gap(area,3);HistoryDial dial=new HistoryDial();statsDial=dial;
        dial.setBackground(shape(PANEL,16));weight(area,dial,212);weight(root,area,196);
        statsData.show(selected());
        HistoryStrip strip=statsData;
        if(strip.peak>0)strip.post(()->{if(strip.isAttachedToWindow())Motion.run(strip,360,fraction->{strip.growth=fraction;strip.invalidate();},null);});
    }
    private boolean canAdvance(){
        LocalDate today=LocalDate.now();
        return period==0?date.isBefore(today):period==1?YearMonth.from(date).isBefore(YearMonth.from(today)):date.getYear()<today.getYear();
    }
    private void moveDate(int dir){
        if(dir>0&&!canAdvance())return;
        date=period==0?date.plusDays(dir):period==1?date.plusMonths(dir):date.plusYears(dir);
        if(date.isAfter(LocalDate.now()))date=LocalDate.now();
        render();
    }
    private int selected(){return period==0?LocalTime.now().getHour():period==1?date.getDayOfMonth()-1:date.getMonthValue()-1;}
    private int count(){return period==0?24:period==1?date.lengthOfMonth():12;}
    private int latest(){
        if(canAdvance())return count()-1;
        return period==0?LocalTime.now().getHour():period==1?LocalDate.now().getDayOfMonth()-1:LocalDate.now().getMonthValue()-1;
    }
    private final class HistoryStrip extends View {
        final Paint paint=new Paint();final long[] values=new long[count()];
        int index;long peak,total;float growth;
        HistoryStrip(){
            super(MainActivity.this);
            for(int i=0;i<values.length;i++){
                if(period==0)values[i]=s.hour(date,i);
                else if(period==1)values[i]=s.day(date.withDayOfMonth(i+1));
                else{
                    LocalDate first=date.withDayOfMonth(1).withMonth(i+1);
                    for(int j=0;j<first.lengthOfMonth();j++)values[i]+=s.day(first.plusDays(j));
                }
                peak=Math.max(peak,values[i]);total+=values[i];
            }
            if(period==0)total=s.day(date);
        }
        void show(int i){
            index=Math.min(i,latest());
            String caption=period==0?hm(index*60):period==1?
                date.withDayOfMonth(index+1).format(DateTimeFormatter.ofPattern("EEEE d",Locale.US)):
                Month.of(index+1).getDisplayName(java.time.format.TextStyle.SHORT,Locale.US);
            String info=caption+"   ·   "+duration((int)(values[index]/State.MIN));
            if(total>0)info+="   /   "+duration((int)(total/State.MIN))+" total";
            statsLabel.setText(info.toUpperCase(Locale.US));
            setContentDescription(info);invalidate();
            statsDial.glide(index);
        }
        protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight(),step=w*.92f/values.length,side=step*.53f;
            int last=latest();
            for(int i=0;i<values.length;i++){
                float x=w*.04f+step*(i+.5f)-side/2;
                int n=peak==0?0:Math.round((float)values[i]/peak*(h*.7f/step));
                paint.setColor(i==index?ORANGE:i>last?BORDER:TEXT);
                if(i>last)paint.setAlpha(135);
                for(int j=0;j<=n;j++){float y=h*.91f-step*j*growth;c.drawRect(x,y-side,x+side,y,paint);}
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            int i=(int)((e.getX()/getWidth()-.04f)/.92f*values.length);
            int next=Math.min(latest(),Math.max(0,i));
            if(next!=index)show(next);return true;
        }
    }
    private final class HistoryDial extends View {
        final Paint p=new Paint(1);
        final HistoryStrip data=statsData;
        private float pointer=selected();
        android.animation.ValueAnimator motion;
        void glide(int index){
            if(motion!=null)motion.cancel();
            float origin=pointer,step=index-origin;
            step-=Math.round(step/count())*count();
            final float delta=step;
            motion=Motion.run(this,145,t->{pointer=origin+t*delta;invalidate();},null);
        }
        HistoryDial(){super(MainActivity.this);setContentDescription("Drag to inspect focus history");}
        protected void onDraw(Canvas c){
            float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)*.76f;
            p.setStyle(Paint.Style.FILL);p.setColor(BG);c.drawCircle(x,y,r,p);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(.7f));p.setColor(BORDER);p.setAlpha(145);
            c.drawCircle(x,y,r,p);
            for(int i=0;i<count();i++){
                double angle=2*Math.PI*i/count()-Math.PI/2;float u=(float)Math.cos(angle),v=(float)Math.sin(angle);
                c.drawLine(x+r*u*1.12f,y+r*v*1.12f,x+r*u*1.21f,y+r*v*1.21f,p);
            }
            double a=2*Math.PI*pointer/count()-Math.PI/2;
            p.setStyle(Paint.Style.FILL);p.setColor(ORANGE);
            c.drawCircle(x+(float)Math.cos(a)*r*.67f,y+(float)Math.sin(a)*r*.67f,r*.09f,p);
        }
        public boolean onTouchEvent(MotionEvent e){
            float x=e.getX()-getWidth()/2f,y=e.getY()-getHeight()/2f;
            if(Math.hypot(x,y)<dp(18))return true;
            int i=Math.floorMod((int)Math.round(Math.atan2(x,-y)*count()/(2*Math.PI)),count());
            if(i!=data.index){data.show(i);buzz(this);}return true;
        }
    }
}
