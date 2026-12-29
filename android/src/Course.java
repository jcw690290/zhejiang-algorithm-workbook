package com.jcw690290.zjalgorithm;

import android.app.Dialog;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;
import static com.jcw690290.zjalgorithm.MainActivity.*;

final class Course {
    private final MainActivity a;
    final JSONArray lessons;
    private Dialog returnTo;
    enum Kind {
        ARRAYS("数组","数组与字符串","arrays",4,9,"从下标读懂遍历、搬移和二维表，找出边界错在哪。","下标与遍历","比较与搬移","字符串与多维数据"),
        SEARCH("查找","对分查找与变式","searchLessons",4,10,"跟着左右端点找目标，处理重复值和插入位置。","从顺序查找到判定树","边界与真题变式","拓展  ·  不同的二分条件"),
        TREE("查找树","查找树","treeLessons",4,8,"画出每次比较走的分支，反推取值范围和查找次数。","画树与读路径","倒推条件与计算代价","拓展  ·  二叉搜索树"),
        SORTING("排序","排序","sorting",4,9,"观察每一趟固定了谁，推断比较次数与记录顺序。","冒泡与选择","插入与分区","归并、分桶与排序规则"),
        STACK("栈","栈","stack",3,6,"用栈顶追踪进出次序，判断哪些序列不可能出现。","栈顶与操作","合法性与连续弹栈","双栈"),
        QUEUE("队列","队列与循环队列","queue",3,7,"模拟排队、回队和绕回，分清队空与队满。","排队与回队","环形存储","窗口与多队列"),
        CHAIN("链表","链表","lessons",3,7,"沿指针读表，练习插入、删除和多条链的衔接。","读懂一张表","动手改指针","综合题拆解"),
        RECURSION("递归","递归与迭代","recursion",3,5,"拆开一次调用的去程和回程，推算返回值与调用次数。","出口与参数","展开与回程","分支、计数与循环改写"),
        ADVANCED("进阶算法","进阶算法","advanced",6,12,"用前缀和、滑动窗口和动态规划减少重复计算。","扫描与推理","连续区间","选择与复用"),
        COMPREHENSIVE("综合应用","综合应用","comprehensive",6,12,"拆解八道第 15 题，练审题、补代码、构造反例和考场验算。","审题、模拟与拆分","分组、变换与选拔","预约、调度与迁移");
        final String label,name,key,description;
        final int second,third;
        final String[] headings;
        Kind(String label,String name,String key,int second,int third,String description,String... headings){
            this.description=description;this.label=label;this.name=name;this.key=key;
            this.second=second;this.third=third;this.headings=headings;
        }
    }
    final Kind kind;
    final String topic,title,lastKey,identity,name,description;
    final int index;
    Course(MainActivity activity,JSONObject course,int position){
        a=activity;kind=null;index=position;
        name=topic=title=course.optString("name");
        description=course.optString("description");
        identity="extra."+course.optString("key");
        lastKey=identity+".last";
        prefix="course."+identity+".";
        lessons=course.optJSONArray("lessons");
        collectLinks();
    }
    private final String prefix;
    private final Set<String> linked=new HashSet<>();
    Course(MainActivity activity,Kind kind){
        a=activity;this.kind=kind;
        index=kind.ordinal();identity=kind.name();name=kind.name;description=kind.description;
        title=kind.label;
        topic=kind==Kind.SEARCH?"二分查找":kind.name;
        lastKey=kind==Kind.TREE?"tree.last":kind==Kind.SEARCH?"search.last":kind==Kind.CHAIN?"course.last":kind.key+".last";
        prefix="course."+kind.name().toLowerCase(Locale.ROOT)+".";
        lessons=a.book.optJSONArray(kind.key);
        collectLinks();
    }
    private void collectLinks(){
        for(int index=0;index<lessons.length();index++){
            Iterator<String> keys=lessons.optJSONObject(index).optJSONObject("refs").keys();
            while(keys.hasNext())linked.add(keys.next());
        }
    }
    boolean covers(String id){return linked.contains(id);}
    private String key(int i){return prefix+i;}
    private boolean passed(int i){return a.prefs.getBoolean(key(i),false);}
    int last(){return Math.max(0,Math.min(lessons.length()-1,a.prefs.getInt(lastKey,0)));}
    int score(){
        int n=0;
        for(int i=0;i<lessons.length();i++)if(passed(i))n++;
        return n;
    }
    void contents(){
        int n=score();
        LinearLayout summary=a.card(a.body,false,PAPER,14);
        LinearLayout header=a.box(true);summary.addView(header);
        a.add(header,a.bold(name,18,INK),1.6f);
        header.addView(a.text("随堂答对  "+n+" / "+lessons.length(),13,TEAL));
        a.space(summary,8);summary.addView(a.meter(n,lessons.length(),TEAL,SOFT),MATCH_PARENT,a.dp(6));
        a.space(summary,12);
        int last=last();
        TextView go=a.button((a.prefs.contains(lastKey)?"继续学习":"开始学习")+"   ·   第 "+(last+1)+" 节   →",()->open(last));
        a.style(go,TEAL,PAPER);summary.addView(go);
        String[] headings=kind==null?new String[]{"课程内容"}:kind.headings;
        int second=kind==null?-1:kind.second,third=kind==null?-1:kind.third;
        LinearLayout list=null;
        for(int i=0;i<lessons.length();i++){
            if(i==0||i==second||i==third){
                a.section(headings[i==0?0:i==second?1:2],null,null);
                list=a.card(a.body,false,PAPER,6);
            }
            int lesson=i;
            LinearLayout row=a.box(true);list.addView(row);row.setMinimumHeight(a.dp(54));
            row.addView(a.bold(String.format(Locale.ROOT,"%02d",i+1),14,TEAL));
            a.add(row,a.text(lessons.optJSONObject(i).optString("title"),15,INK),1);
            row.addView(a.bold(passed(i)?"✓":"›",17,passed(i)?GREEN:MUTED));
            a.tap(row,PAPER,12,()->open(lesson));
        }
        a.section("关联真题","全部 "+a.matches(topic,"").size()+" 题  ›",()->a.chooser(topic,""));
    }
    void fromQuestion(String id){
        if(kind==Kind.COMPREHENSIVE){
            // Each exam has a pair of lessons between the introduction and the final exercise.
            for(int i=1;i<lessons.length()-1;i+=2){
                if(lessons.optJSONObject(i).optJSONObject("refs").has(id)){open(i);return;}
            }
        }
        if(kind==Kind.ADVANCED){
            if(id.equals("202601-Q15")){open(7);return;}
            if(id.equals("202501-Q12")){open(6);return;}
            if(id.equals("202506-Q15")){open(10);return;}
        }
        if(kind==Kind.STACK){open(id.equals("202301-Q12")?2:7);return;}
        if(kind==Kind.QUEUE&&id.equals("202306-Q11")){open(2);return;}
        if(kind==Kind.RECURSION){open(id.equals("202301-Q11")?6:id.equals("202306-Q10")?2:3);return;}
        if(kind==Kind.SORTING&&id.equals("202301-Q10")){open(1);return;}
        if(kind==Kind.TREE){open(id.equals("202401-Q10")?2:5);return;}
        if(kind==Kind.SEARCH){
            // Open the lesson that works through this exam's actual variation.
            int i=Arrays.asList("202401-Q10","202406-Q10","202501-Q15","202506-Q12").indexOf(id);
            if(i>=0){open(new int[]{2,3,7,8}[i]);return;}
        }
        for(int i=lessons.length()-1;i>=0;i--){
            if(lessons.optJSONObject(i).optJSONObject("refs").has(id)){open(i);return;}
        }
    }
    void resume(){
        if(returnTo==null)return;
        Dialog dialog=returnTo;returnTo=null;dialog.show();
    }
    void open(int first){
        LinearLayout panel=a.box(false);
        Dialog dialog=a.sheet(panel);
        dialog.getWindow().setLayout(MATCH_PARENT,(int)(a.getResources().getDisplayMetrics().heightPixels*.96f));
        dialog.setOnDismissListener(d->{
            if(!a.isDestroyed()&&(a.screen==KNOWLEDGE||a.screen==HOME))a.dashboard(a.screen);
        });
        lesson(dialog,panel,Math.min(first,lessons.length()-1));
    }
    private void lesson(Dialog dialog,LinearLayout panel,int i){
        a.prefs.edit().putInt(lastKey,i).putString("last.course",identity).apply();
        JSONObject item=lessons.optJSONObject(i);
        panel.removeAllViews();
        LinearLayout bar=a.box(true);panel.addView(bar);
        a.add(bar,a.bold(title+"    /    "+(i+1)+"  ·  "+lessons.length(),15,TEAL),1);
        TextView close=a.button(a.screen==STUDY?"返回题目":a.screen==HOME?"首页":"目录",dialog::dismiss);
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
        if(kind==Kind.TREE)new TreeLab(a,body,i);
        else if(kind==Kind.SEARCH)new SearchLab(a,body,i);
        else if(kind==Kind.CHAIN)new ChainLab(a,body,item);
        else if(kind!=null)new WalkLab(a,body,item,kind==Kind.RECURSION);
        heading(body,"随堂练习");
        quiz(body,item,i);
        if(kind==Kind.SEARCH&&i==3){
            a.space(body,10);
            body.addView(a.button("深入学习查找树   ·   10 节  ›",()->{
                dialog.dismiss();
                a.selectCourse(a.treeCourse);
                a.treeCourse.open(0);
            }));
        }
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
                if(a.screen==KNOWLEDGE||a.screen==HOME)returnTo=dialog;
                a.filter=topic;a.term="";a.queue.clear();a.queue.addAll(a.matches(topic,""));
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
                a.style(buttons[answer],right?(dark?0xff193c35:0xffdff7ed):(dark?0xff483221:0xffffefdb),right?GREEN:GOLD);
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
