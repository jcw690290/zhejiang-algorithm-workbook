package com.jcw690290.zjalgorithm;

import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;
import static com.jcw690290.zjalgorithm.MainActivity.*;

final class Notebook {
    final MainActivity a;
    final SharedPreferences store;
    private final String[] titles={"感悟","收藏","题本","对话","草稿"};
    Notebook(MainActivity a){
        this.a=a;
        store=a.getSharedPreferences("notebook",Context.MODE_PRIVATE);
    }
    void links(LinearLayout body){
        a.section("我的记录",null,null);
        LinearLayout bar=a.card(body,true,PAPER,4);
        for(int i=0;i<titles.length;i++){
            int tab=i;
            TextView b=a.button(titles[i],()->library(tab));a.style(b,PAPER,TEAL);a.add(bar,b,1);
        }
    }
    void save(String key,JSONObject entry){
        try{entry.put("updated",System.currentTimeMillis());}catch(JSONException ignored){}
        store.edit().putString(key,entry.toString()).apply();
    }
    void confirm(String title,Runnable yes){
        a.rounded(new AlertDialog.Builder(a).setTitle(title).setNegativeButton("取消",null)
            .setPositiveButton("确定",(d,w)->yes.run()));
    }
    void memo(JSONObject item,String key,Runnable refresh){
        String id=item.optString("id");
        String k=key==null?"note."+UUID.randomUUID():key;
        JSONObject record=read(k);
        LinearLayout panel=a.box(false);Dialog dialog=a.sheet(panel);
        LinearLayout bar=a.box(true);panel.addView(bar);
        a.add(bar,a.bold("解题感悟",18,INK),2);
        if(key==null)a.add(bar,a.button("本题记录",()->list(0,id)),1);
        a.add(bar,a.button("返回",dialog::dismiss),1);
        panel.addView(a.text(label(item),13,MUTED));
        EditText text=new EditText(a);text.setGravity(Gravity.TOP);
        text.setText(record.optString("text"));text.setHint("下次遇到这类题，我会先想到……");
        panel.addView(text,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
        CheckBox star=new CheckBox(a);star.setText("收藏这条感悟");star.setChecked(record.optBoolean("star"));panel.addView(star);
        TextView done=a.button("保存感悟",()->{
            String content=text.getText().toString().trim();
            if(content.isEmpty()){text.setError("请先写下感悟");return;}
            try{
                record.put("source",id).put("text",content).put("star",star.isChecked());
                save(k,record);dialog.dismiss();if(refresh!=null)refresh.run();
            }catch(JSONException e){text.setError("未能保存");}
        });
        a.style(done,TEAL,PAPER);panel.addView(done);
    }
    JSONObject read(String key){
        try{return new JSONObject(store.getString(key,"{}"));}catch(JSONException e){return new JSONObject();}
    }
    String label(JSONObject item){
        return item.optString("paper")+" · 第 "+item.optInt("number")+" 题   "+item.optString("title");
    }
    JSONObject source(String id){
        for(JSONObject item:a.all)if(item.optString("id").equals(id))return item;
        return null;
    }
    void library(int tab){list(tab,null);}
    void list(int tab,String filter){
        LinearLayout panel=a.box(false);Dialog d=a.sheet(panel);
        LinearLayout bar=a.box(true);panel.addView(bar);
        a.add(bar,a.bold((filter==null?"我的":"本题")+titles[tab],18,INK),3);
        a.add(bar,a.button("关闭",d::dismiss),1);
        ScrollView scroll=new ScrollView(a);LinearLayout rows=a.box(false);scroll.addView(rows);
        panel.addView(scroll,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
        Runnable refresh=new Runnable(){
            public void run(){
                rows.removeAllViews();
                String prefix=new String[]{"note.","note.","task.","chat.","ink."}[tab];
                Map<String,JSONObject> data=new HashMap<>();
                for(String key:store.getAll().keySet()){
                    if(!key.startsWith(prefix))continue;
                    JSONObject value=read(key);
                    if(tab==1&&!value.optBoolean("star"))continue;
                    if(filter!=null&&!filter.equals(value.optString("source")))continue;
                    if(source(value.optString("source"))!=null)data.put(key,value);
                }
                List<String> keys=new ArrayList<>(data.keySet());
                Collections.sort(keys,(x,y)->Long.compare(data.get(y).optLong("updated"),data.get(x).optLong("updated")));
                if(keys.isEmpty())rows.addView(a.text(new String[]{"在题目底栏点「感悟」记录想法。","收藏的感悟会出现在这里。","在助教生成的练习中点「加入题本」。","在助教面板点「保存」留存对话。","在题目底栏点「草稿」开始书写。"}[tab],15,MUTED));
                for(String key:keys){
                    JSONObject entry=data.get(key),item=source(entry.optString("source"));
                    LinearLayout card=a.card(rows,false,BG,10);
                    card.addView(a.bold(label(item),14,TEAL));
                    String summary=entry.optString(tab==2?"stem":"text");
                    if(tab==3)summary=entry.optJSONArray("messages").optJSONObject(0).optString("content");
                    if(!summary.isEmpty()){
                        TextView snippet=a.text(summary,15,INK);snippet.setMaxLines(4);card.addView(snippet);
                    }
                    LinearLayout controls=a.box(true);card.addView(controls);
                    a.add(controls,a.button(new String[]{"编辑","编辑","练习","查看","续写"}[tab],()->{
                        if(tab<2)memo(item,key,this);
                        else if(tab==2)a.tutor.exercise(entry);
                        else if(tab==3)transcript(entry.optJSONArray("messages"));
                        else pad(item);
                    }),1);
                    if(tab<2)a.add(controls,a.button(entry.optBoolean("star")?"取消收藏":"收藏",()->{
                        try{entry.put("star",!entry.optBoolean("star"));}catch(JSONException ignored){}
                        save(key,entry);run();
                    }),1);
                    if(filter==null)a.add(controls,a.button("原题",()->{
                        d.dismiss();a.filter=a.term="";a.queue.clear();a.queue.addAll(a.all);a.show(item);
                    }),1);
                    a.add(controls,a.button("删除",()->confirm("删除这条"+titles[tab]+"记录？",()->{
                        store.edit().remove(key).apply();run();
                    })),1);
                    a.space(rows,8);
                }
            }
        };
        refresh.run();
        d.getWindow().getDecorView().getViewTreeObserver().addOnWindowFocusChangeListener(focused->{if(focused&&d.isShowing())refresh.run();});
    }
    void transcript(JSONArray messages){
        LinearLayout panel=a.box(false);Dialog d=a.sheet(panel);
        panel.addView(a.button("返回对话列表",d::dismiss));
        ScrollView scroll=new ScrollView(a);LinearLayout body=a.box(false);scroll.addView(body);panel.addView(scroll);
        MarkdownViews md=new MarkdownViews(a);
        for(int i=0;i<messages.length();i++){
            JSONObject msg=messages.optJSONObject(i);
            boolean user="user".equals(msg.optString("role"));
            body.addView(a.bold(user?"我":"AI 助教",15,TEAL));
            if(user)body.addView(a.text(msg.optString("content"),15,INK));
            else md.render(body,msg.optString("content"));
            a.space(body,10);
        }
    }
    void pad(JSONObject item){
        LinearLayout panel=a.box(false);Dialog dialog=a.sheet(panel);
        dialog.getWindow().setLayout(MATCH_PARENT,MATCH_PARENT);
        LinearLayout tools=a.box(true);panel.addView(tools);
        InkPad ink=new InkPad(this,item.optString("id"));
        CheckBox pen=new CheckBox(a);pen.setText("仅笔");pen.setChecked(store.getBoolean("pen",false));
        pen.setOnCheckedChangeListener((v,b)->store.edit().putBoolean("pen",b).apply());
        tools.addView(pen);
        TextView erase=a.button("橡皮",()->{});
        erase.setOnClickListener(v->{ink.erase=!ink.erase;erase.setText(ink.erase?"用笔":"橡皮");});
        a.add(tools,erase,1);a.add(tools,a.button("撤销",ink::undo),1);
        a.add(tools,a.button("清空",()->confirm("清空本题手写草稿？",ink::clear)),1);
        a.add(tools,a.button("完成",dialog::dismiss),1);
        LinearLayout split=a.box(false);panel.addView(split,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
        ScrollView question=new ScrollView(a);LinearLayout body=a.box(false);question.addView(body);
        body.addView(a.bold(label(item),15,INK));
        JSONArray blocks=item.optJSONArray("statement");
        for(int i=0;i<blocks.length();i++){
            JSONArray b=blocks.optJSONArray(i);
            if("code".equals(b.optString(0)))new MarkdownViews(a).render(body,"```python\n"+b.optString(1)+"\n```");
            else a.blocks(body,new JSONArray().put(b));
        }
        split.addView(question);split.addView(ink);
        split.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(r-l==or-ol&&b-t==ob-ot)return;
            boolean wide=r-l>=a.dp(700)&&r-l>b-t;
            split.setOrientation(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
            question.setLayoutParams(new LinearLayout.LayoutParams(wide?0:MATCH_PARENT,wide?MATCH_PARENT:0,wide?1:.65f));
            ink.setLayoutParams(new LinearLayout.LayoutParams(wide?0:MATCH_PARENT,wide?MATCH_PARENT:0,1));
        });
    }
}
