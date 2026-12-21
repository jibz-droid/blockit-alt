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
    private static final int PANEL=0xff1e1c1b,WHITE=0xfffafafa,MUTED=0xff87807b;
    private final Handler h=new Handler(Looper.getMainLooper());
    private final Ambience audio=new Ambience();
    private final List<View> hide=new ArrayList<>();
    private final String[] sounds={"Silent","Rain","Brown","Fan","Waves","White noise","City"};
    private State s;
    private TextView ends,sound,round,pomoTime,pomoMode,pomoButton;
    private HoldTile plus;
    private Progress progress;
    private LinearLayout top,sec;
    private PixelDigits main,seconds;
    private Lamps extensions,levels;
    private boolean dimmed,consuming;
    private float darkness;
    private android.animation.ValueAnimator fade;
    private long previous=-1;

    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    private TextView text(String value,int size,int color){
        TextView t=new TextView(this);t.setText(value);t.setTextColor(color);t.setTextSize(size);
        t.setGravity(Gravity.CENTER);t.setIncludeFontPadding(false);t.setMaxLines(1);
        t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        t.setAutoSizeTextTypeUniformWithConfiguration(Math.min(8,size),size,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        return t;
    }
    private LinearLayout tile(){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);l.setBackground(shape(PANEL,17));return l;
    }
    private void weight(LinearLayout parent,View child,float w){
        boolean vert=parent.getOrientation()==LinearLayout.VERTICAL;
        parent.addView(child,new LinearLayout.LayoutParams(vert?-1:0,vert?0:-1,w));
    }
    private void gap(LinearLayout parent,float n){weight(parent,new View(this),n);}
    private void tap(View v,Runnable action){
        Motion.press(v);v.setOnClickListener(a->{if(s.p.getBoolean("haptic",true))a.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);action.run();});
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);s=new State(this);
        getWindow().setStatusBarColor(Color.BLACK);getWindow().setNavigationBarColor(Color.BLACK);
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        if(s.p.getBoolean("awake",false))getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        build();
    }
    private void build(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);int pad=dp(8);root.setPadding(pad,0,pad,0);
        if(Build.VERSION.SDK_INT>=30)root.setOnApplyWindowInsetsListener((v,in)->{
            Insets i=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(pad+i.left,i.top,pad+i.right,i.bottom);return in;
        });
        Art brand=new Art(this,Art.BRAND,WHITE,"Mendel's Pea");hide.add(brand);
        weight(root,brand,35);
        top=tile();main=new PixelDigits(this,WHITE);weight(top,main,1);weight(root,top,110);gap(root,11);
        LinearLayout middle=new LinearLayout(this);
        sec=tile();seconds=new PixelDigits(this,WHITE);seconds.seconds=true;weight(sec,seconds,1);
        weight(middle,sec,152);gap(middle,3);
        plus=new HoldTile();plus.setId(R.id.extend_block);gap(plus,52);weight(plus,text("+15",29,WHITE),24);
        weight(plus,text("HOLD  2s",11,0xffc4bcb7),17);gap(plus,3);extensions=new Lamps(false);
        weight(plus,extensions,10);gap(plus,46);plus.setContentDescription("Hold to add fifteen minutes");
        hide.add(plus);weight(middle,plus,105);weight(root,middle,152);gap(root,3);
        LinearLayout bottom=new LinearLayout(this);hide.add(bottom);
        LinearLayout end=tile();gap(end,20);weight(end,text("E N D S",9,MUTED),13);
        ends=text("",17,WHITE);weight(end,ends,21);gap(end,20);weight(bottom,end,74);gap(bottom,3);
        LinearLayout info=tile();gap(info,20);weight(info,text(s.routine()?"ROUTINE":"ROUND",10,MUTED),13);
        round=text("",17,WHITE);weight(info,round,21);gap(info,20);weight(bottom,info,74);gap(bottom,3);
        LinearLayout ambience=tile();gap(ambience,21);weight(ambience,text("▪ ▪ ▪ ▪",10,MUTED),12);
        sound=text("RAIN",11,0xffaaa39e);sound.setLetterSpacing(.17f);
        weight(ambience,sound,16);gap(ambience,15);levels=new Lamps(true);
        ambience.setContentDescription("Focus sounds");weight(ambience,levels,5);gap(ambience,5);tap(ambience,this::chooseSound);
        weight(bottom,ambience,106);weight(root,bottom,71);gap(root,6);
        LinearLayout strip=new LinearLayout(this);strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setBackground(shape(PANEL,16));strip.setPadding(dp(12),0,dp(12),0);
        if(s.routine()){
            LinearLayout caption=new LinearLayout(this);caption.setOrientation(LinearLayout.VERTICAL);
            caption.setGravity(Gravity.CENTER_VERTICAL);
            pomoMode=text("",11,0xffff8956);pomoMode.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            pomoTime=text("",23,WHITE);pomoTime.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            caption.addView(pomoMode);caption.addView(pomoTime);weight(strip,caption,1);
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
            pomoButton=text("Pause",14,WHITE);pomoButton.setId(R.id.pomo_toggle);pomoButton.setBackground(shape(0xff373330,26));
            tap(pomoButton,()->control(State.Action.PLAY_PAUSE));
            TextView next=text("Skip",14,WHITE);next.setId(R.id.pomo_next);next.setBackground(shape(0xff373330,26));tap(next,()->control(State.Action.NEXT));
            strip.addView(pomoButton,new LinearLayout.LayoutParams(dp(79),dp(42)));
            strip.addView(new View(this),dp(6),1);strip.addView(next,new LinearLayout.LayoutParams(dp(60),dp(42)));
        }else{
            TextView caption=text("FOCUS",10,0xffd8d1cc);caption.setLetterSpacing(.15f);
            strip.addView(caption);strip.addView(new View(this),dp(14),1);
            progress=new Progress();weight(strip,progress,1);
        }
        hide.add(strip);weight(root,strip,s.routine()?54:32);gap(root,10);
        addDock(root);gap(root,7);
        setContentView(root);root.requestApplyInsets();update();
        if(Motion.enabled(this)&&(getIntent().getFlags()&Intent.FLAG_ACTIVITY_NO_ANIMATION)==0){
            int i=0;
            for(View v:new View[]{top,middle,bottom,strip,root.getChildAt(root.getChildCount()-2)}){
                v.setAlpha(.15f);v.setTranslationY(dp(12));
                v.animate().alpha(1).translationY(0).setStartDelay(i++*34L).setDuration(355).setInterpolator(Motion.EASE).start();
            }
        }
    }
    private final class Lamps extends View {
        final boolean audio;final Paint paint=new Paint();
        Lamps(boolean audio){super(LockActivity.this);this.audio=audio;}
        protected void onDraw(Canvas c){
            int mode=mode();int used=s.p.getInt("extensions",0);
            float size=Math.min(getHeight()*.85f,getWidth()*(audio?.032f:.093f));
            for(int i=0;i<4;i++){
                float x=getWidth()/2f+(i-1.5f)*size*1.4f;
                boolean lit=audio?(mode==1?i==0:mode>=4?i==mode-3:mode!=0&&i==mode-1):i<used;
                paint.setColor(lit?WHITE:0xff3e3935);
                c.drawRect(x-size/2,(getHeight()-size)/2,x+size/2,(getHeight()+size)/2,paint);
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
    private void addDock(LinearLayout root){
        LinearLayout dock=new LinearLayout(this);dock.setGravity(Gravity.CENTER);
        Art dim=new Art(this,Art.DIM,MUTED,"Dim display");
        dim.setBackground(shape(PANEL,40));tap(dim,()->dim(true));
        dock.addView(dim,new LinearLayout.LayoutParams(dp(45),-1));
        LinearLayout icons=new LinearLayout(this);icons.setGravity(Gravity.CENTER);
        icons.setBackground(shape(0xff2d2926,50));icons.setPadding(dp(4),0,dp(4),0);
        LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-2,-1);
        ip.setMargins(dp(8),0,dp(8),0);dock.addView(icons,ip);
        if(s.full())for(String pkg:s.apps()){
            if(icons.getChildCount()>=3)break;
            Intent launch=getPackageManager().getLaunchIntentForPackage(pkg);
            if(launch==null||pkg.equals(getPackageName()))continue;
            try{
                ImageView icon=new ImageView(this);icon.setImageDrawable(getPackageManager().getApplicationIcon(pkg));
                icon.setContentDescription(getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)));
                icon.setPadding(dp(9),dp(8),dp(9),dp(8));tap(icon,()->launch(launch));
                icon.setOnLongClickListener(v->{available();return true;});
                icons.addView(icon,new LinearLayout.LayoutParams(dp(41),-1));
            }catch(PackageManager.NameNotFoundException ignored){}
        }
        if(icons.getChildCount()==0||!s.full()||s.apps().size()>3){
            Art more=new Art(this,Art.GRID,WHITE,"Available apps");tap(more,this::available);
            icons.addView(more,new LinearLayout.LayoutParams(dp(37),-1));
        }
        Art call=new Art(this,Art.PHONE,WHITE,"Open phone");call.scale=.41f;
        call.setBackground(shape(0xff302725,45));tap(call,()->launch(new Intent(Intent.ACTION_DIAL)));
        dock.addView(call,new LinearLayout.LayoutParams(dp(45),-1));hide.add(dock);weight(root,dock,35);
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
        final Paint paint=new Paint(1);
        Progress(){super(LockActivity.this);}
        @Override protected void onDraw(Canvas c){
            float w=getWidth(),y=getHeight()/2f,r=dp(2);
            float f=Math.max(0,Math.min(1,1f-s.remaining()/(float)Math.max(1,s.end()-s.start())));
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
            setBackground(shape(PANEL,17));setWillNotDraw(false);setFocusable(true);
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
            float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)*.85f;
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
        if(progress!=null)progress.invalidate();
        updatePomodoro();
        String label=sounds[mode()].toUpperCase(Locale.US);
        if(!label.contentEquals(sound.getText()))sound.setText(label);
        extensions.invalidate();levels.invalidate();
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
            bg.setColor(fill);bg.setStroke(dp(1),edge);box.setColor(fill);box.setStroke(dp(1),edge);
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
