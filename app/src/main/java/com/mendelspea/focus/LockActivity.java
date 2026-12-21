package com.mendelspea.focus;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public final class LockActivity extends FullScreenActivity {
    static boolean visible;
    private static final int PANEL=0xff21201f,CLOCK=0xff2c2a29,WHITE=0xfff5f3ef,MUTED=0xffc0bbb5;
    private final Handler h=new Handler(Looper.getMainLooper());
    private final Ambience audio=new Ambience();
    private final List<View> hide=new ArrayList<>();
    private final String[] sounds={"Silent","Rain","Brown","Fan","Waves","White noise","City"};
    private State s;
    private TimerLayout layout;
    private TextView ends,sound,round,pomoTime,pomoMode,pomoButton,percent;
    private HoldTile plus;
    private Progress progress;
    private LinearLayout top,sec;
    private PixelDigits main,seconds;
    private Lamps extensions;
    private boolean dimmed,consuming;
    private float darkness;
    private android.animation.ValueAnimator fade;
    private long previous=-1;

    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    private LinearLayout tile(){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);l.setBackground(shape(PANEL,layout.radius));return l;
    }
    private void weight(LinearLayout parent,View child,float w){
        boolean vert=parent.getOrientation()==LinearLayout.VERTICAL;
        parent.addView(child,new LinearLayout.LayoutParams(vert?-1:0,vert?0:-1,w));
    }
    private void tap(View v,Runnable action){
        Motion.press(v);v.setOnClickListener(a->{if(s.p.getBoolean("haptic",true))a.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);action.run();});
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);s=new State(this);layout=new TimerLayout(this);
        getWindow().setStatusBarColor(Color.BLACK);getWindow().setNavigationBarColor(Color.BLACK);
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        if(s.p.getBoolean("awake",false))getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        build();
    }
    private LinearLayout detail(String name,TextView value){
        LinearLayout box=tile();
        int pad=dp(layout.unit(7));box.setPadding(pad,0,pad,0);
        layout.fixed(box,layout.type(name,12,MUTED,true),-1,layout.unit(20));
        layout.fixed(box,new Space(this),1,layout.unit(4));
        layout.fixed(box,value,-1,layout.unit(32));
        return box;
    }
    private void build(){
        Art brand=new Art(this,Art.BRAND,WHITE,"Mendel's Pea");hide.add(brand);
        LinearLayout stage=new LinearLayout(this),body=new LinearLayout(this);
        stage.setOrientation(LinearLayout.VERTICAL);body.setOrientation(LinearLayout.VERTICAL);
        top=tile();top.setBackground(shape(CLOCK,layout.radius));
        main=new PixelDigits(this,WHITE);main.hero=true;weight(top,main,1);
        layout.clockAndBody(stage,top,body);
        LinearLayout middle=new LinearLayout(this),grid=new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        sec=tile();seconds=new PixelDigits(this,WHITE);seconds.seconds=true;weight(sec,seconds,1);
        weight(middle,sec,54);layout.space(middle);
        plus=new HoldTile();plus.setId(R.id.extend_block);
        layout.fixed(plus,layout.type("+15",46,WHITE,false),-1,layout.unit(54));
        layout.fixed(plus,new Space(this),1,layout.unit(2));
        layout.fixed(plus,layout.type("HOLD 2s",13,MUTED,true),-1,layout.unit(21));
        layout.fixed(plus,new Space(this),1,layout.unit(11));
        extensions=new Lamps();layout.fixed(plus,extensions,-1,layout.unit(9));
        plus.setContentDescription("Hold to add fifteen minutes");
        hide.add(plus);weight(middle,plus,46);weight(grid,middle,66);layout.space(grid);
        LinearLayout bottom=new LinearLayout(this);hide.add(bottom);
        ends=layout.type("",21,WHITE,false);round=layout.type("",21,WHITE,false);
        sound=layout.type("",21,WHITE,false);
        weight(bottom,detail("ENDS",ends),1);layout.space(bottom);
        weight(bottom,detail(s.routine()?"ROUTINE":"ROUND",round),1);layout.space(bottom);
        LinearLayout ambience=detail("SOUND",sound);
        ambience.setContentDescription("Focus sounds");tap(ambience,this::chooseSound);
        weight(bottom,ambience,1);weight(grid,bottom,34);
        weight(body,grid,1);layout.space(body);
        LinearLayout strip=new LinearLayout(this);strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setBackground(shape(PANEL,layout.radius));
        int padding=dp(layout.unit(16));strip.setPadding(padding,0,padding,0);
        if(s.routine()){
            LinearLayout caption=new LinearLayout(this);caption.setOrientation(LinearLayout.VERTICAL);
            caption.setGravity(Gravity.CENTER_VERTICAL);
            pomoMode=layout.type("",12,0xffff8956,true);pomoMode.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            pomoTime=layout.type("",24,WHITE,false);pomoTime.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            layout.fixed(caption,pomoMode,-1,layout.unit(19));layout.fixed(caption,pomoTime,-1,layout.unit(31));weight(strip,caption,1);
            // Expose both fields as one clock. Screen readers can query the
            // current time without receiving a text-change event every second.
            pomoTime.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            pomoMode.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            caption.setAccessibilityDelegate(new View.AccessibilityDelegate(){
                @Override public void onInitializeAccessibilityNodeInfo(View v,android.view.accessibility.AccessibilityNodeInfo node){
                    super.onInitializeAccessibilityNodeInfo(v,node);
                    node.setContentDescription("Pomodoro options, "+pomoMode.getText()+", "+pomoTime.getText());
                }
            });
            tap(caption,this::pomoOptions);
            pomoButton=layout.type("Pause",16,WHITE,false);pomoButton.setId(R.id.pomo_toggle);pomoButton.setBackground(shape(0xff373330,26));
            tap(pomoButton,()->control(State.Action.PLAY_PAUSE));
            TextView next=layout.type("Skip",16,WHITE,false);next.setId(R.id.pomo_next);next.setBackground(shape(0xff373330,26));tap(next,()->control(State.Action.NEXT));
            strip.addView(pomoButton,new LinearLayout.LayoutParams(dp(layout.unit(86)),dp(Math.max(48,layout.unit(46)))));
            strip.addView(new View(this),dp(6),1);strip.addView(next,new LinearLayout.LayoutParams(dp(layout.unit(65)),dp(Math.max(48,layout.unit(46)))));
        }else{
            TextView caption=layout.type("FOCUS",13,WHITE,true);
            layout.fixed(strip,caption,layout.unit(60),-1);layout.space(strip);
            progress=new Progress();weight(strip,progress,1);layout.space(strip);
            percent=layout.type("0%",16,WHITE,false);
            layout.fixed(strip,percent,layout.unit(48),-1);
        }
        hide.add(strip);layout.fixed(body,strip,-1,layout.barHeight);
        LinearLayout dock=makeDock();
        LinearLayout root=layout.wrap(Color.BLACK,brand,stage,dock);
        setContentView(root);root.requestApplyInsets();update();
        if(Motion.enabled(this)&&(getIntent().getFlags()&Intent.FLAG_ACTIVITY_NO_ANIMATION)==0){
            int i=0;
            for(View v:new View[]{top,middle,bottom,strip,dock}){
                v.setAlpha(.15f);v.setTranslationY(dp(12));
                v.animate().alpha(1).translationY(0).setStartDelay(i++*34L).setDuration(355).setInterpolator(Motion.EASE).start();
            }
        }
    }
    private final class Lamps extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Lamps(){super(LockActivity.this);}
        protected void onDraw(Canvas c){
            int used=s.p.getInt("extensions",0);
            float r=getHeight()*.42f;
            for(int i=0;i<4;i++){
                float x=getWidth()/2f+(i-1.5f)*r*4;
                paint.setColor(i<used?0xffff793f:0xff605b55);
                c.drawCircle(x,getHeight()/2f,r,paint);
            }
        }
    }
    private int mode(){return Math.max(0,Math.min(sounds.length-1,s.p.getInt("ambience",0)));}
    private void chooseSound(){
        Sheet m=new Sheet(this,true,"Focus sounds");
        for(int i=0;i<sounds.length;i++){
            int n=i;
            m.choice(i==0?R.drawable.line_moon:R.drawable.line_sound,sounds[i],null,mode()==n,()->{
                s.p.edit().putInt("ambience",n).apply();audio.start(n);update();m.dismiss();
            });
        }
        m.show();
    }
    private LinearLayout makeDock(){
        LinearLayout dock=new LinearLayout(this);dock.setGravity(Gravity.CENTER);
        dock.setBackground(shape(CLOCK,layout.dockHeight));
        int pad=dp(5);dock.setPadding(pad,pad,pad,pad);
        Art dim=new Art(this,Art.DIM,WHITE,"Dim display");dim.scale=.51f;
        tap(dim,()->dim(true));weight(dock,dim,1);
        int capacity=Math.max(1,Math.min(4,(layout.dockWidth-10)/48-2));
        Set<String> chosen=s.apps();
        boolean overflow=!s.full()||chosen.size()>capacity;
        int limit=overflow?capacity-1:capacity;
        int added=0;
        if(s.full())for(String pkg:chosen){
            if(added>=limit)break;
            Intent launch=getPackageManager().getLaunchIntentForPackage(pkg);
            if(launch==null||pkg.equals(getPackageName()))continue;
            try{
                ImageView icon=new ImageView(this);icon.setImageDrawable(getPackageManager().getApplicationIcon(pkg));
                icon.setContentDescription(getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)));
                int inset=dp(layout.unit(9));icon.setPadding(inset,inset,inset,inset);tap(icon,()->launch(launch));
                icon.setOnLongClickListener(v->{available();return true;});
                weight(dock,icon,1);added++;
            }catch(PackageManager.NameNotFoundException ignored){}
        }
        if(overflow||added==0||added<chosen.size()){
            Art more=new Art(this,Art.GRID,WHITE,"Available apps");more.scale=.58f;
            more.setBackground(shape(0xff413e3b,layout.dockHeight));tap(more,this::available);
            weight(dock,more,1);
        }
        Art call=new Art(this,Art.PHONE,WHITE,"Open phone");call.scale=.51f;
        tap(call,()->launch(new Intent(Intent.ACTION_DIAL)));weight(dock,call,1);
        hide.add(dock);return dock;
    }
    private void launch(Intent intent){
        try{startActivity(intent);}catch(RuntimeException e){Toast.makeText(this,"App unavailable",Toast.LENGTH_SHORT).show();}
    }
    private void available(){
        List<String> names=new ArrayList<>();List<Intent> intents=new ArrayList<>();
        Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        Set<String> selected=s.apps(),seen=new HashSet<>();PackageManager pm=getPackageManager();
        for(ResolveInfo r:pm.queryIntentActivities(query,0)){
            String pkg=r.activityInfo.packageName;
            if(pkg.equals(getPackageName())||!seen.add(pkg)||s.full()!=selected.contains(pkg))continue;
            Intent launch=pm.getLaunchIntentForPackage(pkg);
            if(launch!=null){names.add(r.loadLabel(pm).toString());intents.add(launch);}
        }
        Sheet m=new Sheet(this,true,"Available apps");
        if(names.isEmpty())m.note("Your bag is empty. You can pack apps before your next session.");
        for(int i=0;i<names.size();i++){
            int n=i;m.link(R.drawable.line_apps,names.get(n),null,()->m.then(()->launch(intents.get(n))));
        }
        m.show();
    }
    private void control(State.Action action){
        s.control(action,System.currentTimeMillis());updatePomodoro();
    }
    private void pomoOptions(){
        Sheet m=new Sheet(this,true,"Routine Pomodoro");
        m.note(s.p.getInt("pomo_work",25)+" min focus  ·  "+s.p.getInt("pomo_rest",5)+" min break. The block stays active through breaks.");
        m.link(R.drawable.line_repeat,"Reset Pomodoro","Return to the first focus interval",()->m.then(()->control(State.Action.RESET)));
        m.show();
    }
    private void updatePomodoro(){
        if(pomoTime==null||!s.routine())return;
        State.Phase phase=s.phase(System.currentTimeMillis());
        String label=(s.paused()?"PAUSED":phase.rest?"BREAK":"FOCUS")+"  ·  "+phase.number;
        if(!label.contentEquals(pomoMode.getText())){
            pomoMode.setText(label);pomoMode.setTextColor(phase.rest?0xffa3d5b4:0xffff8956);
            pomoButton.setText(s.paused()?"Resume":"Pause");
            Motion.run(pomoMode,210,t->{pomoMode.setAlpha(.45f+.55f*t);pomoMode.setTranslationY(dp(3)*(1-t));},null);
        }
        String value=State.clock(phase.left);
        if(!value.contentEquals(pomoTime.getText()))pomoTime.setText(value);
    }
    private final class Progress extends View {
        float fraction;
        final Paint paint=new Paint(1);
        Progress(){super(LockActivity.this);}
        @Override protected void onDraw(Canvas c){
            float w=getWidth(),y=getHeight()/2f,r=dp(3);
            float f=fraction;
            paint.setColor(0xff403b38);c.drawRoundRect(0,y-r,w,y+r,r,r,paint);
            paint.setColor(0xffff763e);c.drawRoundRect(0,y-r,Math.max(r*2,w*f),y+r,r,r,paint);
        }
    }
    private final class HoldTile extends LinearLayout {
        static final long HOLD=2000;
        final Paint ring=new Paint(Paint.ANTI_ALIAS_FLAG);
        long began,deadline;
        boolean down;
        float fill;
        HoldTile(){
            super(LockActivity.this);setOrientation(VERTICAL);setGravity(Gravity.CENTER);
            setBackground(shape(PANEL,layout.radius));setWillNotDraw(false);setFocusable(true);
            ring.setColor(0xffff753b);ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(dp(3));ring.setStrokeCap(Paint.Cap.ROUND);
        }
        private final Runnable advance=new Runnable(){public void run(){
            if(!down)return;
            long elapsed=SystemClock.uptimeMillis()-began;
            if(!hasWindowFocus()||dimmed||!visible||deadline!=s.end()){cancelHold();return;}
            fill=Math.min(1f,elapsed/(float)HOLD);invalidate();
            if(elapsed<HOLD){postOnAnimation(this);return;}
            cancelHold();
            if(s.remaining()>0&&s.extend()){
                ScheduleReceiver.refresh(LockActivity.this);
                if(s.p.getBoolean("haptic",true))performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                Motion.run(extensions,360,t->{
                    float bump=1+.22f*(float)Math.sin(t*Math.PI);
                    extensions.setScaleX(bump);extensions.setScaleY(bump);
                },null);
                update();
            }
        }};
        void cancelHold(){down=false;fill=0;removeCallbacks(advance);invalidate();}
        private void beginHold(long now){
            if(down)return;
            if(s.p.getInt("extensions",0)>=4){Toast.makeText(getContext(),"Four extensions used",Toast.LENGTH_SHORT).show();return;}
            deadline=s.end();began=now;down=true;postOnAnimation(advance);
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:beginHold(e.getEventTime());break;
                case MotionEvent.ACTION_MOVE:
                    if(e.getX()<0||e.getY()<0||e.getX()>=getWidth()||e.getY()>=getHeight())cancelHold();
                    break;
                case MotionEvent.ACTION_UP:
                    if(down&&e.getEventTime()-began>=HOLD)advance.run();
                    cancelHold();break;
                default:cancelHold();
            }
            return true;
        }
        @Override public boolean onKeyDown(int key,KeyEvent e){
            if(key!=KeyEvent.KEYCODE_ENTER&&key!=KeyEvent.KEYCODE_DPAD_CENTER)return super.onKeyDown(key,e);
            if(e.getRepeatCount()==0)beginHold(e.getEventTime());return true;
        }
        @Override public boolean onKeyUp(int key,KeyEvent e){
            if(key!=KeyEvent.KEYCODE_ENTER&&key!=KeyEvent.KEYCODE_DPAD_CENTER)return super.onKeyUp(key,e);
            cancelHold();return true;
        }
        @Override protected void onDetachedFromWindow(){cancelHold();super.onDetachedFromWindow();}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);if(fill<=0)return;
            float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)*.90f;
            c.drawArc(x-r,y-r,x+r,y+r,-90,360*fill,false,ring);
        }
    }
    private void update(){
        long n=(s.remaining()+999)/1000;previous=n;
        main.setValue(String.format(Locale.US,"%02d:%02d",n/3600,n/60%60));
        seconds.setValue(String.format(Locale.US,"%02d",n%60));
        String endLabel=android.text.format.DateFormat.getTimeFormat(this).format(new Date(s.end()));
        if(!endLabel.contentEquals(ends.getText()))ends.setText(endLabel);
        String roundName=s.routine()?s.p.getString("routineName"+s.p.getInt("session_bag",0),"Routine "+(s.p.getInt("session_bag",0)+1)):s.round()+" / "+s.rounds();
        if(!roundName.contentEquals(round.getText()))round.setText(roundName);
        if(progress!=null){
            progress.fraction=Math.max(0,Math.min(1,1f-s.remaining()/(float)Math.max(1,s.end()-s.start())));
            String pct=(int)(progress.fraction*100)+"%";
            if(!pct.contentEquals(percent.getText()))percent.setText(pct);
            progress.invalidate();
        }
        updatePomodoro();
        String label=sounds[mode()];
        if(!label.contentEquals(sound.getText()))sound.setText(label);
        extensions.invalidate();
        audio.volume(Math.min(1,n/12f));
    }
    private final Runnable tick=new Runnable(){public void run(){
        s.advance();
        if(!s.active()||s.resting()||!FocusService.enabled(LockActivity.this)){
            ScheduleReceiver.refresh(LockActivity.this);finish();return;
        }
        if(previous!=(s.remaining()+999)/1000)update();else updatePomodoro();
        h.postDelayed(this,220);
    }};
    private final Runnable idle=()->{if(hasWindowFocus())dim(true);};
    private void dim(boolean value){
        h.removeCallbacks(idle);
        if(!value&&s.p.getBoolean("auto_dim",true))h.postDelayed(idle,4500);
        if(dimmed==value)return;
        dimmed=value;
        for(View v:hide){
            v.setImportantForAccessibility(value?View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS:View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
            v.animate().cancel();
        }
        if(fade!=null)fade.cancel();
        float from=darkness;GradientDrawable bg=(GradientDrawable)top.getBackground(),box=(GradientDrawable)sec.getBackground();
        fade=Motion.run(top,value?580:260,t->{
            darkness=from+((value?1:0)-from)*t;
            for(View v:hide){v.setAlpha(1-darkness);v.setTranslationY(dp(6)*darkness);}
            int fill=Motion.mix(PANEL,Color.BLACK,darkness);
            int edge=Motion.mix(PANEL,0xff332e29,darkness);
            sec.setTranslationX((top.getWidth()-sec.getWidth())*.5f*darkness);
            int stroke=Math.round(dp(1)*darkness);
            bg.setColor(Motion.mix(CLOCK,Color.BLACK,darkness));bg.setStroke(stroke,edge);
            box.setColor(fill);box.setStroke(stroke,edge);
            main.accent=Motion.mix(0xffff7138,0xff6c6660,darkness);
            int digits=Motion.mix(WHITE,0xff6c6660,darkness);
            main.setInk(digits);seconds.setInk(digits);
        },null);
    }
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);if(!focused&&plus!=null)plus.cancelHold();h.removeCallbacks(idle);
        if(focused&&s!=null&&!dimmed&&s.p.getBoolean("auto_dim",true))h.postDelayed(idle,4500);
    }
    @Override public void finish(){
        super.finish();
        overridePendingTransition(Motion.enabled(this)?R.anim.pea_return:0,Motion.enabled(this)?R.anim.pea_fade_out:0);
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            h.removeCallbacks(idle);consuming=dimmed;if(consuming)dim(false);
        }
        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
            h.removeCallbacks(idle);
            if(!dimmed&&s.p.getBoolean("auto_dim",true))h.postDelayed(idle,4500);
        }
        if(consuming)return true;
        return super.dispatchTouchEvent(e);
    }
    @Override protected void onResume(){
        super.onResume();visible=true;dim(false);h.removeCallbacks(tick);h.post(tick);
        if(s.active()&&!s.resting()&&FocusService.enabled(this)){audio.start(mode());update();}
    }
    @Override protected void onPause(){visible=false;FocusService.onBlockPaused();if(plus!=null)plus.cancelHold();audio.stop();h.removeCallbacksAndMessages(null);super.onPause();}
    @Override public void onBackPressed(){
        if(s.active()&&!s.resting()&&s.full()&&FocusService.enabled(this))dim(false);
        else super.onBackPressed();
    }
}
