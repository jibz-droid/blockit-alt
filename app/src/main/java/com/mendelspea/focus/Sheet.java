package com.mendelspea.focus;

import android.app.*;
import android.animation.ValueAnimator;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.function.*;

/** A bottom sheet shared by the dashboard and the active timer. */
final class Sheet extends Dialog {
    final Activity a;
    boolean dark;
    private final String title;
    int paper,ink,sub,card,line,accent,soft,track;
    final FrameLayout stage,container;
    LinearLayout panel,body,head;
    ScrollView scroll;
    final View veil;
    private LinearLayout group;
    private boolean closing;
    private float down,travel;
    private ValueAnimator transition;
    private final int maxHeight;
    private Runnable after;
    Sheet(Activity activity,boolean night,String title){
        super(activity,R.style.PeaSheet);
        a=activity;this.title=title;
        Window w=getWindow();w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.setWindowAnimations(0);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
        if(Build.VERSION.SDK_INT>=29){w.setNavigationBarContrastEnforced(false);w.setStatusBarContrastEnforced(false);}
        if(Build.VERSION.SDK_INT>=30)w.setDecorFitsSystemWindows(false);
        stage=new FrameLayout(a);
        veil=new View(a){public boolean hasOverlappingRendering(){return false;}};veil.setBackgroundColor(0x82080706);stage.addView(veil,-1,-1);
        veil.setOnClickListener(v->dismiss());
        maxHeight=(int)(a.getResources().getDisplayMetrics().heightPixels*.92f);
        container=new FrameLayout(a){
            @Override protected void onMeasure(int ws,int hs){
                super.onMeasure(MeasureSpec.makeMeasureSpec(Math.min(dp(520),MeasureSpec.getSize(ws)),MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(Math.min(maxHeight,MeasureSpec.getSize(hs)),MeasureSpec.AT_MOST));
            }
        };
        stage.addView(container,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER_HORIZONTAL|Gravity.BOTTOM));
        buildPanel(night,dp(18));
        setContentView(stage);
    }
    private void buildPanel(boolean night,int bottom){
        dark=night;
        paper=night?0xff1b1b1a:0xfff2f2ef;card=night?0xff292928:0xffffffff;
        ink=night?0xfff8f7f3:0xff242522;sub=night?0xffb8b6af:0xff686964;
        line=night?0xff3c3c39:0xffe9e9e6;accent=night?0xffff8656:0xffb93c09;
        soft=night?0xff442b20:0xffffeee5;track=night?0xff51514d:0xffd9dbd6;
        group=null;
        panel=vertical();panel.setPadding(dp(17),0,dp(17),bottom);panel.setClickable(true);
        GradientDrawable base=fill(paper,0);float r=dp(30);
        base.setCornerRadii(new float[]{r,r,r,r,0,0,0,0});panel.setBackground(base);
        container.addView(panel,new FrameLayout.LayoutParams(-1,-2));
        if(Build.VERSION.SDK_INT>=30)stage.setOnApplyWindowInsetsListener((v,insets)->{
            Insets b=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            stage.setPadding(b.left,b.top,b.right,0);
            panel.setPadding(dp(17),0,dp(17),dp(18)+b.bottom);
            return insets;
        });
        FrameLayout grip=new FrameLayout(a);
        View bar=new View(a);bar.setBackground(fill(track,3));
        grip.addView(bar,new FrameLayout.LayoutParams(dp(40),dp(4),Gravity.CENTER));add(panel,grip,23);
        grip.setOnTouchListener(this::pull);
        head=horizontal();head.setPadding(dp(3),0,0,dp(9));
        TextView heading=text(title,24,ink);heading.setTypeface(Typeface.create("sans-serif-medium",0));
        heading.setLetterSpacing(-.034f);heading.setMaxLines(2);
        head.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        ImageView close=icon(R.drawable.line_close,ink,19);close.setBackground(fill(card,24));
        close.setContentDescription("Close");button(close,this::dismiss);
        head.addView(close,new LinearLayout.LayoutParams(dp(40),dp(40)));head.setOnTouchListener(this::pull);
        add(panel,head,59);
        scroll=new ScrollView(a);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        body=vertical();scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        panel.addView(scroll,new LinearLayout.LayoutParams(-1,-2,1));
    }
    // Keep one window and one scrim throughout a palette change. A second
    // tap finishes the previous blend before we start the next one.
    private ValueAnimator paletteBlend;
    void retheme(boolean night,Runnable bind){
        if(closing||night==dark)return;
        if(paletteBlend!=null&&paletteBlend.isStarted())paletteBlend.end();
        if(transition!=null&&transition.isStarted())transition.end();
        LinearLayout previous=panel;
        previous.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        int offset=scroll.getScrollY();
        buildPanel(night,previous.getPaddingBottom());
        bind.run();
        ScrollView newScroll=scroll;
        if(offset>0)newScroll.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
            public void onLayoutChange(View v,int l,int t,int r,int b,int x,int y,int z,int q){
                v.removeOnLayoutChangeListener(this);newScroll.scrollTo(0,offset);
            }
        });
        LinearLayout incoming=panel;
        incoming.setAlpha(0);
        paletteBlend=Motion.run(incoming,230,incoming::setAlpha,()->container.removeView(previous));
    }
    int dp(float n){return Motion.dp(a,n);}
    GradientDrawable fill(int color,int radius){return Motion.fill(a,color,radius);}
    LinearLayout vertical(){LinearLayout v=new LinearLayout(a);v.setOrientation(LinearLayout.VERTICAL);return v;}
    LinearLayout horizontal(){LinearLayout v=new LinearLayout(a);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
    void add(LinearLayout l,View child,int height){l.addView(child,new LinearLayout.LayoutParams(-1,height>0?dp(height):height));}
    void gap(LinearLayout l,int height){add(l,new View(a),height);}
    TextView text(String t,int size,int color){
        TextView v=new TextView(a);v.setText(t);v.setTextColor(color);v.setTextSize(size);v.setIncludeFontPadding(false);
        v.setGravity(Gravity.CENTER_VERTICAL);v.setLetterSpacing(-.01f);return v;
    }
    ImageView icon(int id,int color,int size){
        ImageView v=new ImageView(a);v.setImageResource(id);v.setColorFilter(color);v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        v.setAdjustViewBounds(true);v.setMaxHeight(dp(size));v.setMaxWidth(dp(size));v.setPadding(dp(7),dp(7),dp(7),dp(7));return v;
    }
    void button(View v,Runnable click){
        Motion.press(v);v.setOnClickListener(it->{
            if(closing)return;
            if(a.getSharedPreferences("pea_state",0).getBoolean("haptic",true))it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            click.run();
        });
    }
    void section(String label){
        TextView t=text(label.toUpperCase(java.util.Locale.US),11,sub);t.setLetterSpacing(.115f);
        t.setTypeface(Typeface.create("sans-serif-medium",0));t.setPadding(dp(6),dp(17),0,dp(9));add(body,t,-2);
        group=null;
    }
    void note(String value){
        TextView n=text(value,14,sub);n.setPadding(dp(5),dp(6),dp(5),dp(13));n.setLineSpacing(dp(2),1);
        add(body,n,-2);group=null;
    }
    void groupRow(View row){
        if(group==null){
            group=vertical();group.setBackground(fill(card,21));group.setClipToOutline(true);add(body,group,-2);
        }else{
            View sep=new View(a);sep.setBackgroundColor(line);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,Math.max(1,dp(.6f)));lp.leftMargin=dp(60);group.addView(sep,lp);
        }
        add(group,row,-2);
    }
    LinearLayout row(int icon,String caption,String detail,View control,int width,int height){
        LinearLayout row=horizontal();row.setPadding(dp(13),dp(11),dp(14),dp(11));row.setMinimumHeight(dp(59));
        ImageView symbol=icon(icon,ink,19);symbol.setBackground(fill(paper,12));
        row.addView(symbol,new LinearLayout.LayoutParams(dp(34),dp(34)));
        LinearLayout titles=vertical();titles.setPadding(dp(12),0,dp(8),0);
        TextView title=text(caption,15,ink);title.setTypeface(Typeface.create("sans-serif-medium",0));add(titles,title,-2);
        if(detail!=null&&!detail.isEmpty()){TextView hint=text(detail,12,sub);hint.setPadding(0,dp(4),0,0);add(titles,hint,-2);}
        row.addView(titles,new LinearLayout.LayoutParams(0,-2,1));
        if(control!=null)row.addView(control,new LinearLayout.LayoutParams(dp(width),dp(height)));
        groupRow(row);return row;
    }
    LinearLayout link(int icon,String label,String detail,Runnable action){
        ImageView chevron=icon(R.drawable.line_next,sub,17);chevron.setPadding(0,0,0,0);
        LinearLayout item=row(icon,label,detail,chevron,18,18);button(item,action);return item;
    }
    void choice(int id,String label,String detail,boolean selected,Runnable action){
        ImageView mark=icon(R.drawable.line_check,accent,20);mark.setPadding(0,0,0,0);
        mark.setVisibility(selected?View.VISIBLE:View.INVISIBLE);
        LinearLayout item=row(id,label,detail,mark,22,22);
        item.setSelected(selected);button(item,action);
    }
    void toggle(int icon,String title,String subtext,boolean checked,Predicate<Boolean> apply){
        Motion.Toggle toggle=new Motion.Toggle(a,checked,track,0xffef5921,Color.WHITE,false);
        LinearLayout row=row(icon,title,subtext,toggle,45,27);
        row.setContentDescription(title);row.setSelected(checked);
        row.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View v,android.view.accessibility.AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(v,info);info.setClassName("android.widget.Switch");
                info.setCheckable(true);info.setChecked(toggle.checked);
            }
        });
        button(row,()->{
            boolean next=!toggle.checked;
            if(apply.test(next)){toggle.set(next);row.setSelected(next);}
        });
    }
    EditText input(String label,String value,boolean numeric){
        EditText e=new EditText(a);e.setTextSize(numeric?22:17);e.setTextColor(ink);e.setHintTextColor(sub);
        e.setHint(label);e.setContentDescription(label);e.setText(value);e.setSingleLine(true);
        if(numeric)e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setPadding(dp(15),dp(8),dp(15),dp(8));e.setBackground(fill(card,15));
        e.setSelectAllOnFocus(true);return e;
    }
    EditText field(String label,String value,boolean numeric){
        if(!label.isEmpty())section(label);
        EditText e=input(label,value,numeric);add(body,e,56);return e;
    }
    TextView pill(String label,boolean emphasis,Runnable action){
        TextView b=text(label,15,emphasis?paper:ink);b.setGravity(Gravity.CENTER);
        b.setTypeface(Typeface.create("sans-serif-medium",0));b.setBackground(fill(emphasis?ink:card,28));button(b,action);return b;
    }
    TextView primary(String label,Runnable action){
        gap(panel,15);TextView b=pill(label,true,action);add(panel,b,54);return b;
    }
    void actions(String back,Runnable onBack,String next,Runnable onNext){
        gap(panel,15);LinearLayout buttons=horizontal();add(panel,buttons,53);
        buttons.addView(pill(back,false,onBack),new LinearLayout.LayoutParams(0,-1,1));
        buttons.addView(new View(a),dp(9),1);
        buttons.addView(pill(next,true,onNext),new LinearLayout.LayoutParams(0,-1,1.1f));
    }
    void tabs(String[] names,int selected,IntConsumer change){
        Motion.Rail rail=new Motion.Rail(a,selected,dark?line:0xffe6e6e2,card,ink,sub);
        for(int i=0;i<names.length;i++){
            int n=i;TextView t=text(names[i],13,ink);t.setGravity(Gravity.CENTER);t.setTypeface(Typeface.create("sans-serif-medium",0));
            rail.item(t,()->{
                if(rail.index==n)return;
                int direction=Integer.compare(n,rail.index);rail.select(n);body.removeAllViews();group=null;scroll.scrollTo(0,0);
                change.accept(n);
                if(Motion.enabled(a)){
                    body.animate().cancel();body.setAlpha(.55f);body.setTranslationX(dp(18)*direction);
                    body.animate().alpha(1).translationX(0).setInterpolator(Motion.EASE).setDuration(218).withLayer().start();
                }
            });
        }
        panel.addView(rail,2,new LinearLayout.LayoutParams(-1,dp(48)));
        change.accept(selected);
    }
    private boolean pull(View v,MotionEvent e){
        if(closing)return true;
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                if(transition!=null)transition.cancel();
                down=e.getRawY()-panel.getTranslationY();travel=0;break;
            case MotionEvent.ACTION_MOVE:
                travel=Math.max(0,e.getRawY()-down);panel.setTranslationY(travel);
                veil.setAlpha(Math.max(0,1-travel/Math.max(1,panel.getHeight())));break;
            case MotionEvent.ACTION_UP:
                if(travel>Math.min(dp(100),panel.getHeight()*.28f)){dismiss();break;}
            case MotionEvent.ACTION_CANCEL:animateTo(false);break;
        }
        return true;
    }
    private void animateTo(boolean out){
        if(transition!=null)transition.cancel();
        float start=panel.getTranslationY(),alpha=veil.getAlpha();
        float target=out?panel.getHeight():0;
        if(Motion.enabled(a))panel.setLayerType(View.LAYER_TYPE_HARDWARE,null);
        transition=Motion.run(panel,out?200:320,t->{
            panel.setTranslationY(start+(target-start)*t);
            veil.setAlpha(alpha+((out?0:1)-alpha)*t);
        },()->{panel.setLayerType(View.LAYER_TYPE_NONE,null);if(out)finishClose();});
        if(transition!=null&&out)transition.setInterpolator(Motion.IN);
    }
    @Override public void show(){
        if(a.isFinishing()||a.isDestroyed())return;
        if(a instanceof FullScreenActivity){
            FullScreenActivity owner=(FullScreenActivity)a;
            if(owner.windowed())return;
            owner.sheet=this;
        }
        super.show();getWindow().setLayout(-1,-1);
        if(Motion.enabled(a)){
            veil.setAlpha(0);panel.setAlpha(0);
            panel.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
                public void onLayoutChange(View v,int l,int t,int r,int b,int x,int y,int z,int q){
                    if(b==t)return;v.removeOnLayoutChangeListener(this);
                    if(closing)return;
                    panel.setAlpha(1);panel.setTranslationY(b-t);animateTo(false);
                }
            });
        }
        stage.requestApplyInsets();
    }
    void then(Runnable action){if(!closing){after=action;dismiss();}}
    @Override public void dismiss(){
        if(closing)return;
        closing=true;
        if(paletteBlend!=null&&paletteBlend.isStarted())paletteBlend.end();
        if(!isShowing()||a.isFinishing()||a.isDestroyed()||!panel.isLaidOut()){finishClose();return;}
        InputMethodManager im=a.getSystemService(InputMethodManager.class);
        if(im!=null)im.hideSoftInputFromWindow(panel.getWindowToken(),0);
        animateTo(true);
    }
    private void finishClose(){
        if(a instanceof FullScreenActivity&&((FullScreenActivity)a).sheet==this)((FullScreenActivity)a).sheet=null;
        super.dismiss();
        if(after!=null&&!a.isFinishing()&&!a.isDestroyed()){Runnable task=after;after=null;task.run();}
    }
}
