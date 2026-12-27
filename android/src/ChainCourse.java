package com.jcw690290.zjalgorithm;

import android.app.Dialog;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;
import static com.jcw690290.zjalgorithm.MainActivity.*;

final class ChainCourse {
    private final MainActivity a;
    private final JSONArray lessons;
    private Dialog returnTo;
    ChainCourse(MainActivity activity){
        a=activity;lessons=a.book.optJSONArray("lessons");
    }
    private String key(int i){return "course.chain."+i;}
    private boolean passed(int i){return a.prefs.getBoolean(key(i),false);}
    void contents(){
        int n=0;
        for(int i=0;i<lessons.length();i++)if(passed(i))n++;
        LinearLayout summary=a.card(a.body,false,PAPER,14);
        LinearLayout title=a.box(true);summary.addView(title);
        a.add(title,a.bold("链表",22,INK),1);
        title.addView(a.text("随堂答对  "+n+" / "+lessons.length(),13,TEAL));
        a.space(summary,8);summary.addView(a.meter(n,lessons.length(),TEAL,SOFT),MATCH_PARENT,a.dp(6));
        a.space(summary,12);
        int last=a.prefs.getInt("course.last",0);
        TextView go=a.button((a.prefs.contains("course.last")?"继续学习":"开始学习")+"   ·   第 "+(last+1)+" 节   →",()->open(last));
        a.style(go,TEAL,PAPER);summary.addView(go);
        String[] headings={"读懂一张表","动手改指针","综合题拆解"};
        LinearLayout list=null;
        for(int i=0;i<lessons.length();i++){
            if(i==0||i==3||i==7){
                a.section(headings[i==0?0:i==3?1:2],null,null);
                list=a.card(a.body,false,PAPER,6);
            }
            int lesson=i;
            LinearLayout row=a.box(true);list.addView(row);row.setMinimumHeight(a.dp(54));
            row.addView(a.bold(String.format(Locale.ROOT,"%02d",i+1),14,TEAL));
            a.add(row,a.text(lessons.optJSONObject(i).optString("title"),15,INK),1);
            row.addView(a.bold(passed(i)?"✓":"›",17,passed(i)?GREEN:MUTED));
            a.tap(row,PAPER,12,()->open(lesson));
        }
        a.section("关联真题","全部 8 题  ›",()->a.chooser("链表",""));
    }
    void fromQuestion(String id){
        for(int i=lessons.length()-1;i>=0;i--){
            if(lessons.optJSONObject(i).optJSONObject("refs").has(id)){open(i);return;}
        }
    }
    void resume(){
        if(returnTo==null)return;
        Dialog dialog=returnTo;returnTo=null;dialog.show();
    }
    private void open(int first){
        LinearLayout panel=a.box(false);
        Dialog dialog=a.sheet(panel);
        dialog.getWindow().setLayout(MATCH_PARENT,(int)(a.getResources().getDisplayMetrics().heightPixels*.96f));
        dialog.setOnDismissListener(d->{
            if(!a.isDestroyed()&&a.screen==KNOWLEDGE)a.dashboard(KNOWLEDGE);
        });
        lesson(dialog,panel,first);
    }
    private void lesson(Dialog dialog,LinearLayout panel,int i){
        a.prefs.edit().putInt("course.last",i).apply();
        JSONObject item=lessons.optJSONObject(i);
        panel.removeAllViews();
        LinearLayout bar=a.box(true);panel.addView(bar);
        a.add(bar,a.bold("链表    /    "+(i+1)+"  ·  "+lessons.length(),15,TEAL),1);
        TextView close=a.button(a.screen==STUDY?"返回题目":"目录",dialog::dismiss);
        a.style(close,PAPER,MUTED);close.setMinWidth(a.dp(76));bar.addView(close);
        panel.addView(a.meter(i+1,lessons.length(),TEAL,SOFT),MATCH_PARENT,a.dp(3));
        ScrollView scroll=new ScrollView(a);
        LinearLayout body=a.box(false);body.setPadding(a.dp(6),a.dp(12),a.dp(6),a.dp(18));scroll.addView(body);
        panel.addView(scroll,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
        body.addView(a.bold(item.optString("title"),21,INK));a.space(body,6);
        MarkdownViews markdown=new MarkdownViews(a);
        markdown.render(body,item.optString("reading"));
        TextView labTitle=heading(body,"动手推演");
        markdown.render(body,item.optString("task"));a.space(body,6);
        new ChainLab(a,body,item);
        heading(body,"随堂练习");
        quiz(body,item,i);
        heading(body,"带着问题做真题");
        JSONObject refs=item.optJSONObject("refs");
        for(JSONObject question:a.all){
            String id=question.optString("id");
            if(!refs.has(id))continue;
            LinearLayout ref=a.card(body,false,BG,10);
            ref.addView(a.bold(question.optString("paper")+"   ·   第 "+question.optInt("number")+" 题   ›",15,TEAL));
            ref.addView(a.text(refs.optString(id),14,INK));a.space(body,8);
            a.tap(ref,BG,16,()->{
                dialog.dismiss();
                if(a.screen==STUDY&&question==a.q)return;
                if(a.screen==KNOWLEDGE)returnTo=dialog;
                a.filter="链表";a.term="";a.queue.clear();a.queue.addAll(a.matches("链表",""));
                a.show(question);
            });
        }
        LinearLayout nav=a.box(true);panel.addView(nav);
        TextView prev=a.button("上一节",()->lesson(dialog,panel,i-1));
        prev.setEnabled(i>0);prev.setAlpha(i>0?1:.4f);a.add(nav,prev,1);
        a.add(nav,a.button("做实验",()->scroll.smoothScrollTo(0,labTitle.getTop())),1);
        boolean end=i==lessons.length()-1;
        TextView next=a.button(end?"读完本章":"下一节",()->{
            if(end)dialog.dismiss();else lesson(dialog,panel,i+1);
        });
        a.style(next,TEAL,PAPER);a.add(nav,next,1);
    }
    private TextView heading(LinearLayout body,String title){
        a.space(body,14);TextView label=a.bold(title,18,INK);body.addView(label);return label;
    }
    private void quiz(LinearLayout body,JSONObject item,int i){
        body.addView(a.text(item.optString("question"),16,INK));
        TextView feedback=a.text("",15,INK);
        JSONArray choices=item.optJSONArray("choices");
        TextView[] buttons=new TextView[choices.length()];
        for(int j=0;j<buttons.length;j++){
            int answer=j;
            TextView option=a.button(choices.optString(j),()->{
                boolean right=answer==item.optInt("correct");
                for(TextView v:buttons)a.style(v,BG,INK);
                a.style(buttons[answer],right?0xffdff7ed:0xffffefdb,right?GREEN:GOLD);
                if(right)a.prefs.edit().putBoolean(key(i),true).apply();
                feedback.setText((right?"答对了。":"再试一次。")+item.optString("why"));
                feedback.setVisibility(View.VISIBLE);
            });
            buttons[j]=option;option.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            option.setPadding(a.dp(12),a.dp(8),a.dp(12),a.dp(8));body.addView(option);a.space(body,5);
        }
        feedback.setVisibility(View.GONE);body.addView(feedback);
    }
}
