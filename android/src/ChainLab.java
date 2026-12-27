package com.jcw690290.zjalgorithm;

import android.view.*;
import android.widget.*;
import org.json.*;
import static android.view.ViewGroup.LayoutParams.*;
import static com.jcw690290.zjalgorithm.MainActivity.*;

final class ChainLab {
    private final MainActivity a;
    private final JSONArray frames,values;
    private final int[] next=new int[4];
    private final TextView[] links=new TextView[4],cards=new TextView[4];
    private final TextView entry,caption,detail,prev,forward,count,where;
    private final LinearLayout route,picker;
    private int step,head,editing=-2,focus;
    private boolean manual,playing;
    private final TextView play;
    private final Runnable advance=new Runnable(){
        public void run(){
            if(!playing)return;
            load(step+1);
            if(step+1==frames.length())pause();
            else play.postDelayed(this,2400);
        }
    };
    private void pause(){
        playing=false;
        play.removeCallbacks(advance);play.setText("播放");
    }
    private void toggle(){
        if(playing){pause();return;}
        if(manual||step+1==frames.length())load(0);
        playing=true;play.setText("暂停");
        play.postDelayed(advance,2200);
    }

    ChainLab(MainActivity activity,LinearLayout dest,JSONObject lesson){
        a=activity;
        frames=lesson.optJSONArray("frames");
        values=lesson.optJSONArray("values");
        LinearLayout box=a.card(dest,false,BG,10);
        LinearLayout line=a.box(true);box.addView(line);
        entry=a.button("",()->edit(-1));a.add(line,entry,1.4f);
        play=a.button("播放",this::toggle);
        a.style(play,PAPER,TEAL);a.add(line,play,1);
        play.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){}
            public void onViewDetachedFromWindow(View v){pause();}
        });
        a.add(line,a.button("重置",()->{pause();load(0);}),1);
        box.addView(a.text("点入口或下方的后继数字，自己改线。",13,MUTED));
        LinearLayout labels=a.box(true),data=a.box(true),arrows=a.box(true);
        box.addView(labels);box.addView(data);box.addView(arrows);
        a.add(labels,center("卡号",MUTED),1);
        a.add(data,center("数据",MUTED),1);
        a.add(arrows,center("后继",MUTED),1);
        for(int i=0;i<4;i++){
            int card=i;
            a.add(labels,center(""+i,INK),1);
            cards[i]=center(values.optString(i),INK);a.add(data,cards[i],1);
            links[i]=a.button("",()->edit(card));a.add(arrows,links[i],1);
        }
        picker=a.box(false);box.addView(picker);
        a.space(box,8);
        box.addView(a.bold("从入口出发  ·  卡号",13,MUTED));
        route=a.box(true);box.addView(route);
        where=a.text("",14,INK);box.addView(where);
        detail=a.text("",13,MUTED);box.addView(detail);
        caption=a.text("",15,INK);caption.setMinLines(2);box.addView(caption);
        LinearLayout controls=a.box(true);box.addView(controls);
        prev=a.button("上一步",()->{pause();load(step-1);});
        forward=a.button("",()->{pause();load(manual?step:step+1);});
        count=center("",MUTED);
        a.add(controls,prev,1.25f);a.add(controls,count,1);a.add(controls,forward,1.4f);
        load(0);
    }
    private TextView center(String s,int color){
        TextView v=a.text(s,13,color);v.setGravity(Gravity.CENTER);return v;
    }
    private void load(int index){
        if(index<0||index>=frames.length())return;
        step=index;manual=false;editing=-2;
        JSONObject frame=frames.optJSONObject(step);
        head=frame.optInt("head");focus=frame.optInt("focus");
        for(int i=0;i<4;i++)next[i]=frame.optJSONArray("links").optInt(i);
        caption.setText(frame.optString("note"));draw();
    }
    private void edit(int index){
        pause();
        picker.removeAllViews();
        if(editing==index){editing=-2;return;}
        editing=index;
        picker.addView(a.bold(index<0?"从哪张卡开始？":"让 "+index+" 号卡指向哪里？",14,TEAL));
        LinearLayout row=a.box(true);picker.addView(row);
        for(int i=-1;i<4;i++){
            int target=i;
            TextView pick=a.button(""+i,()->{
                int old=index<0?head:next[index];
                if(index<0)head=target;else next[index]=target;
                manual=true;focus=index<0?target:index;editing=-2;
                caption.setText((index<0?"入口":index+" 号卡的后继")+"从 "+old+" 改为 "+target+"。"+
                    (index==target&&index>=0?"它指向自己。从这张卡出发会一直绕圈。":"试着再改一处，看看路线会不会变。"));
                draw();
            });
            a.style(pick,(index<0?head:next[index])==i?TEAL:PAPER,(index<0?head:next[index])==i?PAPER:INK);
            a.add(row,pick,1);
        }
    }
    private void draw(){
        picker.removeAllViews();
        entry.setText("入口  "+head+"  ﹀");a.style(entry,PAPER,TEAL);
        for(int i=0;i<4;i++){
            cards[i].setBackground(a.fill(i==focus?TEAL:PAPER,9));
            cards[i].setTextColor(i==focus?PAPER:INK);
            links[i].setText(""+next[i]);a.style(links[i],SOFT,TEAL);
            links[i].setContentDescription(i+" 号卡的后继为 "+next[i]+"，点击修改");
        }
        route.removeAllViews();
        ChainPath path=new ChainPath(head,next);
        StringBuilder result=new StringBuilder();
        for(int i:path.order){
            if(result.length()>0){
                result.append(" → ");route.addView(center("→",MUTED));
            }
            result.append(values.optString(i));
            TextView node=center(""+i,i==focus?PAPER:INK);
            node.setMinHeight(a.dp(34));node.setBackground(a.fill(i==focus?TEAL:PAPER,12));
            a.add(route,node,1);
            if(i==focus){
                node.setTranslationY(a.dp(6));
                node.animate().translationY(0).setDuration(210).start();
            }
        }
        if(path.order.isEmpty())route.addView(a.bold("空链",15,MUTED));
        where.setText(result.length()==0?"没有可访问的数据":"读到  "+result);
        boolean loop=path.repeat!=-1;
        detail.setTextColor(loop?GOLD:MUTED);
        detail.setText((loop?"再次回到 "+path.repeat+" 号卡，发现环，已停止。":"到 -1 停止。")+
            (path.outside.isEmpty()?"全部卡片都能走到。":"当前链外的卡号 "+path.outside));
        count.setText(manual?"自由改线":(step+1)+" / "+frames.length());
        prev.setEnabled(!manual&&step>0);
        forward.setEnabled(manual||step+1<frames.length());
        forward.setText(manual?"回到演示":"下一步");
        a.style(prev,PAPER,MUTED);a.style(forward,TEAL,PAPER);
        prev.setAlpha(prev.isEnabled()?1f:.45f);forward.setAlpha(forward.isEnabled()?1f:.45f);
    }
}
