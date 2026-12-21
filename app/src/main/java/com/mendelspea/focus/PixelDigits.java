package com.mendelspea.focus;
import android.content.Context;
import android.graphics.*;
import android.view.View;


final class PixelDigits extends View {
    private static final String[] GLYPHS={
        "111101101101111","001001001001001","111001111100111","111001111001111",
        "101101111001001","111100111001111","111100111101111","111001001001001",
        "111101111101111","111101111001111"};
    final Paint paint=new Paint();
    private int ink;
    private String value="";
    private float[] levels=new float[0];
    private android.animation.ValueAnimator movement;
    boolean seconds;
    PixelDigits(Context c,int color){super(c);ink=color;}
    void setInk(int color){ink=color;invalidate();}
    void setValue(String next){
        if(next.equals(value))return;
        boolean smooth=value.length()==next.length()&&isAttachedToWindow()&&Motion.enabled(getContext());
        if(movement!=null)movement.cancel();
        value=next;if(!seconds)setContentDescription(next);
        float[] old=levels,goal=new float[next.length()*15];
        for(int i=0;i<goal.length;i++)goal[i]=lit(next,i/15,i%15)?1:0;
        if(!smooth){levels=goal;invalidate();return;}
        levels=old.clone();
        movement=Motion.run(this,seconds?235:265,t->{
            for(int i=0;i<levels.length;i++){
                float delay=((i/15)*.035f+(i%15)/3*.043f);
                float f=Math.min(1,Math.max(0,(t-delay)/(1-delay)));
                levels[i]=old[i]+(goal[i]-old[i])*f;
            }
            invalidate();
        },null);
    }
    @Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo node){
        super.onInitializeAccessibilityNodeInfo(node);
        if(seconds)node.setContentDescription(value+" seconds");
    }
    protected void onDetachedFromWindow(){if(movement!=null)movement.end();super.onDetachedFromWindow();}
    private boolean lit(String text,int pos,int j){
        if(pos>=text.length())return false;
        char ch=text.charAt(pos);
        return ch>='0'&&ch<='9'&&GLYPHS[ch-'0'].charAt(j)=='1';
    }
    @Override protected void onDraw(Canvas c){
        int units=-1;
        for(char ch:value.toCharArray())units+=ch==':'||ch==' '?2:4;
        if(units<1)return;
        float w=getWidth(),h=getHeight();
        float u=Math.min(w*(seconds?.41f:.865f)/units,h*(seconds?.37f:.74f)/5);
        float x=(w-units*u)/2,y=(h-u*5)/2-(seconds?h*.043f:0);
        if(seconds){
            int sec=Integer.parseInt(value);
            float pad=Math.min(w,h)*.046f,side=Math.min(w,h)*.006f;
            for(int i=0;i<60;i++){
                float a=(i+7.5f)%60/15f;
                float px=pad+(w-2*pad)*(a<1?a:a<2?1:a<3?3-a:0);
                float py=pad+(h-2*pad)*(a<1?0:a<2?a-1:a<3?1:4-a);
                paint.setColor(i==(60-sec)%60?0xffff7443:i<60-sec?0xff302e2c:0xff65625f);
                c.drawRect(px-side,py-side,px+side,py+side,paint);
            }
            paint.setTextSize(Math.min(w,h)*.049f);
            paint.setTextAlign(Paint.Align.CENTER);paint.setAntiAlias(true);paint.setColor(0xff88827c);
            c.drawText("S E C",w/2,y+u*6.1f,paint);paint.setAntiAlias(false);
        }
        for(int pos=0;pos<value.length();pos++){
            char ch=value.charAt(pos);
            paint.setColor(ink);
            if(ch==':'){
                paint.setAlpha(176);
                for(int r=1;r<5;r+=2)c.drawRect(x,y+r*u,x+u,y+(r+1)*u,paint);
                x+=2*u;
            }else if(ch==' ')x+=2*u;
            else{
                for(int j=0;j<15;j++){
                    float level=levels[pos*15+j];if(level<=.001f)continue;
                    float inset=u*.5f*(1-level);
                    float l=x+(j%3)*u,t=y+(j/3)*u;
                    if(inset==0)c.drawRect(Math.round(l),Math.round(t),Math.round(l+u),Math.round(t+u),paint);
                    else c.drawRect(l+inset,t+inset,l+u-inset,t+u-inset,paint);
                }
                x+=4*u;
            }
        }

    }
}
