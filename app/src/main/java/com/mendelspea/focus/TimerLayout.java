package com.mendelspea.focus;

import android.app.Activity;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.os.Build;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;

/** The dashboard and an active block share physical edges, rows and type sizes.
 * The timer and controls absorb surplus height. Buttons stay thumb-sized. */
final class TimerLayout {
    final Activity host;
    final int gutter, gap, radius, barHeight, dockHeight, dockWidth, headerHeight;
    private final float scale, textScale;
    TimerLayout(Activity host){
        this.host=host;
        android.content.res.Configuration cfg=host.getResources().getConfiguration();
        int w=cfg.screenWidthDp,h=cfg.screenHeightDp;
        scale=Math.max(.86f,Math.min(1.21f,Math.min(w/390f,h/708f)));
        textScale=Math.max(.98f,Math.min(1.28f,cfg.fontScale));
        gutter=unit(12);gap=unit(8);radius=unit(19);
        headerHeight=Math.max(54,unit(65));barHeight=Math.max(58,unit(64));
        dockHeight=Math.max(58,unit(62));dockWidth=Math.min(w-gutter*2,unit(274));
    }
    int unit(float n){return Math.round(n*scale);}
    int px(float n){return Motion.dp(host,n);}
    int spx(float n){return px(n*scale*textScale);}
    void fixed(LinearLayout parent,View v,int width,int height){
        parent.addView(v,new LinearLayout.LayoutParams(width>0?px(width):width,height>0?px(height):height));
    }
    void flex(LinearLayout parent,View v,int part){
        boolean vertical=parent.getOrientation()==LinearLayout.VERTICAL;
        parent.addView(v,new LinearLayout.LayoutParams(vertical?-1:0,vertical?0:-1,part));
    }
    void space(LinearLayout parent){
        if(parent.getOrientation()==LinearLayout.HORIZONTAL)fixed(parent,new Space(host),gap,1);
        else fixed(parent,new Space(host),1,gap);
    }
    LinearLayout wrap(int color,View header,View body,View dock){
        LinearLayout page=new LinearLayout(host);page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER_HORIZONTAL);page.setBackgroundColor(color);
        int pad=px(gutter),bottom=px(unit(10));
        page.setPadding(pad,0,pad,bottom);
        if(Build.VERSION.SDK_INT>=30)page.setOnApplyWindowInsetsListener((view,insets)->{
            Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            view.setPadding(pad+i.left,i.top,pad+i.right,bottom+i.bottom);return insets;
        });
        fixed(page,header,-1,headerHeight);
        flex(page,body,1);
        fixed(page,new Space(host),1,unit(14));
        fixed(page,dock,dockWidth,dockHeight);
        return page;
    }
    void clockAndBody(LinearLayout screen,View clock,View body){
        flex(screen,clock,30);space(screen);flex(screen,body,70);
    }
    // Constrain long times, localized labels and routine names to their own cell.
    TextView type(String value,int max,int color,boolean label){
        TextView v=new TextView(host);v.setTextColor(color);v.setGravity(Gravity.CENTER);
        v.setMaxLines(1);v.setIncludeFontPadding(false);
        v.setEllipsize(android.text.TextUtils.TruncateAt.END);
        v.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        v.setLetterSpacing(label?.105f:-.022f);
        v.setFontFeatureSettings("tnum");
        v.setAutoSizeTextTypeUniformWithConfiguration(px(label?10:12),Math.max(px(13),spx(max)),1,TypedValue.COMPLEX_UNIT_PX);
        v.setText(value);
        return v;
    }
}
