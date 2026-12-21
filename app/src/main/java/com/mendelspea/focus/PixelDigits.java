package com.mendelspea.focus;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.os.SystemClock;

final class PixelDigits extends View {
    private static final String[] GLYPHS={
        "111101101101111","001001001001001","111001111100111","111001111001111",
        "101101111001001","111100111001111","111100111101111","111001001001001",
        "111101111101111","111101111001111"};
    final Paint paint=new Paint();
    private int ink;
    private String value="",previous="";
    private long changed;
    boolean seconds;
    PixelDigits(Context c,int color){super(c);ink=color;}
    void setInk(int color){ink=color;invalidate();}
    void setValue(String next){
        if(next.equals(value))return;
        previous=value;value=next;changed=SystemClock.uptimeMillis();
        setContentDescription(next+(seconds?" seconds":""));invalidate();
    }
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
                paint.setColor(i==60-sec?0xffff7443:i<60-sec?0xff302e2c:0xff65625f);
                c.drawRect(px-side,py-side,px+side,py+side,paint);
            }
            paint.setTextSize(Math.min(w,h)*.049f);
            paint.setTextAlign(Paint.Align.CENTER);paint.setAntiAlias(true);paint.setColor(0xff88827c);
            c.drawText("S E C",w/2,y+u*6.1f,paint);paint.setAntiAlias(false);
        }
        long elapsed=SystemClock.uptimeMillis()-changed;
        boolean morph=previous.length()==value.length()&&elapsed<175;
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
                    boolean on=lit(value,pos,j);
                    float inset=0;
                    if(morph && on!=lit(previous,pos,j)){
                        float t=Math.max(0,Math.min(1,(elapsed-(j*17+pos*19)%65)/108f));
                        inset=u*.5f*(on?1-t:t);
                    }else if(!on)continue;
                    float l=x+(j%3)*u,t=y+(j/3)*u;
                    if(inset==0)c.drawRect(Math.round(l),Math.round(t),Math.round(l+u),Math.round(t+u),paint);
                    else c.drawRect(l+inset,t+inset,l+u-inset,t+u-inset,paint);
                }
                x+=4*u;
            }
        }
        if(morph)postInvalidateOnAnimation();
    }
}
