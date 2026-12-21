package com.mendelspea.focus;
import android.content.Context;
import android.graphics.*;
import android.view.*;

final class SlideControl extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int track,handle,ink,symbol;
    private final String label;
    private final boolean reverse;
    private final Runnable action;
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
    SlideControl(Context c,int track,int handle,int ink,int symbol,String label,boolean reverse,Runnable action){
        super(c);this.track=track;this.handle=handle;this.ink=ink;this.symbol=symbol;
        this.label=label;this.reverse=reverse;this.action=action;
        setContentDescription(label);setClickable(true);setFocusable(true);
    }
    private float size(){return Math.min(getWidth()*.18f,getHeight()*1.06f);}
    private float range(){return Math.max(1,getWidth()-size()-getHeight()*.2f);}
    @Override protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight(),margin=h*.1f;
        float x=margin+(reverse?1-travel:travel)*range(),s=size();
        paint.setColor(track);c.drawRoundRect(0,0,w,h,h*.33f,h*.33f,paint);
        if(travel>0){
            paint.setColor(handle);paint.setAlpha(Math.round(34*travel));
            c.drawRoundRect(reverse?x:0,0,reverse?w:x+s,h,h*.33f,h*.33f,paint);
        }
        paint.setColor(ink);paint.setAlpha(Math.round(206*(1-travel)));
        paint.setTextAlign(Paint.Align.CENTER);paint.setLetterSpacing(.085f);
        paint.setTextSize(Math.min(w*.022f,h*.18f));
        c.drawText(label,w*(reverse?.38f:.62f),h*.56f,paint);
        paint.setColor(Motion.mix(handle,0xffff6226,travel*travel));
        c.drawRoundRect(x,margin,x+s,h-margin,h*.18f,h*.18f,paint);
        Art.draw(c,paint,reverse?Art.CHUTE:Art.PLAY,symbol,x+s/2,h/2,h*(reverse?.34f:.24f));
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        float x=reverse?getWidth()-e.getX():e.getX();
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
