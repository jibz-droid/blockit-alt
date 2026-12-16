package com.mendelspea.focus;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Dedicated active-session UI. No device-admin privileges or lock-task mode. */
public final class LockActivity extends Activity {
    static boolean visible;
    private static final int BG=0xff000000,PANEL=0xff1d1d1b,WHITE=0xfffafafa,MUTED=0xff92918d;
    private final Handler h=new Handler(Looper.getMainLooper());
    private State s;
    private Digits main,seconds;
    private TextView ends,extra,round,ambienceLabel;
    private final Ambience ambience=new Ambience();
    private boolean exiting;
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private TextView text(String value,int size,int color){TextView t=new TextView(this);t.setText(value);t.setTextColor(color);t.setTextSize(size);t.setGravity(Gravity.CENTER);t.setIncludeFontPadding(false);return t;}
    private LinearLayout tile(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setGravity(Gravity.CENTER);l.setPadding(dp(10),dp(10),dp(10),dp(10));l.setBackground(shape(PANEL,20));return l;}
    private void gap(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(l.getOrientation()==LinearLayout.VERTICAL?1:dp(n),l.getOrientation()==LinearLayout.VERTICAL?dp(n):1));}
    private void rowTile(LinearLayout row,View v,float weight){row.addView(v,new LinearLayout.LayoutParams(0,-1,weight));}
    private void weighted(LinearLayout root,View v,float weight){root.addView(v,new LinearLayout.LayoutParams(-1,0,weight));}
    @Override public void onCreate(Bundle b){super.onCreate(b);s=new State(this);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);build();}
    private void build(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(BG);root.setPadding(dp(10),dp(10),dp(10),dp(10));
        if(Build.VERSION.SDK_INT>=30)root.setOnApplyWindowInsetsListener((v,in)->{Insets i=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(dp(10)+i.left,dp(10)+i.top,dp(10)+i.right,dp(10)+i.bottom);return in;});
        TextView brand=text("MENDEL'S PEA",20,WHITE);brand.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);weighted(root,brand,.65f);gap(root,8);
        LinearLayout top=tile();main=new Digits();top.addView(main,new LinearLayout.LayoutParams(-1,-1));weighted(root,top,2.5f);gap(root,12);
        LinearLayout middle=new LinearLayout(this);middle.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout sec=tile();seconds=new Digits(true);sec.addView(seconds,new LinearLayout.LayoutParams(-1,0,1));sec.addView(text("S E C",12,MUTED));rowTile(middle,sec,1.45f);gap(middle,5);
        LinearLayout plus=tile();TextView plusTitle=text("+15",30,WHITE);plusTitle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);plus.addView(plusTitle);gap(plus,5);plus.addView(text("min",13,MUTED));gap(plus,8);extra=text("□ □ □ □",14,MUTED);plus.addView(extra);plus.setContentDescription("Add fifteen minutes");plus.setOnClickListener(v->{if(s.extend())ScheduleReceiver.refresh(this);update();});rowTile(middle,plus,1f);weighted(root,middle,2.7f);gap(root,5);
        LinearLayout bottom=new LinearLayout(this);bottom.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout end=tile();end.addView(text("E N D S",10,MUTED));gap(end,10);ends=text("--:--",20,WHITE);end.addView(ends);rowTile(bottom,end,1f);gap(bottom,5);
        LinearLayout cycle=tile();cycle.addView(text("R O U N D",10,MUTED));gap(cycle,10);round=text("1",24,WHITE);cycle.addView(round);rowTile(bottom,cycle,1f);gap(bottom,5);
        LinearLayout apps=tile();apps.addView(text("••••",18,MUTED));gap(apps,6);ambienceLabel=text("S I L E N T",13,WHITE);apps.addView(ambienceLabel);apps.addView(text("TAP TO CHANGE",9,MUTED));apps.setOnClickListener(v->chooseAmbience());rowTile(bottom,apps,1.45f);weighted(root,bottom,1.75f);gap(root,10);
        LinearLayout exit=tile();exit.setOrientation(LinearLayout.HORIZONTAL);TextView label=text("SLIDE TO EXIT",12,WHITE);exit.addView(label,new LinearLayout.LayoutParams(0,-1,1));SeekBar slider=new SeekBar(this);slider.setMax(100);slider.setProgress(100);slider.setContentDescription("Slide left to open exit confirmation");exit.addView(slider,new LinearLayout.LayoutParams(dp(88),-1));slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean user){}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){if(b.getProgress()<=15)confirmExit();b.setProgress(100);}});weighted(root,exit,.8f);gap(root,8);
        TextView emergency=text("Emergency exit",13,WHITE);emergency.setBackground(shape(PANEL,24));emergency.setOnClickListener(v->confirmExit());weighted(root,emergency,.48f);gap(root,6);
        addDock(root);
        setContentView(root);root.requestApplyInsets();update();
    }
    private void chooseAmbience(){
        String[] names={"Silent","Rain","Brown noise","Fan"};
        int current=s.p.getInt("ambience",0);
        new AlertDialog.Builder(this).setTitle("Focus ambience").setSingleChoiceItems(names,current,(dialog,which)->{s.p.edit().putInt("ambience",which).apply();ambience.start(which);update();dialog.dismiss();}).setNegativeButton("Close",null).show();
    }
    private void addDock(LinearLayout root){
        LinearLayout dock=new LinearLayout(this);dock.setGravity(Gravity.CENTER);dock.setOrientation(LinearLayout.HORIZONTAL);
        TextView all=text("APPS",12,WHITE);all.setBackground(shape(PANEL,24));all.setOnClickListener(v->allowedApps());dock.addView(all,new LinearLayout.LayoutParams(dp(58),dp(48)));
        Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);Set<String> selected=s.apps(),seen=new HashSet<>();int count=0;
        if(s.full())for(ResolveInfo r:getPackageManager().queryIntentActivities(query,0)){
            String pkg=r.activityInfo.packageName;if(pkg.equals(getPackageName())||!selected.contains(pkg)||!seen.add(pkg))continue;
            Intent launch=getPackageManager().getLaunchIntentForPackage(pkg);if(launch==null)continue;
            ImageView icon=new ImageView(this);icon.setImageDrawable(r.loadIcon(getPackageManager()));icon.setPadding(dp(8),dp(8),dp(8),dp(8));icon.setContentDescription(r.loadLabel(getPackageManager()));icon.setOnClickListener(v->{try{startActivity(launch);}catch(RuntimeException ignored){}});dock.addView(icon,new LinearLayout.LayoutParams(dp(48),dp(48)));if(++count>=3)break;
        }
        TextView call=text("CALL",12,WHITE);call.setBackground(shape(PANEL,24));call.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_DIAL));}catch(RuntimeException ignored){}});dock.addView(call,new LinearLayout.LayoutParams(dp(58),dp(48)));weighted(root,dock,.75f);
    }
    private void allowedApps(){
        List<String> names=new ArrayList<>();List<Intent> intents=new ArrayList<>();
        Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);Set<String> selected=s.apps(),seen=new HashSet<>();
        for(ResolveInfo r:getPackageManager().queryIntentActivities(query,0)){String pkg=r.activityInfo.packageName;if(pkg.equals(getPackageName())||!seen.add(pkg))continue;if(s.full()?!selected.contains(pkg):selected.contains(pkg))continue;Intent launch=getPackageManager().getLaunchIntentForPackage(pkg);if(launch!=null){names.add(r.loadLabel(getPackageManager()).toString());intents.add(launch);}}
        new AlertDialog.Builder(this).setTitle("Available apps").setItems(names.toArray(new String[0]),(d,n)->{try{startActivity(intents.get(n));}catch(RuntimeException ignored){}}).setNeutralButton("Close",null).show();
    }
    private void confirmExit(){
        if(exiting)return;exiting=true;
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle("End focus session?").setMessage("You can always end the session if needed. Recorded focus time will be kept.").setNegativeButton("Continue focus",null);
        EditText input=new EditText(this);input.setSingleLine(true);input.setHint("Type END");
        if(s.strict())builder.setView(input);
        AlertDialog d=builder.setPositiveButton("End session",null).create();
        d.setOnDismissListener(x->exiting=false);d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(s.strict()&&!input.getText().toString().trim().equals("END")){input.setError("Type END to confirm");return;}
            d.dismiss();s.stop();ScheduleReceiver.refresh(this);finish();
        });
    }
    private void update(){long n=(s.remaining()+999)/1000;main.set(String.format(Locale.US,"%02d:%02d",n/3600,(n/60)%60));seconds.set(String.format(Locale.US,"%02d",n%60));ends.setText(new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date(s.end())));round.setText(s.round()+" / "+s.rounds());int used=s.p.getInt("extensions",0);StringBuilder x=new StringBuilder();for(int i=0;i<4;i++)x.append(i<used?"■ ":"□ ");extra.setText(x.toString().trim());String[] sounds={"S I L E N T","R A I N","B R O W N","F A N"};ambienceLabel.setText(sounds[Math.max(0,Math.min(3,s.p.getInt("ambience",0)))]);}
    private final Runnable tick=new Runnable(){public void run(){s.advance();if(!s.active()||s.resting()||!FocusService.enabled(LockActivity.this)){finish();return;}update();h.postDelayed(this,250);}};
    @Override protected void onResume(){super.onResume();visible=true;h.removeCallbacks(tick);h.post(tick);if(s.active()&&!s.resting()&&FocusService.enabled(this))ambience.start(s.p.getInt("ambience",0));}
    @Override protected void onPause(){visible=false;ambience.stop();h.removeCallbacks(tick);super.onPause();}
    @Override public void onBackPressed(){if(s.active()&&!s.resting()&&s.full()&&FocusService.enabled(this)){confirmExit();}else super.onBackPressed();}
    /** Original geometric numerals drawn from a 3x5 grid. */
    private final class Digits extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private String value="00";
        private final String[] patterns={"111101101101111","010110010010111","111001111100111","111001111001111","101101111001001","111100111001111","111100111101111","111001001001001","111101111101111","111101111001111"};
        private final boolean perimeter; Digits(){this(false);} Digits(boolean perimeter){super(LockActivity.this);this.perimeter=perimeter;}
        void set(String v){value=v;setContentDescription(v);invalidate();}
        @Override protected void onDraw(Canvas c){super.onDraw(c);if(perimeter){int sec=0;try{sec=Integer.parseInt(value);}catch(NumberFormatException ignored){}float pad=dp(5),w=getWidth()-2*pad,hh=getHeight()-2*pad;for(int j=0;j<60;j++){float t=j/15f,xx,yy;if(t<1){xx=pad+t*w;yy=pad;}else if(t<2){xx=pad+w;yy=pad+(t-1)*hh;}else if(t<3){xx=pad+(3-t)*w;yy=pad+hh;}else{xx=pad;yy=pad+(4-t)*hh;}p.setColor(j==sec?0xffe89465:j<sec?0xff646461:0xff30302e);c.drawRect(xx-dp(1),yy-dp(1),xx+dp(1),yy+dp(1),p);}}int units=0;for(char a:value.toCharArray())units+=(a==':'?2:4);units--;float u=Math.min(getWidth()*.90f/Math.max(1,units),getHeight()*.72f/5f);float x=(getWidth()-units*u)/2f,y=(getHeight()-5*u)/2f;for(char a:value.toCharArray()){if(a==':'){p.setColor(0xffaaaaa8);c.drawRect(x,y+u,x+u,y+2*u,p);c.drawRect(x,y+3*u,x+u,y+4*u,p);x+=2*u;continue;}if(a>='0'&&a<='9'){p.setColor(WHITE);String bits=patterns[a-'0'];for(int j=0;j<15;j++)if(bits.charAt(j)=='1')c.drawRect(x+(j%3)*u,y+(j/3)*u,x+(j%3+1)*u+.3f,y+(j/3+1)*u+.3f,p);}x+=4*u;}}
    }
}
