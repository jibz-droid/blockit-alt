package com.mendelspea.focus;

import android.animation.*;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.widget.*;

final class Motion {
    static final PathInterpolator EASE = new PathInterpolator(.20f,.76f,.16f,1f);
    static final PathInterpolator IN = new PathInterpolator(.38f,0,.78f,.28f);
    interface Frame { void apply(float fraction); }
    static boolean enabled(Context c) {
        return ValueAnimator.areAnimatorsEnabled()
            && !c.getSharedPreferences("pea_state",0).getBoolean("reduce_motion",false);
    }
    static int dp(Context c,float n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
    private static final ArgbEvaluator COLORS=new ArgbEvaluator();
    static int mix(int a,int b,float t){return (Integer)COLORS.evaluate(t,a,b);}
    static GradientDrawable fill(Context c,int color,int radius){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(c,radius));return g;
    }
    static ValueAnimator run(View owner,long duration,Frame frame,Runnable end){
        if(!enabled(owner.getContext())||!owner.isAttachedToWindow()){
            frame.apply(1);if(end!=null)end.run();return null;
        }
        ValueAnimator a=ValueAnimator.ofFloat(0,1);a.setDuration(duration);a.setInterpolator(EASE);
        a.addUpdateListener(anim->frame.apply((float)anim.getAnimatedValue()));
        if(end!=null)a.addListener(new AnimatorListenerAdapter(){
            boolean cancelled;
            public void onAnimationCancel(Animator a){cancelled=true;}
            public void onAnimationEnd(Animator a){if(!cancelled)end.run();}
        });
        a.start();return a;
    }
    static void press(View v){
        v.setOnTouchListener((view,event)->{
            int m=event.getActionMasked();
            if(m==MotionEvent.ACTION_DOWN||m==MotionEvent.ACTION_UP||m==MotionEvent.ACTION_CANCEL){
                boolean down=m==MotionEvent.ACTION_DOWN;
                float factor=down?.958f:1;
                view.animate().scaleX(factor).scaleY(factor).setInterpolator(EASE)
                    .setDuration(enabled(view.getContext())?(down?92:208):0).start();
            }
            return false;
        });
    }
    static void exchange(FrameLayout host,View next,int direction,boolean liveContent){
        View old=host.getChildCount()==0?null:host.getChildAt(host.getChildCount()-1);
        boolean animate=old!=null&&host.isLaidOut()&&enabled(host.getContext());
        if(!animate){
            for(int i=0;i<host.getChildCount();i++)host.getChildAt(i).animate().cancel();
            host.removeAllViews();
        }else{
            // Leave a half-finished slide in place. Its own completion removes
            // the page behind it, so rapid tab taps never snap it to the center.
            while(host.getChildCount()>2){
                View stale=host.getChildAt(0);stale.animate().cancel();host.removeView(stale);
            }
            old.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            if(host.getChildCount()==1)old.setLayerType(View.LAYER_TYPE_HARDWARE,null);
        }
        host.addView(next,new FrameLayout.LayoutParams(-1,-1));
        if(!animate)return;
        if(direction==0)next.setAlpha(.4f);
        else next.setTranslationX(direction*host.getWidth());
        ViewPropertyAnimator move=next.animate().translationX(0).alpha(1).setInterpolator(EASE)
            .setDuration(direction==0?165:310).withEndAction(()->host.removeView(old));
        // Drawing a bag or graph must not re-render a full offscreen texture
        // for every frame of the smaller animation inside the page.
        if(!liveContent)move.withLayer();
        move.start();
    }
    /** A single moving selection under the controls, including interrupted gestures. */
    static final class Rail extends LinearLayout {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final int indicator,on,off;
        float position;
        int index;
        ValueAnimator animator;
        Rail(Context c,int start,int bg,int active,int on,int off){
            super(c);this.index=start;this.position=start;indicator=active;this.on=on;this.off=off;
            int pad=dp(c,5);setPadding(pad,pad,pad,pad);setOrientation(HORIZONTAL);
            setBackground(fill(c,bg,36));setWillNotDraw(false);setClipChildren(false);
        }
        void item(View child,Runnable action){
            int n=getChildCount();addView(child,new LinearLayout.LayoutParams(0,-1,1));
            child.setOnClickListener(v->{
                if(getContext().getSharedPreferences("pea_state",0).getBoolean("haptic",true))
                    v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                action.run();
            });
            press(child);paintItems();
        }
        void select(int n){
            if(index==n)return;
            if(animator!=null)animator.cancel();
            index=n;float start=position;
            animator=run(this,280,t->{position=start+(n-start)*t;paintItems();invalidate();},null);
        }
        void paintItems(){
            for(int i=0;i<getChildCount();i++){
                float active=Math.max(0,1-Math.abs(position-i));
                int color=mix(off,on,active);View v=getChildAt(i);
                if(v instanceof Art)((Art)v).tint(color);
                if(v instanceof TextView)((TextView)v).setTextColor(color);
                v.setSelected(i==index);
            }
        }
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);int count=getChildCount();if(count==0)return;
            float w=(getWidth()-getPaddingLeft()-getPaddingRight())/(float)count;
            float x=getPaddingLeft()+position*w;
            float stretch=w*.07f*(float)Math.abs(Math.sin(Math.PI*position));
            p.setColor(indicator);
            canvas.drawRoundRect(x-stretch,getPaddingTop(),x+w+stretch,getHeight()-getPaddingBottom(),getHeight()/2f,getHeight()/2f,p);
        }
        protected void onDetachedFromWindow(){if(animator!=null)animator.cancel();super.onDetachedFromWindow();}
    }
    /** Animated control used for app switches and vertical weekday sliders. */
    static final class Toggle extends View {
        final int track,accent,knob;final boolean vertical;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean checked;float t;ValueAnimator animator;
        Toggle(Context c,boolean on,int track,int accent,int knob,boolean vertical){
            super(c);this.track=track;this.accent=accent;this.knob=knob;this.vertical=vertical;
            checked=on;t=on?1:0;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        void set(boolean on){
            if(animator!=null)animator.cancel();float from=t;checked=on;
            animator=run(this,220,f->{t=from+((on?1:0)-from)*f;invalidate();},null);
        }
        @Override protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight(),pad=dp(getContext(),vertical?4:3),r=vertical?dp(getContext(),12):h/2;
            paint.setColor(vertical?track:mix(track,accent,t));c.drawRoundRect(0,0,w,h,r,r,paint);
            if(vertical){
                float top=pad+(.5f*h-pad)*(1-t);
                paint.setColor(mix(knob,accent,t));c.drawRoundRect(pad,top,w-pad,top+.5f*h-pad,r*.64f,r*.64f,paint);
            }else{
                paint.setColor(knob);c.drawCircle(r+(w-h)*t,r,r-pad,paint);
            }
        }
    }
}
