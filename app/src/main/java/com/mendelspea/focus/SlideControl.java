package com.mendelspea.focus;
import android.content.Context;
import android.graphics.*;
import android.view.*;

final class SlideControl extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int track,handle,ink,symbol;
    private final String label;
    private final Runnable action;
    private final Paint caption=new Paint(Paint.ANTI_ALIAS_FLAG);
    private float travel,down;
    private boolean dragging,committed;
    private android.animation.ValueAnimator glide;
    private void settle(boolean success){
        float origin=travel;committed=success;
        glide=Motion.run(this,success?140:300,t->{
            travel=origin+((success?1:0)-origin)*t;invalidate();
        },()->{
            if(success)post(()->{
                if(isAttachedToWindow())performClick();
                travel=0;committed=false;invalidate();
            });
        });
    }
    @Override protected void onDetachedFromWindow(){
        if(glide!=null)glide.cancel();travel=0;committed=false;super.onDetachedFromWindow();
    }
    SlideControl(Context c,int track,int handle,int ink,int symbol,String label,Runnable action){
        super(c);this.track=track;this.handle=handle;this.ink=ink;this.symbol=symbol;
        this.label=label;this.action=action;
        caption.setTextAlign(Paint.Align.CENTER);
        caption.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        caption.setLetterSpacing(.08f);
        setContentDescription(label);setClickable(true);setFocusable(true);
    }
    private float size(){return Math.min(getWidth()*.18f,getHeight()*.80f);}
    private float range(){return Math.max(1,getWidth()-size()-getHeight()*.2f);}
    @Override protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight(),margin=h*.1f;
        float x=margin+travel*range(),s=size();
        paint.setColor(track);c.drawRoundRect(0,0,w,h,h*.33f,h*.33f,paint);
        if(travel>0){
            paint.setColor(handle);paint.setAlpha(Math.round(34*travel));
            c.drawRoundRect(0,0,x+s,h,h*.33f,h*.33f,paint);
        }
        float center=(w+s+margin)/2;
        caption.setColor(ink);caption.setTextSize(h*.224f);
        float max=w-s-4*margin;
        if(caption.measureText(label)>max)caption.setTextSize(caption.getTextSize()*max/caption.measureText(label));
        caption.setAlpha(Math.round(255*(1-travel)));
        c.drawText(label,center,h*.475f,caption);
        caption.setTextSize(h*.178f);caption.setAlpha(Math.round(182*(1-travel)));
        c.drawText("NO EARLY EXIT",center,h*.752f,caption);
        paint.setColor(Motion.mix(handle,0xffff6226,travel*travel));
        c.drawRoundRect(x,margin,x+s,h-margin,h*.18f,h*.18f,paint);
        Art.draw(c,paint,Art.PLAY,symbol,x+s/2,h/2,h*.37f);
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        float x=e.getX();
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                if(committed||x>size()+getHeight()*.22f)return false;
                if(glide!=null)glide.cancel();
                dragging=true;down=x;getParent().requestDisallowInterceptTouchEvent(true);return true;
            case MotionEvent.ACTION_MOVE:
                if(!dragging)return false;
                travel=Math.max(0,Math.min(1,(x-down)/range()));invalidate();return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                boolean done=dragging && e.getActionMasked()==MotionEvent.ACTION_UP && (x-down)>=range()*.84f;
                dragging=false;
                getParent().requestDisallowInterceptTouchEvent(false);
                settle(done);
                return true;
        }
        return true;
    }
    @Override public boolean performClick(){super.performClick();action.run();return true;}
}
