package com.mendelspea.focus;
import android.content.Context;
import android.graphics.*;
import android.view.*;
final class SlideControl extends View{
 private final Paint p=new Paint(3);private final int track,handle,ink,symbol;private final String label;private final boolean reverse;private final Runnable action;private float progress;private boolean dragging;
 SlideControl(Context c,int track,int handle,int ink,int symbol,String label,boolean reverse,Runnable action){super(c);this.track=track;this.handle=handle;this.ink=ink;this.symbol=symbol;this.label=label;this.reverse=reverse;this.action=action;progress=reverse?1:0;setContentDescription(label);setClickable(true);setFocusable(true);}
 private float dp(float n){return n*getResources().getDisplayMetrics().density;}
 protected void onDraw(Canvas c){float w=getWidth(),h=getHeight();p.setColor(track);c.drawRoundRect(0,0,w,h,dp(15),dp(15),p);float size=Math.min(w*.24f,h*1.35f),left=dp(5)+progress*Math.max(0,w-size-dp(10));p.setColor(ink);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(dp(11));c.drawText(label,w*.5f,h*.55f,p);p.setColor(handle);c.drawRoundRect(left,dp(5),left+size,h-dp(5),dp(10),dp(10),p);p.setColor(symbol);p.setTextSize(dp(20));c.drawText(reverse?"‹":"▶",left+size/2,h*.64f,p);}
 public boolean onTouchEvent(MotionEvent e){float x=e.getX(),w=getWidth();if(e.getAction()==MotionEvent.ACTION_DOWN){dragging=true;return true;}if(e.getAction()==MotionEvent.ACTION_MOVE&&dragging){progress=Math.max(0,Math.min(1,x/Math.max(1,w)));invalidate();return true;}if(e.getAction()==MotionEvent.ACTION_UP){boolean complete=reverse?progress<.16f:progress>.84f;dragging=false;progress=reverse?1:0;invalidate();if(complete)performClick();return true;}if(e.getAction()==MotionEvent.ACTION_CANCEL){dragging=false;progress=reverse?1:0;invalidate();return true;}return true;}
 public boolean performClick(){super.performClick();action.run();return true;}
}
