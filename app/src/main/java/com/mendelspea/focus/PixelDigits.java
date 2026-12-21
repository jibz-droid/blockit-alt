package com.mendelspea.focus;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/** A 3 by 5 display. Glyphs share a grid, including the narrower numeral one. */
final class PixelDigits extends View {
    private static final String[] GLYPHS={
        "111101101101111","010110010010111","111001111100111","111001111001111",
        "101101111001001","111100111001111","111100111101111","111001001001001",
        "111101111101111","111101111001111"};
    private final Paint paint=new Paint();
    private final Paint label=new Paint(Paint.ANTI_ALIAS_FLAG);
    private int ink;
    private String value="",last="";
    private float change=1;
    private android.animation.ValueAnimator movement;
    boolean seconds,hero;
    int accent=0xffff7138;
    PixelDigits(Context c,int color){
        super(c);ink=color;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        label.setTextAlign(Paint.Align.CENTER);
        label.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        label.setLetterSpacing(.14f);
    }
    void setInk(int color){ink=color;invalidate();}
    void setValue(String next){
        if(next.equals(value))return;
        boolean smooth=value.length()==next.length()&&isAttachedToWindow()&&Motion.enabled(getContext());
        if(movement!=null)movement.cancel();
        last=value;value=next;
        if(!seconds)setContentDescription(next);
        if(!smooth){change=1;invalidate();return;}
        // Keep each numeral whole while it changes, even during fast scrubbing.
        change=0;movement=Motion.run(this,seconds?185:220,t->{change=t;invalidate();},null);
    }
    @Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo node){
        super.onInitializeAccessibilityNodeInfo(node);
        if(seconds)node.setContentDescription(value+" seconds");
    }
    @Override protected void onDetachedFromWindow(){
        if(movement!=null)movement.end();super.onDetachedFromWindow();
    }
    private void perimeter(Canvas c,float w,float h){
        float pad=Math.min(w,h)*.062f;
        int sec=Integer.parseInt(value);
        float length=2*(w+h-4*pad),across=w-2*pad,down=h-2*pad;
        for(int i=0;i<60;i++){
            float d=(length*i/60+across/2)%length;
            float x=pad+(d<across?d:d<across+down?across:d<2*across+down?2*across+down-d:0);
            float y=pad+(d<across?0:d<across+down?d-across:d<2*across+down?down:length-d);
            boolean hand=i==(60-sec)%60;
            float r=Math.min(w,h)*(hand?.011f:i%5==0?.007f:.005f);
            paint.setColor(hand?0xffff763e:i<60-sec?0xff413e3b:0xff837e78);
            c.drawRect(x-r,y-r,x+r,y+r,paint);
        }
    }
    @Override protected void onDraw(Canvas c){
        if(value.isEmpty())return;
        int units=-1;
        for(int i=0;i<value.length();i++)units+=value.charAt(i)==':'?2:4;
        float w=getWidth(),h=getHeight();
        float u=Math.min(w*(seconds?.62f:.87f)/units,h*(seconds?.51f:hero?.615f:.77f)/5);
        float x=(w-units*u)/2;
        float size=Math.min(Math.min(w*(seconds?.077f:.035f),h*.10f),Motion.dp(getContext(),16));
        float space=(hero||seconds)?Math.min(.14f*h,1.0f*size):0;
        float y=(h-u*5-space-(hero||seconds?size:0))/2;
        if(seconds)perimeter(c,w,h);
        if(hero||seconds){
            label.setTextSize(size);label.setColor(ink);label.setAlpha(178);
            float baseline=y+5*u+space+size*.83f;
            if(seconds)c.drawText("SECONDS",w/2,baseline,label);
            else{
                c.drawText("HOURS",x+3.5f*u,baseline,label);
                c.drawText("MINUTES",x+13.5f*u,baseline,label);
            }
        }
        for(int pos=0;pos<value.length();pos++){
            char ch=value.charAt(pos);
            paint.setColor(ink);
            if(ch==':'){
                if(hero)paint.setColor(accent);
                else paint.setAlpha(166);
                for(int r=1;r<5;r+=2)c.drawRect(x,y+r*u,x+u,y+(r+1)*u,paint);
                x+=2*u;
            }else{
                boolean changed=change<1&&pos<last.length()&&last.charAt(pos)!=ch;
                float top=y;
                if(changed){
                    paint.setAlpha(Math.round(176+79*change));
                    top+=(1-change)*u*.34f;
                }
                String glyph=GLYPHS[ch-'0'];
                for(int j=0;j<15;j++)if(glyph.charAt(j)=='1'){
                    float l=x+(j%3)*u,t=top+(j/3)*u;
                    c.drawRect(Math.round(l),Math.round(t),Math.round(l+u),Math.round(t+u),paint);
                }
                x+=4*u;
            }
        }
    }
}
