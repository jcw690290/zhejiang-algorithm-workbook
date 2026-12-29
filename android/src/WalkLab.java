package com.jcw690290.zjalgorithm;

import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.Iterator;
import static com.jcw690290.zjalgorithm.MainActivity.*;

final class WalkLab {
    private final MainActivity app;
    private final JSONArray runs,code;
    private final LinearLayout variables;
    private final TextView input,location,statement,callers,back,play,next;
    private final TextView[] switches=new TextView[2];
    private final boolean recursive;
    private final SeekBar progress;
    private final TextView guide;
    private JSONArray frames;
    private int position;
    private boolean playing;
    private final Runnable advance=new Runnable(){
        public void run(){
            if(!playing)return;
            render(position+1);
            if(position==frames.length()-1)pause();
            else play.postDelayed(this,1100);
        }
    };

    WalkLab(MainActivity activity,LinearLayout body,JSONObject lesson,boolean recursive){
        app=activity;this.recursive=recursive;
        code=lesson.optJSONArray("code");runs=lesson.optJSONArray("runs");
        LinearLayout panel=app.card(body,false,BG,9);
        LinearLayout options=app.box(true);panel.addView(options);
        for(int index=0;index<2;index++){
            int choice=index;
            switches[index]=app.button("输入 "+(index+1),()->select(choice));
            app.add(options,switches[index],1);
        }
        input=app.text("",13,MUTED);panel.addView(input);
        LinearLayout controls=app.box(true);panel.addView(controls);
        app.add(controls,app.button("重来",()->move(0)),1);
        back=app.button("上一步",()->move(position-1));app.add(controls,back,1.3f);
        play=app.button("播放",this::toggle);app.add(controls,play,1);
        next=app.button("下一步",()->move(position+1));app.style(next,TEAL,PAPER);app.add(controls,next,1.3f);
        progress=new SeekBar(app);panel.addView(progress);
        progress.setContentDescription("拖动定位执行步骤");
        progress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar bar){pause();}
            public void onStopTrackingTouch(SeekBar bar){}
            public void onProgressChanged(SeekBar bar,int at,boolean user){
                if(user&&at!=position)move(at);
            }
        });
        location=app.bold("",13,TEAL);panel.addView(location);
        statement=app.text("",14,PAPER);statement.setTypeface(Typeface.MONOSPACE);
        statement.setBackground(app.fill(0xff161828,10));statement.setMinLines(2);
        statement.setPadding(app.dp(10),app.dp(8),app.dp(10),app.dp(8));panel.addView(statement);
        guide=app.text("",14,INK);guide.setMinLines(2);panel.addView(guide);
        if(!lesson.optBoolean("guided"))guide.setVisibility(View.GONE);
        callers=app.text("",13,TEAL);panel.addView(callers);
        callers.setVisibility(recursive?View.VISIBLE:View.GONE);
        panel.addView(app.text("下方是当前变量，紫色标出与上一步不同的值。",12,MUTED));
        variables=app.box(false);panel.addView(variables);
        panel.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View view){}
            public void onViewDetachedFromWindow(View view){pause();}
        });
        select(0);
    }
    private void select(int index){
        JSONObject run=runs.optJSONObject(index);
        frames=run.optJSONArray("frames");
        progress.setMax(frames.length()-1);
        input.setText("参数  "+run.optString("input"));
        for(int pick=0;pick<2;pick++)
            app.style(switches[pick],index==pick?TEAL:PAPER,index==pick?PAPER:MUTED);
        move(0);
    }
    private void pause(){playing=false;play.removeCallbacks(advance);play.setText("播放");}
    private void toggle(){
        if(playing){pause();return;}
        if(position==frames.length()-1)render(0);
        playing=true;play.setText("暂停");play.postDelayed(advance,1000);
    }
    private void move(int step){pause();render(step);}
    private void render(int step){
        if(step<0||step>=frames.length())return;
        position=step;
        progress.setProgress(step);
        JSONObject frame=frames.optJSONObject(step);
        if(guide.getVisibility()==View.VISIBLE){
            String cue="先预测第一处判断会走哪条路，再逐步验证。";
            for(int index=step;index>=0;index--){
                JSONObject prior=frames.optJSONObject(index);
                if(prior.has("note")){
                    cue=(index==step?"本步  ·  ":"第 "+(index+1)+" 步  ·  ")+prior.optString("note");
                    break;
                }
            }
            guide.setText(cue);
        }
        int line=frame.optInt("line");
        boolean done=step==frames.length()-1;
        location.setText((step+1)+" / "+frames.length()+"    ·    "+(done?"执行结束":frame.has("result")?"本层返回":"将执行第 "+(line+1)+" 行"));
        statement.setText(code.optString(line).trim()+(frame.has("result")?"\n→ "+frame.optString("result"):""));
        statement.setTextColor(frame.has("result")?0xff8cebd5:0xfff4f5ff);
        if(recursive){
            JSONArray calls=frame.optJSONArray("calls");
            StringBuilder path=new StringBuilder("当前 "+calls.length()+" 层    ·    累计调用 "+frame.optInt("entered")+" 次\n");
            for(int index=0;index<calls.length();index++){
                if(index>0)path.append(" → ");
                path.append("(").append(calls.optString(index)).append(")");
            }
            callers.setText(path);
        }
        back.setEnabled(step>0);back.setAlpha(step>0?1:.4f);
        next.setEnabled(!done);next.setAlpha(done?.4f:1);
        variables.removeAllViews();
        JSONObject state=frame.optJSONObject("state");
        JSONObject previous=step>0?frames.optJSONObject(step-1).optJSONObject("state"):state;
        Iterator<String> keys=state.keys();
        while(keys.hasNext()){
            String key=keys.next();
            JSONArray values=state.optJSONArray(key);
            if(values==null||values.length()==0){
                boolean changed=!state.optString(key).equals(previous.optString(key));
                variables.addView(app.bold(key+"  =  "+state.optString(key),14,changed?TEAL:INK));
                continue;
            }
            variables.addView(app.bold(key,13,MUTED));
            JSONArray old=previous.optJSONArray(key);
            int columns=Math.min(values.length(),5);
            LinearLayout row=null;
            for(int index=0;index<values.length();index++){
                if(index%columns==0){row=app.box(true);variables.addView(row);}
                String value=values.optString(index);
                boolean changed=old==null||!value.equals(old.optString(index));
                TextView cell=app.bold(index+"\n"+value,13,changed?PAPER:INK);
                cell.setGravity(Gravity.CENTER);cell.setBackground(app.fill(changed?TEAL:PAPER,8));
                app.add(row,cell,1);
            }
            for(int index=values.length();index%columns!=0;index++)app.add(row,new Space(app),1);
        }
    }
}
