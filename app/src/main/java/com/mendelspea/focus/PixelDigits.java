package com.mendelspea.focus;
import android.content.Context;
import android.graphics.*;
import android.view.View;
final class PixelDigits extends View{
 private static final String[] PATTERNS={"111101101101111","010110010010111","111001111100111","111001111001111","101101111001001","111100111001111","111100111101111","111001001001001","111101111101111","111101111001111"};
 private final Paint p=new Paint(3);private final int ink;private String value="00:00";
 PixelDigits(Context c,int color){super(c);ink=color;}
 void setValue(String v){value=v;setContentDescription(v);invalidate();}
 protected void onDraw(Canvas c){super.onDraw(c);int n=0;for(char a:value.toCharArray())n+=(a==':'||a==' ')?2:4;n=Math.max(1,n-1);float u=Math.min(getWidth()*.92f/n,getHeight()*.76f/5),x=(getWidth()-n*u)/2,y=(getHeight()-5*u)/2;for(char a:value.toCharArray()){if(a==':'){p.setColor(ink);p.setAlpha(150);c.drawRect(x,y+u,x+u,y+2*u,p);c.drawRect(x,y+3*u,x+u,y+4*u,p);p.setAlpha(255);x+=2*u;}else if(a==' ')x+=2*u;else{if(a>='0'&&a<='9'){p.setColor(ink);String bits=PATTERNS[a-'0'];for(int j=0;j<15;j++)if(bits.charAt(j)=='1')c.drawRect(x+j%3*u,y+j/3*u,x+(j%3+1)*u+.25f,y+(j/3+1)*u+.25f,p);}x+=4*u;}}}
}
