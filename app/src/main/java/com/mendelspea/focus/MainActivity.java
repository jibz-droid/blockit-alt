package com.mendelspea.focus;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.*;

public final class MainActivity extends Activity {
    private static final int BG=0xff000000,PANEL=0xff1d1d1b,TEXT=0xfffafafa,MUTED=0xff92918d,SILVER=0xffe9e9e7,GREEN=0xffb8c8ae;
    private final Handler h=new Handler(Looper.getMainLooper());
    private State s; private LinearLayout root; private TextView timer,status; private Dial dial;
    private boolean shownActive,shownRest,shownEnabled; private int shownRound;
    private String tab="Focus"; private int work=25,rest=5,cycles=1;
    @Override public void onCreate(Bundle b){super.onCreate(b);s=new State(this);work=s.p.getInt("pref_work",25);rest=s.p.getInt("pref_rest",5);cycles=s.p.getInt("pref_cycles",1);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);render();}
    @Override public void onResume(){super.onResume();ScheduleReceiver.refresh(this);render();h.removeCallbacks(tick);h.post(tick);}
    @Override public void onPause(){h.removeCallbacks(tick);super.onPause();}
    private final Runnable tick=new Runnable(){public void run(){s.advance();if(shownActive!=s.active()||shownRest!=s.resting()||shownRound!=s.round()||shownEnabled!=FocusService.enabled(MainActivity.this)){ScheduleReceiver.refresh(MainActivity.this);render();}else if(timer!=null&&tab.equals("Focus")){timer.setText(s.active()?State.clock(s.remaining()):State.clock(work*State.MIN));if(dial!=null)dial.invalidate();}h.postDelayed(this,1000);}};
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    private TextView txt(String t,int size,int color){TextView v=new TextView(this);v.setText(t);v.setTextColor(color);v.setTextSize(size);v.setIncludeFontPadding(false);return v;}
    private TextView title(String t,int size){TextView v=txt(t,size,TEXT);v.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return v;}
    private void space(LinearLayout parent,int n){View v=new View(this);parent.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
    private void label(LinearLayout parent,String t){TextView v=txt(t,12,MUTED);v.setTypeface(Typeface.MONOSPACE);parent.addView(v);space(parent,10);}
    private LinearLayout panel(){LinearLayout p=new LinearLayout(this);p.setOrientation(LinearLayout.VERTICAL);p.setPadding(dp(18),dp(18),dp(18),dp(18));p.setBackground(shape(PANEL,20));root.addView(p,new LinearLayout.LayoutParams(-1,-2));space(root,12);return p;}
    private TextView button(LinearLayout parent,String text,boolean primary,Runnable action){TextView b=txt(text,15,primary?BG:TEXT);b.setGravity(Gravity.CENTER);b.setTypeface(Typeface.create("sans-serif-medium",0));b.setBackground(shape(primary?SILVER:0xff30363a,13));b.setPadding(dp(12),dp(14),dp(12),dp(14));b.setMinHeight(dp(48));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(8);parent.addView(b,p);b.setOnClickListener(v->action.run());return b;}
    private void note(LinearLayout p,String t){TextView v=txt(t,14,MUTED);v.setLineSpacing(dp(3),1);p.addView(v);space(p,5);}
    private void render(){
        shownActive=s.active();shownRest=s.resting();shownRound=s.round();shownEnabled=FocusService.enabled(this);timer=null;dial=null;
        LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setBackgroundColor(BG);page.setPadding(dp(20),dp(14),dp(20),dp(10));
        if(Build.VERSION.SDK_INT>=30){page.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets b=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(dp(20)+b.left,dp(14)+b.top,dp(20)+b.right,dp(10)+b.bottom);return in;});}
        TextView mark=txt("●  MENDEL'S PEA",12,GREEN);mark.setTypeface(Typeface.MONOSPACE);page.addView(mark);space(page,9);page.addView(title(tab.equals("Focus")?"Make time matter.":tab,29));space(page,16);
        LinearLayout nav=new LinearLayout(this);nav.setOrientation(LinearLayout.HORIZONTAL);for(String name:new String[]{"Focus","Apps","Routines","Stats","Presets"}){TextView item=txt(name,13,name.equals(tab)?BG:MUTED);item.setGravity(Gravity.CENTER);item.setPadding(0,dp(11),0,dp(11));item.setBackground(shape(name.equals(tab)?SILVER:BG,12));nav.addView(item,new LinearLayout.LayoutParams(0,-2,1));item.setOnClickListener(v->{tab=name;render();});}page.addView(nav);space(page,16);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setClipToPadding(false);page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);scroll.addView(root);
        switch(tab){case "Apps":appsPage();break;case "Routines":routinePage();break;case "Stats":statsPage();break;case "Presets":presetsPage();break;default:focusPage();}setContentView(page);page.requestApplyInsets();
    }
    private void focusPage(){
        if(!shownEnabled){LinearLayout p=panel();p.addView(title("Enable app blocking",19));space(p,7);note(p,"Mendel’s Pea needs Android Accessibility to identify foreground apps. It does not read screen contents, and you can disable it whenever you want.");button(p,"Open accessibility settings",true,()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));}
        LinearLayout p=panel();status=txt(s.active()?(s.resting()?"BREAK  /  ":"FOCUS  /  ")+s.round()+" OF "+s.rounds():"READY TO FOCUS",12,GREEN);status.setGravity(Gravity.CENTER);status.setTypeface(Typeface.MONOSPACE);p.addView(status);space(p,8);
        FrameLayout frame=new FrameLayout(this);p.addView(frame,new LinearLayout.LayoutParams(-1,dp(244)));dial=new Dial();frame.addView(dial,new FrameLayout.LayoutParams(-1,-1));timer=txt(s.active()?State.clock(s.remaining()):State.clock(work*State.MIN),50,TEXT);timer.setTypeface(Typeface.create("sans-serif-light",0));timer.setGravity(Gravity.CENTER);frame.addView(timer,new FrameLayout.LayoutParams(-1,-1));space(p,5);
        if(s.active()){if(!s.resting()&&shownEnabled)button(p,"Open active focus screen",true,()->startActivity(new Intent(this,LockActivity.class)));TextView mode=txt(s.resting()?"Apps are available during your break.":s.strict()?"Strict session active":"Session active",13,MUTED);mode.setGravity(Gravity.CENTER);p.addView(mode);button(p,s.strict()?"Emergency exit":"End session",false,this::endDialog);}
        else{button(p,"Start focus",true,()->{if(!FocusService.enabled(this)){startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));return;}if(!s.full()&&s.apps().isEmpty()){new AlertDialog.Builder(this).setMessage("Choose at least one blocked app first, or select full-phone mode.").setPositiveButton("Choose apps",(d,w)->{tab="Apps";render();}).setNegativeButton("Cancel",null).show();return;}s.p.edit().putInt("pref_work",work).putInt("pref_rest",rest).putInt("pref_cycles",cycles).apply();s.begin(work,rest,cycles,s.p.getBoolean("strict_pref",true));ScheduleReceiver.refresh(this);render();if(s.active()&&!s.resting())startActivity(new Intent(this,LockActivity.class));});}
        if(!s.active()){LinearLayout settings=panel();label(settings,"SESSION CONFIGURATION");number(settings,"Focus duration",work,1,240,1,n->{work=n;timer.setText(State.clock(work*State.MIN));dial.invalidate();saveConfig();}," min");number(settings,"Break duration",rest,0,60,1,n->{rest=n;saveConfig();}," min");number(settings,"Focus rounds",cycles,1,12,1,n->{cycles=n;saveConfig();},"");Switch st=new Switch(this);st.setText("Strict mode");st.setTextColor(TEXT);st.setChecked(s.p.getBoolean("strict_pref",true));settings.addView(st);st.setOnCheckedChangeListener((b,c)->s.p.edit().putBoolean("strict_pref",c).apply());note(settings,"Strict mode asks for a deliberate confirmation to end early. System settings and phone calls remain accessible. Full-phone mode also returns you from the launcher to the focus screen.");}
        LinearLayout summary=panel();label(summary,"TODAY");summary.addView(title(format(s.day(LocalDate.now())),25));note(summary,"Recorded focus  ·  "+s.streak()+" day streak");
    }
    private interface Num{void set(int n);}
    private void saveConfig(){s.p.edit().putInt("pref_work",work).putInt("pref_rest",rest).putInt("pref_cycles",cycles).apply();}
    private void number(LinearLayout p,String label,int val,int min,int max,int step,Num cb,String suffix){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);TextView l=txt(label,14,TEXT);row.addView(l,new LinearLayout.LayoutParams(0,-2,1));TextView value=txt(val+suffix,15,SILVER);row.addView(value);p.addView(row);SeekBar bar=new SeekBar(this);bar.setMax((max-min)/step);bar.setProgress(Math.max(0,Math.min(bar.getMax(),Math.round((val-min)/(float)step))));p.addView(bar,new LinearLayout.LayoutParams(-1,dp(42)));bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int progress,boolean from){if(from){int n=min+progress*step;value.setText(n+suffix);cb.set(n);}}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});}
    private void endDialog(){if(!s.strict()){new AlertDialog.Builder(this).setTitle("End session?").setMessage("Your completed focus time will be saved.").setNegativeButton("Continue",null).setPositiveButton("End",(d,w)->end()).show();return;}EditText input=new EditText(this);input.setSingleLine(true);input.setHint("Type END");AlertDialog d=new AlertDialog.Builder(this).setTitle("Emergency exit").setMessage("You can always leave if you need to. Type END to confirm.").setView(input).setNegativeButton("Continue focusing",null).setPositiveButton("End session",null).create();d.setOnShowListener(x->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{if(input.getText().toString().trim().equals("END")){d.dismiss();end();}else input.setError("Type END to confirm");}));d.show();}
    private void end(){s.stop();ScheduleReceiver.refresh(this);render();}
    private void appsPage(){
        LinearLayout p=panel();label(p,"BLOCKING POLICY");if(s.active())note(p,"Blocking settings are fixed while a session is active.");
        RadioGroup group=new RadioGroup(this);RadioButton all=new RadioButton(this),specific=new RadioButton(this);all.setId(View.generateViewId());specific.setId(View.generateViewId());all.setText("Block phone, allow selected apps");specific.setText("Block selected apps only");group.addView(all);group.addView(specific);group.check(s.full()?all.getId():specific.getId());all.setEnabled(!s.active());specific.setEnabled(!s.active());p.addView(group);group.setOnCheckedChangeListener((g,id)->{if(!s.active()){s.p.edit().putBoolean("full",id==all.getId()).apply();render();}});
        note(p,"Android system controls and the default dialer remain available. In full-phone mode, the launcher returns to the focus screen.");
        LinearLayout list=panel();label(list,s.full()?"ALLOWED APPS":"BLOCKED APPS");Set<String> chosen=s.apps();Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);List<ResolveInfo> infos=getPackageManager().queryIntentActivities(i,0);infos.sort(Comparator.comparing(r->r.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT)));Set<String> seen=new HashSet<>();
        for(ResolveInfo info:infos){String pkg=info.activityInfo.packageName;if(pkg.equals(getPackageName())||!seen.add(pkg))continue;CheckBox cb=new CheckBox(this);cb.setText(info.loadLabel(getPackageManager()));cb.setTextColor(TEXT);cb.setChecked(chosen.contains(pkg));cb.setEnabled(!s.active());list.addView(cb,new LinearLayout.LayoutParams(-1,dp(48)));cb.setOnCheckedChangeListener((b,on)->{if(on)chosen.add(pkg);else chosen.remove(pkg);s.setApps(chosen);});}if(seen.isEmpty())note(list,"No launchable apps were found.");
    }
    private void routinePage(){
        LinearLayout intro=panel();label(intro,"AUTOMATIC FOCUS");note(intro,"Set up four independent repeating routines. They use your current blocking policy. Android may delay alarms during idle; overlapping routines do not interrupt a running session.");
        for(int slot=0;slot<4;slot++){
            final int id=slot;String k=ScheduleReceiver.key(id);
            LinearLayout p=panel();label(p,"ROUTINE "+(id+1));
            Switch enabled=new Switch(this);enabled.setText("Enabled");enabled.setTextColor(TEXT);enabled.setChecked(s.p.getBoolean(k+"on",false));p.addView(enabled);
            enabled.setOnCheckedChangeListener((b,on)->{s.p.edit().putBoolean(k+"on",on).apply();ScheduleReceiver.refresh(this);});
            int hour=s.p.getInt(k+"hour",9),minute=s.p.getInt(k+"minute",0);
            button(p,String.format(Locale.US,"Start time   %02d:%02d",hour,minute),false,()->new TimePickerDialog(this,(v,hh,mm)->{s.p.edit().putInt(k+"hour",hh).putInt(k+"minute",mm).remove(k+"last").apply();ScheduleReceiver.refresh(this);render();},hour,minute,true).show());
            number(p,"Duration",s.p.getInt(k+"duration",60),5,240,5,n->{s.p.edit().putInt(k+"duration",n).apply();ScheduleReceiver.refresh(this);}," min");
            String[] days={"Mon","Tue","Wed","Thu","Fri","Sat","Sun"};int mask=s.p.getInt(k+"days",127);StringBuilder names=new StringBuilder();for(int i=0;i<7;i++)if((mask&(1<<i))!=0)names.append(days[i]).append(" ");
            button(p,"Repeat   "+(names.length()==0?"Never":names.toString().trim()),false,()->{
                boolean[] checked=new boolean[7];for(int i=0;i<7;i++)checked[i]=(mask&(1<<i))!=0;
                new AlertDialog.Builder(this).setTitle("Repeat on").setMultiChoiceItems(days,checked,(d,i,on)->checked[i]=on).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{int m=0;for(int i=0;i<7;i++)if(checked[i])m|=1<<i;s.p.edit().putInt(k+"days",m).apply();ScheduleReceiver.refresh(this);render();}).show();
            });
        }
    }
    private void presetsPage(){
        LinearLayout intro=panel();label(intro,"QUICK START");note(intro,"Choose a preset to load its focus duration, break and number of rounds. You can adjust it before starting.");
        for(int[] v:new int[][]{{25,5,4},{50,10,3},{90,0,1}}){button(intro,v[0]+" min focus  /  "+v[1]+" min break  × "+v[2],false,()->loadPreset(v[0],v[1],v[2]));}
        for(int i=0;i<4;i++){
            final String key="preset_"+i+"_";LinearLayout p=panel();label(p,"CUSTOM PRESET "+(i+1));
            if(s.p.contains(key+"work")){
                int w=s.p.getInt(key+"work",25),r=s.p.getInt(key+"rest",5),c=s.p.getInt(key+"cycles",1);
                p.addView(title(s.p.getString(key+"name","My preset"),20));note(p,w+" min focus / "+r+" min break × "+c);
                button(p,"Load preset",true,()->loadPreset(w,r,c));button(p,"Delete preset",false,()->{s.p.edit().remove(key+"work").remove(key+"rest").remove(key+"cycles").remove(key+"name").apply();render();});
            }
            button(p,"Save current configuration",false,()->{EditText name=new EditText(this);name.setSingleLine(true);name.setHint("Preset name");new AlertDialog.Builder(this).setTitle("Save preset").setView(name).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{String n=name.getText().toString().trim();s.p.edit().putString(key+"name",n.isEmpty()?"My preset":n).putInt(key+"work",work).putInt(key+"rest",rest).putInt(key+"cycles",cycles).apply();render();}).show();});
        }
    }
    private void loadPreset(int w,int r,int c){if(s.active()){Toast.makeText(this,"Finish the active session first",Toast.LENGTH_SHORT).show();return;}work=w;rest=r;cycles=c;saveConfig();tab="Focus";render();}
    private String format(long ms){long m=ms/State.MIN;return m>=60?(m/60)+"h "+(m%60)+"m":m+" min";}
    private void statsPage(){LinearLayout p=panel();label(p,"LIFETIME FOCUS");p.addView(title(format(s.total()),36));space(p,12);note(p,s.streak()+" day streak · at least one recorded minute per day");LinearLayout week=panel();label(week,"LAST 7 DAYS");long max=State.MIN;for(int i=0;i<7;i++)max=Math.max(max,s.day(LocalDate.now().minusDays(i)));for(int i=6;i>=0;i--){LocalDate day=LocalDate.now().minusDays(i);LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);TextView l=txt(day.getDayOfWeek().toString().substring(0,3),12,MUTED);row.addView(l,new LinearLayout.LayoutParams(dp(42),-2));FrameLayout bar=new FrameLayout(this);bar.setBackground(shape(0xff30363a,8));row.addView(bar,new LinearLayout.LayoutParams(0,dp(12),1));View fill=new View(this);fill.setBackground(shape(SILVER,8));bar.addView(fill,new FrameLayout.LayoutParams(0,-1));final double f=(double)s.day(day)/max;bar.post(()->{FrameLayout.LayoutParams fp=(FrameLayout.LayoutParams)fill.getLayoutParams();fp.width=(int)(bar.getWidth()*f);fill.setLayoutParams(fp);});TextView val=txt(format(s.day(day)),12,TEXT);val.setGravity(Gravity.END);row.addView(val,new LinearLayout.LayoutParams(dp(80),-2));week.addView(row,new LinearLayout.LayoutParams(-1,dp(37)));}note(week,"Statistics record elapsed focus phases, not proof that you remained distraction-free.");}
    private final class Dial extends View{Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);Dial(){super(MainActivity.this);}protected void onDraw(Canvas c){super.onDraw(c);float cx=getWidth()/2f,cy=getHeight()/2f,r=Math.min(cx,cy)-dp(12);if(r<=0)return;paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(11));paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(0xff343a3e);c.drawCircle(cx,cy,r,paint);paint.setColor(s.resting()?GREEN:SILVER);float ratio=s.active()?(float)s.remaining()/Math.max(1,s.end()-s.start()):1;c.drawArc(cx-r,cy-r,cx+r,cy+r,-90,360*Math.max(0,Math.min(1,ratio)),false,paint);}}
}
