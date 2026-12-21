package com.mendelspea.focus;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Small geometric symbols drawn in a 24 unit viewport. */
final class Art extends View {
    static final int CLOCK=0,BAG=1,GRID=2,STATS=3,USER=4,CHUTE=5,UP=6,DOWN=7,
            LEFT=8,RIGHT=9,TOMATO=10,BRAND=11,DIM=12,PHONE=13,TOWER=14,PLAY=15;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int id;private int color;
    void tint(int value){if(color!=value){color=value;invalidate();}}
    float scale=.52f;
    Art(Context c,int id,int color,String description){
        super(c);this.id=id;this.color=color;setContentDescription(description);
    }
    @Override protected void onDraw(Canvas c){
        if(id==BRAND){brand(c);return;}
        draw(c,paint,id,color,getWidth()/2f,getHeight()/2f,Math.min(getWidth(),getHeight())*scale);
    }
    private void brand(Canvas c){
        String[] letters={"00000/11111/10101/10101","000/111/110/111","000/111/101/101",
            "001/111/101/111","000/111/110/111","1/1/1/1","1/1/0/0","000/011/010/110",
            "00/00/00/00","111/101/111/100","000/111/110/111","000/111/011/111"};
        int n=-1;
        for(String letter:letters)n+=letter.indexOf('/')+1;
        float unit=Math.min(getWidth()*.86f/n,getHeight()*.29f/4);
        float x=(getWidth()-n*unit)/2,y=(getHeight()-4*unit)/2;
        paint.setColor(color);paint.setAntiAlias(false);
        for(String letter:letters){
            String[] rows=letter.split("/");
            int width=rows[0].length();
            for(int j=0;j<4;j++)for(int k=0;k<width;k++)if(rows[j].charAt(k)=='1')
                c.drawRect(x+k*unit,y+j*unit,x+(k+1)*unit,y+(j+1)*unit,paint);
            x+=(width+1)*unit;
        }
    }
    static void draw(Canvas c,Paint p,int id,int color,float x,float y,float size){
        c.save();c.translate(x,y);c.scale(size/24f,size/24f);c.translate(-12,-12);
        p.setColor(color);p.setStyle(Paint.Style.FILL);
        Path path=new Path();
        switch(id){
            case CLOCK:
                c.drawCircle(12,13,9,p);c.drawRect(9,1,15,4,p);break;
            case BAG:
                c.drawRect(1,7,6,21,p);c.drawRect(8,4,16,21,p);c.drawRect(9,2,15,3,p);c.drawRect(18,7,23,21,p);break;
            case GRID:
                for(int i=0;i<4;i++)c.drawRect(4+i%2*9,4+i/2*9,11+i%2*9,11+i/2*9,p);break;
            case STATS:case TOWER:
                for(int i=0;i<3;i++)c.drawRect(4+i*6,id==TOWER?5:new int[]{11,5,14}[i],8+i*6,20,p);break;
            case USER:
                c.drawCircle(12,12,11,p);p.setColor(0xffeeeeec);c.drawCircle(12,8,3.5f,p);c.drawOval(5.5f,13,18.5f,20,p);break;
            case CHUTE:
                c.drawArc(2,2,22,21,180,180,true,p);
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.15f);
                for(float f:new float[]{3,9,15,21})c.drawLine(f,11,12,22,p);
                break;
            case UP:case DOWN:case LEFT:case RIGHT:
                c.rotate(id==UP?0:id==DOWN?180:id==LEFT?-90:90,12,12);
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.9f);
                path.moveTo(4,16);path.lineTo(12,8);path.lineTo(20,16);c.drawPath(path,p);break;
            case TOMATO:
                c.drawOval(3,7,21,21,p);c.drawRect(11,2,13,8,p);c.drawOval(6,4,12,7,p);break;
            case DIM:
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);c.drawCircle(12,12,6,p);
                for(int i=0;i<8;i++){c.drawLine(12,1,12,3,p);c.rotate(45,12,12);}break;
            case PHONE:
                path.moveTo(3,3);path.lineTo(8,2);path.lineTo(10,8);path.lineTo(7,10);
                path.quadTo(9,15,14,17);path.lineTo(16,14);path.lineTo(22,16);path.lineTo(21,21);
                path.quadTo(6,22,2,5);path.close();c.drawPath(path,p);break;
            case PLAY:
                path.moveTo(6,3);path.lineTo(21,12);path.lineTo(6,21);path.close();c.drawPath(path,p);break;
        }
        p.setStyle(Paint.Style.FILL);c.restore();
    }
}
