package com.jcw690290.zjalgorithm;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;

public final class MainActivity extends Activity {
    static int INK,TEAL,SOFT,GREEN,PAPER,BG,MUTED,GOLD;
    static boolean dark;
    Notebook notes;
    ContentManager content;
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(result==RESULT_OK&&content!=null)content.result(request,data);
    }
    private Set<String> examYears(){
        Set<String> years=new LinkedHashSet<>();
        for(JSONObject item:all)years.add(item.optString("date").substring(0,4));
        return years;
    }
    private void palette(){
        int mode=prefs.getInt("appearance",0);
        dark=mode==2||(mode==0&&(getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES);
        INK=dark?0xffefeff8:0xff191a26;
        PAPER=dark?0xff1c1e29:0xffffffff;
        BG=dark?0xff11131b:0xfff6f7fb;
        MUTED=dark?0xffb5b7c9:0xff626478;
        TEAL=dark?0xffb4adff:0xff514bd9;
        SOFT=dark?0xff353151:0xffeeedff;
        GREEN=dark?0xff70dfbc:0xff11835e;
        GOLD=dark?0xffffc480:0xffa45509;
        setTheme(dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
    }
    private void appearance(){
        if(tutor.active!=null&&tutor.active.busy){tutor.toast("请等待助教回复完成后再切换外观");return;}
        String[] modes={"跟随系统","浅色","深色"};
        rounded(new AlertDialog.Builder(this).setTitle("外观").setSingleChoiceItems(modes,prefs.getInt("appearance",0),(d,i)->{
            d.dismiss();
            if(i!=prefs.getInt("appearance",0)){
                prefs.edit().putInt("appearance",i).apply();
                recreate();
            }
        }));
    }
    SharedPreferences prefs;
    JSONObject book;
    final List<JSONObject> all=new ArrayList<>(), queue=new ArrayList<>();
    JSONObject q;
    LinearLayout body, top, footer;
    ScrollView reader;
    FrameLayout pages;
    int screen=HOME, origin=HOME;
    final int[] offsets=new int[5];


    TextView flag, learned;
    String filter="", term="";
    Tutor tutor;
    Course course,searchCourse,treeCourse;
    Course[] courses;
    private Course chapter;
    private int directoryOffset;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    LinearLayout box(boolean row){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(row?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        if(row)l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    GradientDrawable fill(int color,int radius){
        GradientDrawable g=new GradientDrawable();
        g.setColor(color);g.setCornerRadius(dp(radius));return g;
    }
    TextView text(String title,int size,int color){
        TextView v=new TextView(this);
        v.setText(title);v.setTextColor(color);v.setTextSize(size);
        v.setLineSpacing(dp(2),1.04f);
        v.setPadding(dp(5),dp(4),dp(5),dp(4));return v;
    }
    void style(TextView v,int bg,int fg){
        v.setTextColor(fg);
        v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x205655e7),fill(bg,12),null));
    }
    TextView button(String label,Runnable action){
        TextView v=text(label,14,INK);
        v.setGravity(Gravity.CENTER);v.setMinHeight(dp(46));v.setTypeface(Typeface.DEFAULT_BOLD);
        style(v,BG,INK);v.setOnClickListener(x->action.run());v.setFocusable(true);return v;
    }
    void add(LinearLayout row,View v,float weight){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,WRAP_CONTENT,weight);
        lp.setMargins(dp(2),dp(2),dp(2),dp(2));row.addView(v,lp);
    }
    void space(LinearLayout target,int h){target.addView(new Space(this),1,dp(h));}
    void watch(EditText input,android.text.TextWatcher watcher){input.addTextChangedListener(watcher);}
    abstract static class Change implements TextWatcher{
        public void beforeTextChanged(CharSequence s,int start,int count,int after){}
        public void onTextChanged(CharSequence s,int start,int before,int count){}
    }
    String id(){return q.optString("id");}
    String state(JSONObject item){return prefs.getString(item.optString("id")+".state","");}
    void save(String key,String value){prefs.edit().putString(key,value).apply();}
    void hideKeyboard(){
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(reader.getWindowToken(),0);
    }
    @Override public void onCreate(Bundle saved){

        prefs=getSharedPreferences("nativeBook",MODE_PRIVATE);
        palette();
        super.onCreate(saved);
        notes=new Notebook(this);
        int flags=0;
        if(!dark&&Build.VERSION.SDK_INT>=23)flags|=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if(!dark&&Build.VERSION.SDK_INT>=26)flags|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(flags);
        getWindow().setNavigationBarColor(Build.VERSION.SDK_INT>=26||dark?PAPER:INK);
        LinearLayout root=box(false);root.setBackgroundColor(PAPER);
        top=box(true);top.setPadding(dp(14),dp(4),dp(6),dp(4));top.setBackgroundColor(INK);
        root.addView(top);
        pages=new FrameLayout(this);pages.setBackgroundColor(BG);
        root.addView(pages,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
        footer=box(true);footer.setPadding(dp(5),dp(4),dp(5),dp(4));root.addView(footer);
        setContentView(root);
        tutor=new Tutor(this);
        content=new ContentManager(this);
        try{
            book=content.load();
            JSONArray questions=book.getJSONArray("questions");
            for(int i=0;i<questions.length();i++)all.add(questions.getJSONObject(i));
        }catch(Exception error){pages.addView(text("题库无法读取，请重新安装。",16,INK));return;}
        JSONArray extra=book.optJSONArray("extra");
        int base=Course.Kind.values().length;
        courses=new Course[base+extra.length()];
        for(int i=0;i<extra.length();i++)courses[base+i]=new Course(this,extra.optJSONObject(i),base+i);
        for(Course.Kind kind:Course.Kind.values())courses[kind.ordinal()]=new Course(this,kind);
        course=courses[Course.Kind.CHAIN.ordinal()];
        searchCourse=courses[Course.Kind.SEARCH.ordinal()];
        treeCourse=courses[Course.Kind.TREE.ordinal()];
        // Newest paper first, with the four questions in exam order.
        Collections.sort(all,(left,right)->{
            int date=right.optString("date").compareTo(left.optString("date"));
            return date!=0?date:Integer.compare(left.optInt("number"),right.optInt("number"));
        });
        filter=prefs.getString("filter","");term=prefs.getString("term","");
        queue.addAll(matches(filter,term));
        String last=prefs.getString("last","202606-Q10");
        for(JSONObject item:queue)if(item.optString("id").equals(last))q=item;
        if(q==null){
            filter=term="";queue.clear();queue.addAll(all);
            for(JSONObject item:all)if(item.optString("id").equals(last))q=item;
            if(q==null)q=all.get(0);
        }
        dashboard(HOME);
    }
    // Keep the app bars mounted. Only the reading pane moves.
    void page(int target,boolean backwards){
        ScrollView old=reader;
        if(old!=null){
            hideKeyboard();
            if(screen!=STUDY)offsets[screen]=old.getScrollY();
            if(screen==KNOWLEDGE&&chapter==null&&target!=KNOWLEDGE)directoryOffset=old.getScrollY();
            old.animate().cancel();
        }
        if(target==STUDY && screen!=STUDY)origin=screen;
        screen=target;
        getWindow().setStatusBarColor(Build.VERSION.SDK_INT>=23||dark?(screen==STUDY?PAPER:BG):INK);
        top.removeAllViews();footer.removeAllViews();
        ScrollView next=new ScrollView(this);
        next.setFillViewport(true);next.setBackgroundColor(target==STUDY?PAPER:BG);
        body=box(false);body.setFocusableInTouchMode(true);body.setPadding(dp(16),dp(8),dp(16),dp(24));
        next.addView(body);reader=next;
        pages.addView(next,MATCH_PARENT,MATCH_PARENT);
        if(target!=STUDY)next.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
            public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob){
                next.removeOnLayoutChangeListener(this);
                next.scrollTo(0,offsets[target]);
            }
        });
        if(old!=null){
            int shift=dp(backwards?-34:34);
            next.setAlpha(0);next.setTranslationX(shift);
            next.animate().translationX(0).alpha(1).setDuration(210)
                .setInterpolator(new android.view.animation.PathInterpolator(.2f,0,.1f,1)).start();
            old.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            old.animate().translationX(-shift*.5f).alpha(0).setDuration(155)
                .withEndAction(()->pages.removeView(old)).start();
        }
    }
    void show(JSONObject item){
        page(STUDY,screen==STUDY&&queue.indexOf(item)<queue.indexOf(q));q=item;
        prefs.edit().putString("last",id()).putString("filter",filter).putString("term",term).apply();
        int index=queue.indexOf(q);
        top.setBackgroundColor(PAPER);
        tool(5,"返回",this::back);
        TextView date=button(q.optString("paper")+"   ·   第 "+q.optInt("number")+" 题  ﹀",this::choose);
        style(date,PAPER,INK);add(top,date,1);
        tool(ASSIST,"AI 助教",()->tutor.open(q));
        body.addView(meter(index+1,queue.size(),TEAL,SOFT),MATCH_PARENT,dp(3));space(body,12);
        body.addView(bold(q.optString("title"),21,INK));space(body,4);
        HorizontalScrollView tags=new HorizontalScrollView(this);
        LinearLayout chips=box(true);
        for(Course subject:courses){
            if(!subject.covers(id()))continue;
            TextView learn=text("学"+subject.title+"  ›",12,PAPER);
            learn.setPadding(dp(10),dp(7),dp(10),dp(7));
            tap(learn,TEAL,12,()->subject.fromQuestion(item.optString("id")));
            chips.addView(learn);chips.addView(new Space(this),dp(5),1);
        }
        JSONArray topics=q.optJSONArray("topics");
        for(int i=0;i<topics.length();i++){
            final String topic=topics.optString(i);
            TextView chip=text(topic,12,TEAL);chip.setBackground(fill(SOFT,12));chip.setPadding(dp(10),dp(5),dp(10),dp(5));
            chip.setOnClickListener(v->chooser(topic,""));chips.addView(chip);chips.addView(new Space(this),dp(5),1);
        }
        tags.addView(chips);body.addView(tags);space(body,5);
        blocks(body,q.optJSONArray("statement"));
        space(body,8);
        if(q.optInt("number")==15)draft();else choices();
        space(body,12);
        LinearLayout marks=box(true);
        flag=button("",()->mark("review"));learned=button("",()->mark("done"));
        add(marks,flag,1);add(marks,learned,1);body.addView(marks);updateMarks();
        space(body,10);
        fold("参考答案","answer");fold("逐步执行","trace");fold("教学解析","explanation");fold("原题解析","original");
        TextView info=button("题目来源与许可",this::credits);style(info,PAPER,MUTED);info.setTextSize(12);body.addView(info);
        TextView prev=button("‹ 上一题",()->show(queue.get(index-1)));
        TextView next=button("下一题 ›",()->show(queue.get(index+1)));
        style(next,TEAL,PAPER);style(prev,PAPER,INK);
        if(index==0){prev.setEnabled(false);prev.setAlpha(.35f);}
        if(index==queue.size()-1){next.setEnabled(false);next.setAlpha(.35f);}
        add(footer,prev,1);
        TextView pad=button("草稿",()->notes.pad(item));style(pad,SOFT,TEAL);add(footer,pad,.85f);
        TextView memo=button("感悟",()->notes.memo(item,null,null));style(memo,PAPER,TEAL);add(footer,memo,.85f);
        TextView progress=button("选题  "+(index+1)+" / "+queue.size(),this::choose);
        progress.setMaxLines(1);progress.setEllipsize(TextUtils.TruncateAt.END);progress.setTextSize(12);
        style(progress,PAPER,MUTED);add(footer,progress,1);add(footer,next,1);
        progress.setContentDescription("选题 "+filter+" 第"+(index+1)+"题，共"+queue.size()+"题");
    }
    float startX,startY;
    long downAt;
    boolean swiping;
    boolean scrollTarget(View view,int x,int y){
        Rect bounds=new Rect();
        if(!view.getGlobalVisibleRect(bounds)||!bounds.contains(x,y))return false;
        if(view instanceof HorizontalScrollView||view instanceof EditText)return true;
        if(view instanceof ViewGroup){
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++)if(scrollTarget(group.getChildAt(i),x,y))return true;
        }
        return false;
    }
    @Override public boolean dispatchTouchEvent(MotionEvent event){
        int action=event.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            startX=event.getRawX();startY=event.getRawY();downAt=event.getEventTime();
            Rect bounds=new Rect();
            swiping=screen==STUDY&&reader.getGlobalVisibleRect(bounds)&&bounds.contains((int)startX,(int)startY)
                &&!scrollTarget(reader,(int)startX,(int)startY);
        }
        float dx=event.getRawX()-startX,dy=Math.abs(event.getRawY()-startY);
        if(event.getPointerCount()>1||dy>dp(45)||event.getEventTime()-downAt>450)swiping=false;
        if(swiping&&screen==STUDY&&action==MotionEvent.ACTION_UP&&Math.abs(dx)>Math.max(dp(85),dy*3)){
            int to=queue.indexOf(q)+(dx<0?1:-1);
            if(to>=0&&to<queue.size()){
                MotionEvent cancel=MotionEvent.obtain(event);cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);cancel.recycle();show(queue.get(to));return true;
            }
        }
        return super.dispatchTouchEvent(event);
    }
    void back(){
        if(screen==STUDY){
            dashboard(origin);
            for(Course subject:courses)subject.resume();
        }
        else if(screen==KNOWLEDGE&&chapter!=null)directory();
        else if(screen!=HOME)dashboard(HOME);
        else finish();
    }
    @Override public void onBackPressed(){back();}

    void startGroup(String group){
        List<JSONObject> set=matches(group,"");
        if(set.isEmpty()){
            Toast.makeText(this,"还没有待复习题。答错或标记后会自动加入。",Toast.LENGTH_SHORT).show();
            return;
        }
        queue.clear();queue.addAll(set);filter=group;term="";
        JSONObject first=set.get(0);
        for(JSONObject x:set)if(!"done".equals(state(x))){first=x;break;}
        show(first);
    }
    int mastered(List<JSONObject> items){
        int n=0;for(JSONObject x:items)if("done".equals(state(x)))n++;return n;
    }
    TextView bold(String label,int size,int color){
        TextView v=text(label,size,color);v.setTypeface(Typeface.DEFAULT_BOLD);return v;
    }
    static final int HOME=0, LIBRARY=1, KNOWLEDGE=2, REVIEW=3, ASSIST=4, STUDY=5;
    static final String[] TABS={"首页","题库","学习","复习","助教"};
    boolean years;
    View icon(int type,int color){
        return new View(this){
            @Override protected void onDraw(Canvas c){
                float scale=Math.min(getWidth(),getHeight())/24f;
                c.translate((getWidth()-24*scale)/2,(getHeight()-24*scale)/2);c.scale(scale,scale);
                Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(color);p.setStrokeWidth(1.8f);p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
                Path path=new Path();
                switch(type){
                    case HOME:
                        path.moveTo(3,10);path.lineTo(12,3);path.lineTo(21,10);path.lineTo(21,21);
                        path.lineTo(15,21);path.lineTo(15,14);path.lineTo(9,14);path.lineTo(9,21);
                        path.lineTo(3,21);path.close();break;
                    case KNOWLEDGE:
                        path.moveTo(12,6);path.quadTo(7,3,2,5);path.lineTo(2,19);
                        path.quadTo(7,17,12,20);path.quadTo(17,17,22,19);
                        path.lineTo(22,5);path.quadTo(17,3,12,6);path.lineTo(12,20);break;
                    case LIBRARY:
                        c.drawRoundRect(3,3,8,21,1,1,p);c.drawRoundRect(9,3,14,21,1,1,p);
                        c.rotate(-12,18,12);c.drawRoundRect(16,4,20,21,1,1,p);break;
                    case REVIEW:
                        c.drawArc(3,3,21,21,195,320,false,p);path.moveTo(3,4);path.lineTo(3,10);
                        path.lineTo(9,10);path.moveTo(12,7);path.lineTo(12,12);path.lineTo(15,14);break;
                    case ASSIST:
                        path.moveTo(10,4);path.quadTo(11,12,19,13);path.quadTo(11,14,10,22);
                        path.quadTo(9,14,1,13);path.quadTo(9,12,10,4);
                        c.drawLine(18,2,18,8,p);c.drawLine(15,5,21,5,p);break;
                    case 8:
                        path.moveTo(19,16);path.cubicTo(9,19,5,10,10,3);
                        path.cubicTo(-3,6,5,28,19,16);break;
                    case 7:
                        c.drawCircle(10,10,7,p);c.drawLine(15,15,21,21,p);break;
                    case 5:
                        path.moveTo(15,4);path.lineTo(7,12);path.lineTo(15,20);break;
                    default:
                        for(int i=0;i<3;i++){
                            int y=5+7*i,x=i==1?16:8;
                            c.drawLine(3,y,x-2,y,p);c.drawCircle(x,y,2,p);c.drawLine(x+2,y,21,y,p);
                        }
                }
                c.drawPath(path,p);
            }
        };
    }
    void tap(View v,int color,int radius,Runnable action){
        v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x215655e7),fill(color,radius),null));
        v.setFocusable(true);v.setOnClickListener(x->action.run());
    }
    void tool(int type,String desc,Runnable action){
        FrameLayout frame=new FrameLayout(this);
        frame.addView(icon(type,INK),new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.CENTER));
        frame.setContentDescription(desc);tap(frame,Color.TRANSPARENT,22,action);
        top.addView(frame,dp(46),dp(46));
    }
    LinearLayout card(LinearLayout parent,boolean horizontal,int color,int pad){
        LinearLayout panel=box(horizontal);panel.setBackground(fill(color,18));
        panel.setPadding(dp(pad),dp(pad),dp(pad),dp(pad));parent.addView(panel);return panel;
    }
    void section(String title,String link,Runnable action){
        space(body,12);LinearLayout line=box(true);body.addView(line);
        add(line,bold(title,17,INK),1);
        if(action!=null){
            TextView more=button(link,action);style(more,BG,TEAL);more.setTextSize(13);line.addView(more);
        }
        space(body,4);
    }
    View meter(int n,int total,int tint,int track){
        return new View(this){
            protected void onDraw(Canvas c){
                Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);float h=getHeight();
                p.setColor(track);c.drawRoundRect(0,0,getWidth(),h,h/2,h/2,p);
                p.setColor(tint);if(n>0)c.drawRoundRect(0,0,getWidth()*n/(float)total,h,h/2,h/2,p);
            }
        };
    }
    void resumeCard(JSONObject item,String label,Runnable action){
        LinearLayout panel=card(body,true,TEAL,15);
        GradientDrawable gradient=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xff4741c9,0xff6860ef});gradient.setCornerRadius(dp(20));
        tap(panel,TEAL,20,action);
        panel.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x33ffffff),gradient,null));
        LinearLayout left=box(false);add(panel,left,1);
        left.addView(text(item.optString("paper")+"   /   第 "+item.optInt("number")+" 题",13,0xffe6e6ff));
        left.addView(bold(item.optString("title"),20,Color.WHITE));space(left,12);
        TextView go=bold(label+"   →",14,TEAL);go.setBackground(fill(PAPER,20));
        go.setPadding(dp(16),dp(9),dp(16),dp(9));left.addView(go,WRAP_CONTENT,WRAP_CONTENT);
        panel.addView(new View(this){
            protected void onDraw(Canvas c){
                c.scale(getWidth()/84f,getHeight()/100f);
                Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setStrokeWidth(2);
                p.setColor(0x90ffffff);c.drawLines(new float[]{42,17,15,52,42,17,69,52,15,52,42,86,69,52,42,86},p);
                p.setColor(0xffc7c3ff);c.drawCircle(15,52,10,p);c.drawCircle(69,52,10,p);
                p.setColor(0xffadf2df);c.drawCircle(42,86,10,p);
                c.rotate(45,42,17);p.setColor(Color.WHITE);c.drawRoundRect(31,6,53,28,4,4,p);
            }
        },dp(84),dp(100));
    }
    void topicList(int limit){
        Set<String> names=new LinkedHashSet<>();
        for(JSONObject item:all){
            JSONArray tags=item.optJSONArray("topics");
            for(int i=0;i<tags.length();i++)names.add(tags.optString(i));
        }
        LinearLayout list=card(body,false,PAPER,6);
        int index=0;
        for(String name:names){
            if(index++>=limit)break;
            List<JSONObject> set=matches(name,"");int n=mastered(set);
            LinearLayout row=box(true);list.addView(row);row.setMinimumHeight(dp(54));
            tap(row,PAPER,12,()->startGroup(name));
            add(row,text(name,15,INK),1);
            row.addView(meter(n,set.size(),n==set.size()?GREEN:TEAL,(dark?0xff303246:0xffebebf5)),dp(58),dp(5));
            TextView count=text(n+" / "+set.size(),12,MUTED);count.setGravity(Gravity.END);
            row.addView(count,dp(62),WRAP_CONTENT);
        }
    }
    void questionList(List<JSONObject> items,boolean chat){
        LinearLayout list=card(body,false,PAPER,6);
        for(JSONObject item:items){
            LinearLayout row=box(true);list.addView(row);row.setMinimumHeight(dp(68));
            LinearLayout labels=box(false);add(row,labels,1);
            labels.addView(text(item.optString("paper")+"  ·  第 "+item.optInt("number")+" 题",12,MUTED));
            labels.addView(bold(item.optString("title"),15,INK));
            row.addView(text("›",22,MUTED));
            tap(row,PAPER,12,()->{
                if(chat)tutor.open(item);
                else{queue.clear();queue.addAll(items);term="";filter="待复习";show(item);}
            });
        }
    }
    private Course selectedCourse(String key){
        String saved=prefs.getString(key,"");
        for(Course subject:courses)if(subject.identity.equals(saved))return subject;
        if(key.equals("knowledge.course")&&prefs.contains("knowledge.search"))
            return prefs.getBoolean("knowledge.search",true)?searchCourse:course;
        Course earlier=prefs.getBoolean("knowledge.search",true)?searchCourse:course;
        if(prefs.contains(earlier.lastKey))return earlier;
        for(Course subject:courses)if(prefs.contains(subject.lastKey))return subject;
        return courses[0];
    }
    void selectCourse(Course subject){
        if(screen==KNOWLEDGE&&chapter==null)directoryOffset=reader.getScrollY();
        chapter=subject;
        offsets[KNOWLEDGE]=0;
        if(screen==KNOWLEDGE)reader.scrollTo(0,0);
    }
    private void directory(){
        chapter=null;
        if(screen==KNOWLEDGE)reader.scrollTo(0,directoryOffset);
        dashboard(KNOWLEDGE);
        offsets[KNOWLEDGE]=directoryOffset;
    }
    private void chapterList(){
        for(Course subject:courses){
            LinearLayout row=card(body,true,PAPER,12);
            row.addView(bold(String.format(Locale.ROOT,"%02d",subject.index+1),15,TEAL));
            LinearLayout copy=box(false);add(row,copy,1);
            copy.addView(bold(subject.name,17,INK));
            copy.addView(text(subject.description,14,MUTED));
            row.addView(bold("›",20,MUTED));
            tap(row,PAPER,16,()->{selectCourse(subject);dashboard(KNOWLEDGE);});
            space(body,8);
        }
    }
    private void homeCard(LinearLayout row,int tab,int color,int track,String progress,int count,int total,
                          String context,String title,String action,Runnable resume){
        LinearLayout panel=box(false);
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,MATCH_PARENT,1);
        if(tab==LIBRARY)params.rightMargin=dp(5);else params.leftMargin=dp(5);
        row.addView(panel,params);
        panel.setPadding(dp(10),dp(10),dp(10),dp(10));
        tap(panel,PAPER,18,()->{if(tab==KNOWLEDGE)directory();else dashboard(tab);});
        LinearLayout head=box(true);panel.addView(head);
        head.addView(icon(tab,color),dp(22),dp(22));
        add(head,bold(TABS[tab],18,INK),1);head.addView(bold("›",20,color));
        panel.addView(text(progress+"  "+count+" / "+total,13,color));
        panel.addView(meter(count,total,color,track),MATCH_PARENT,dp(5));
        space(panel,10);
        TextView source=text(context,12,MUTED);source.setSingleLine(true);
        source.setEllipsize(TextUtils.TruncateAt.END);panel.addView(source);
        TextView label=bold(title,15,INK);label.setLines(2);label.setEllipsize(TextUtils.TruncateAt.END);
        panel.addView(label);space(panel,8);
        TextView go=button(action+"  →",resume);style(go,color,PAPER);panel.addView(go);
    }
    private void home(int mastered,int due){
        Course recent=selectedCourse("last.course");
        int passed=0,total=0;
        for(Course subject:courses){passed+=subject.score();total+=subject.lessons.length();}
        LinearLayout row=box(true);body.addView(row);
        homeCard(row,LIBRARY,TEAL,SOFT,"已掌握",mastered,all.size(),
            q.optString("paper")+" · 第 "+q.optInt("number")+" 题",q.optString("title"),
            prefs.contains("last")?"继续练习":"开始练习",()->show(q));
        homeCard(row,KNOWLEDGE,GREEN,(dark?0xff193c35:0xffdff6ef),"随堂答对",passed,total,
            recent.title+" · 第 "+(recent.last()+1)+" 节",recent.lessons.optJSONObject(recent.last()).optString("title"),
            prefs.contains(recent.lastKey)?"继续学习":"开始学习",()->recent.open(recent.last()));
        section("按章学习","课程目录  ›",this::directory);
        LinearLayout chapters=card(body,false,PAPER,6);
        LinearLayout pair=null;
        for(Course subject:courses){
            if(subject.index%2==0){pair=box(true);chapters.addView(pair);}
            LinearLayout line=box(false);add(pair,line,1);line.setPadding(dp(6),dp(4),dp(6),dp(8));
            LinearLayout caption=box(true);line.addView(caption);
            add(caption,bold((subject.index+1)+"  "+subject.title,14,INK),1);
            int score=subject.score(),size=subject.lessons.length();
            caption.addView(text(score+"/"+size,12,MUTED));
            line.addView(meter(score,size,GREEN,(dark?0xff193c35:0xffdff6ef)),MATCH_PARENT,dp(4));
            tap(line,PAPER,12,()->{selectCourse(subject);dashboard(KNOWLEDGE);});
        }
        section("按专题练习","全部专题  ›",()->{years=false;offsets[LIBRARY]=0;dashboard(LIBRARY);});
        topicList(3);
        space(body,10);
        LinearLayout stats=card(body,true,PAPER,5);
        String[] labels={"已掌握","待复习","未标记"};
        int[] counts={mastered,due,all.size()-mastered-due};
        for(int index=0;index<labels.length;index++){
            String label=labels[index];
            TextView stat=button(label+" "+counts[index],()->{
                if(label.equals("待复习"))dashboard(REVIEW);else chooser(label,"");
            });
            stat.setTextSize(13);style(stat,PAPER,index==1?GOLD:MUTED);add(stats,stat,1);
        }
        notes.links(body);
        section("内容管理","更新与导入  ›",content::menu);
        LinearLayout info=card(body,false,PAPER,12);
        info.addView(text(content.current(),14,MUTED));
        tap(info,PAPER,12,content::menu);
        section("杂谈",null,null);
    }
    void dashboard(int target){
        page(target,screen>target||(screen==KNOWLEDGE&&target==KNOWLEDGE&&chapter==null));
        if(target==KNOWLEDGE&&chapter!=null)tool(5,"章节目录",this::directory);
        top.setBackgroundColor(BG);add(top,bold(TABS[target],24,INK),1);
        if(target==HOME)tool(8,"外观",this::appearance);
        tool(7,"搜索与选题",()->chooser("",""));
        tool(6,"AI 设置",()->tutor.configure(()->{if(screen==ASSIST)dashboard(ASSIST);}));
        for(int i=0;i<TABS.length;i++){
            int tab=i,tint=i==target?TEAL:MUTED;
            LinearLayout nav=box(false);nav.setGravity(Gravity.CENTER);
            nav.setPadding(0,dp(4),0,0);nav.addView(icon(i,tint),dp(23),dp(23));
            nav.addView(i==target?bold(TABS[i],12,tint):text(TABS[i],12,tint),WRAP_CONTENT,WRAP_CONTENT);
            tap(nav,PAPER,16,()->{if(tab==KNOWLEDGE&&(screen!=tab||chapter!=null))directory();else if(screen!=tab)dashboard(tab);else reader.smoothScrollTo(0,0);});
            nav.setSelected(i==target);add(footer,nav,1);
        }
        List<JSONObject> due=matches("待复习","");
        int n=mastered(all);
        if(target==HOME){
            home(n,due.size());
        }else if(target==KNOWLEDGE){
            if(chapter==null)chapterList();
            else chapter.contents();
        }else if(target==LIBRARY){
            LinearLayout tabs=card(body,true,(dark?0xff2c2e40:0xffeaeaf2),2);
            for(String name:new String[]{"专题","年份"}){
                boolean year=name.equals("年份"),active=year==years;
                TextView tab=button(name,()->{if(years!=year){years=year;reader.scrollTo(0,0);dashboard(LIBRARY);}});
                style(tab,active?PAPER:(dark?0xff2c2e40:0xffeaeaf2),active?TEAL:MUTED);add(tabs,tab,1);
            }
            space(body,12);
            if(!years)topicList(Integer.MAX_VALUE);
            else for(String year:examYears()){
                LinearLayout panel=card(body,false,PAPER,10);
                TextView heading=bold(year+" 年   ›",17,INK);heading.setOnClickListener(v->startGroup(year));
                panel.addView(heading);LinearLayout papers=box(true);panel.addView(papers);
                Set<String> exams=new LinkedHashSet<>();
                for(JSONObject item:matches(year,""))exams.add(item.optString("paper"));
                for(String paper:exams){
                    String month=paper.replace(year+"年","").replace("月","");
                    List<JSONObject> group=matches(paper,"");
                    if(!group.isEmpty())add(papers,button(month+" 月    "+mastered(group)+" / "+group.size(),()->startGroup(paper)),1);
                }
                space(body,10);
            }
        }else if(target==REVIEW){
            if(due.isEmpty()){
                body.addView(bold("没有待复习的题目",18,INK));
                body.addView(text("答错或在题目中标星后，会出现在这里。",14,MUTED));space(body,14);
                resumeCard(n==all.size()?all.get(0):matches("未掌握","").get(0),n==all.size()?"重新练习":"练习未掌握题",()->startGroup(n==all.size()?"全部":"未掌握"));
            }else{
                resumeCard(due.get(0),"开始复习",()->startGroup("待复习"));
                section("错题与标记  ·  "+due.size(),null,null);questionList(due,false);
            }
        }else{
            body.addView(button("我的题本   ›",()->notes.library(2)));space(body,8);
            resumeCard(q,"问这道题",()->tutor.open(q));
            List<JSONObject> chats=new ArrayList<>();
            for(JSONObject item:all)if(tutor.hasChat(item))chats.add(item);
            section(chats.isEmpty()?"选择一道真题提问":"最近对话","选择其他题  ›",()->chooser("","",true));
            questionList(chats.isEmpty()?all:chats,true);
        }
    }
    void credits(){
        rounded(new AlertDialog.Builder(this).setTitle("来源与许可").setMessage(book.optString("credits")+"\n\n"+q.optString("url")+
            "\n\n自有代码采用 MIT。试题、配图和原解析保留原权利。\n\n"+book.optString("license"))
            .setPositiveButton("关闭",null));
    }
    void updateMarks(){
        boolean review="review".equals(state(q)),done="done".equals(state(q));
        flag.setText(review?"★ 已加入复习":"☆ 待复习");learned.setText(done?"✓ 已掌握":"标记掌握");
        style(flag,review?(dark?0xff483221:0xffffefdb):BG,review?GOLD:MUTED);style(learned,done?(dark?0xff193c35:0xffe0f7ed):BG,done?GREEN:MUTED);
    }
    void mark(String s){save(id()+".state",s.equals(state(q))?"":s);updateMarks();}
    void draft(){
        String key=id()+".draft";
        EditText v=new EditText(this);v.setHint("填写各小题答案或草稿");v.setMinLines(3);
        v.setBackground(fill(BG,14));v.setPadding(dp(14),dp(12),dp(14),dp(12));v.setTextSize(15);v.setGravity(Gravity.TOP);v.setText(prefs.getString(key,""));
        watch(v,new Change(){public void afterTextChanged(Editable s){save(key,s.toString());}});
        body.addView(v);
    }
    void choices(){
        String key=id()+".choice";
        LinearLayout row=box(true);body.addView(row);
        TextView feedback=text("",14,MUTED);body.addView(feedback);
        Runnable refresh=()->{
            String selected=prefs.getString(key,"");
            boolean checked=prefs.getBoolean(key+".checked",false);
            boolean right=selected.equals(q.optString("answer"));
            for(int i=0;i<4;i++){
                TextView v=(TextView)row.getChildAt(i);
                boolean active=selected.contentEquals(v.getText());
                style(v,active?(checked?(right?GREEN:(dark?0xffff899a:0xffc13447)):TEAL):BG,active?PAPER:INK);
            }
            feedback.setTextColor(right?GREEN:(dark?0xffff899a:0xffc13447));feedback.setText(checked?(right?"回答正确":"回答有误，已加入复习"):"");
            feedback.setVisibility(checked?View.VISIBLE:View.GONE);
        };
        for(String option:new String[]{"A","B","C","D"})add(row,button(option,()->{
            prefs.edit().putString(key,option).putBoolean(key+".checked",false).apply();refresh.run();
        }),1);
        TextView check=button("核对",()->{
            String choice=prefs.getString(key,"");
            if(choice.isEmpty()){Toast.makeText(this,"先选择答案",Toast.LENGTH_SHORT).show();return;}
            if(!choice.equals(q.optString("answer")))save(id()+".state","review");
            else if(!state(q).equals("review"))save(id()+".state","done");
            prefs.edit().putBoolean(key+".checked",true).apply();refresh.run();updateMarks();
        });style(check,TEAL,PAPER);add(row,check,1.5f);refresh.run();
    }
    void fold(String name,String key){
        LinearLayout section=box(false);section.setVisibility(View.GONE);
        TextView toggle=button("＋  "+name,()->{});
        style(toggle,PAPER,INK);toggle.setGravity(Gravity.CENTER_VERTICAL);toggle.setPadding(dp(12),0,0,0);
        toggle.setOnClickListener(v->{
            boolean open=section.getVisibility()==View.GONE;
            if(open&&section.getChildCount()==0){
                if("answer".equals(key))section.addView(text(q.optString(key),16,TEAL));
                else if("trace".equals(key))trace(section,q.optJSONObject(key));
                else blocks(section,q.optJSONArray(key));
            }
            if(open){section.setAlpha(0);section.animate().alpha(1).setDuration(180).start();}
            toggle.setText((open?"－  ":"＋  ")+name);
            section.setVisibility(open?View.VISIBLE:View.GONE);
        });
        space(body,6);body.addView(toggle);body.addView(section);
    }
    static final java.util.regex.Pattern BLANK=java.util.regex.Pattern.compile("_{3,}[①②③]_{3,}|_{6,}");
    void snippet(LinearLayout row,String line){
        TextView code=text("",14,0xfff4f5ff);code.setTypeface(Typeface.MONOSPACE);
        code.setText(MarkdownViews.python(line,"python"));code.setPadding(0,0,dp(3),0);
        row.addView(code);
    }
    void blank(LinearLayout row,String key,String token){
        EditText input=new EditText(this);
        String label=token.replace("_","");
        input.setHint(label.isEmpty()?"方框":label);input.setHintTextColor(TEAL);
        input.setContentDescription("填写代码 "+input.getHint());
        input.setSingleLine(true);input.setTextSize(14);input.setTypeface(Typeface.MONOSPACE);
        input.setTextColor(INK);input.setBackground(fill(SOFT,6));input.setPadding(dp(8),dp(6),dp(8),dp(6));
        input.setMinWidth(dp(100));input.setMaxWidth(dp(260));input.setText(prefs.getString(key,""));
        watch(input,new Change(){public void afterTextChanged(Editable s){save(key,s.toString());}});
        row.addView(input);
    }
    void blocks(LinearLayout dest,JSONArray blocks){
        for(int i=0;i<blocks.length();i++){
            JSONArray block=blocks.optJSONArray(i);
            String kind=block.optString(0),s=block.optString(1);
            if("table".equals(kind)){table(dest,block.optJSONArray(1));continue;}
            if("image".equals(kind)){
                try(InputStream stream=content.open(s)){
                    Bitmap bitmap=BitmapFactory.decodeStream(stream);
                    ImageView picture=new ImageView(this);picture.setImageBitmap(bitmap);
                    picture.setBackgroundColor(Color.WHITE);picture.setAdjustViewBounds(true);picture.setContentDescription("题图，点击放大");
                    picture.setOnClickListener(view->zoom(bitmap));dest.addView(picture,MATCH_PARENT,WRAP_CONTENT);
                }catch(IOException error){dest.addView(text("题图加载失败",14,GOLD));}
                continue;
            }
            if("code".equals(kind)){
                space(dest,6);
                LinearLayout panel=card(dest,false,0xff202136,6);
                LinearLayout header=box(true);panel.addView(header);
                add(header,bold("Python",12,0xffc6c4fa),1);
                TextView copy=button("复制",()->new MarkdownViews(this).copy("代码",s));
                style(copy,0xff202136,0xffd8d9eb);copy.setTextSize(12);copy.setMinHeight(dp(32));header.addView(copy);
                HorizontalScrollView strip=new HorizontalScrollView(this);
                LinearLayout lines=box(false);strip.addView(lines);panel.addView(strip);
                int number=0;
                for(String line:s.split("\n",-1)){
                    int lineNo=++number;
                    LinearLayout row=box(true);lines.addView(row);
                    TextView no=text(String.format(Locale.ROOT,"%02d",number),12,0xff999bb6);
                    no.setTypeface(Typeface.MONOSPACE);row.addView(no);
                    java.util.regex.Matcher gap=BLANK.matcher(line);
                    if(dest==body&&q.optInt("number")==15&&gap.find()){
                        snippet(row,line.substring(0,gap.start()));
                        blank(row,id()+".blank."+i+"."+lineNo,gap.group());
                        snippet(row,line.substring(gap.end()));
                    }else snippet(row,line);
                    if(!line.trim().isEmpty()){
                        row.setContentDescription("第 "+lineNo+" 行 "+line+"，点击向助教提问");
                        tap(row,0xff202136,5,()->tutor.ask(q,"请解释第 "+lineNo+" 行代码的作用："+line.trim()));
                    }
                }
                space(dest,8);continue;
            }
            boolean heading="heading".equals(kind);
            TextView v=text(s,heading?17:16,heading?TEAL:INK);
            if(heading)v.setTypeface(Typeface.DEFAULT_BOLD);
            v.setLineSpacing(dp(4),1.08f);v.setTextIsSelectable(true);dest.addView(v);
        }
    }
    void zoom(Bitmap image){
        Dialog d=new Dialog(this,android.R.style.Theme_Material_NoActionBar);
        ScrollView vertical=new ScrollView(this);HorizontalScrollView horizontal=new HorizontalScrollView(this);
        ImageView v=new ImageView(this);v.setImageBitmap(image);v.setAdjustViewBounds(true);
        int w=Math.max(image.getWidth(),getResources().getDisplayMetrics().widthPixels*2);
        horizontal.addView(v,w,(int)((long)w*image.getHeight()/image.getWidth()));
        vertical.addView(horizontal);v.setOnClickListener(x->d.dismiss());d.setContentView(vertical);d.show();
    }
    void table(LinearLayout dest,JSONArray rows){
        HorizontalScrollView strip=new HorizontalScrollView(this);strip.setFillViewport(true);
        TableLayout grid=new TableLayout(this);grid.setStretchAllColumns(true);
        for(int i=0;i<rows.length();i++){
            JSONArray cells=rows.optJSONArray(i);TableRow row=new TableRow(this);
            row.setBackgroundColor(i==0?SOFT:i%2==0?BG:PAPER);
            for(int j=0;j<cells.length();j++){
                TextView cell=text(cells.optString(j),13,i==0?TEAL:INK);
                cell.setMaxWidth(dp(240));cell.setTextIsSelectable(true);row.addView(cell);
            }
            grid.addView(row);
        }
        strip.addView(grid);dest.addView(strip);space(dest,6);
    }
    void trace(LinearLayout section,JSONObject data){
        JSONArray rows=data.optJSONArray("rows"),columns=data.optJSONArray("columns");
        section.addView(text(data.optString("caption"),13,MUTED));
        int[] step={0};LinearLayout controls=box(true),values=box(false);section.addView(controls);section.addView(values);
        TextView counter=text("",14,TEAL);counter.setGravity(Gravity.CENTER);
        Runnable render=()->{
            values.removeAllViews();
            counter.setText((step[0]+1)+" / "+rows.length());
            JSONArray cells=rows.optJSONArray(step[0]);
            for(int i=0;i<columns.length();i++){
                LinearLayout row=box(true);row.setBackgroundColor(i%2==0?BG:PAPER);
                boolean changed=step[0]>0&&!cells.optString(i).equals(rows.optJSONArray(step[0]-1).optString(i));
                if(changed)row.setBackgroundColor(SOFT);
                add(row,text(columns.optString(i),13,MUTED),1);
                add(row,changed?bold(cells.optString(i),15,TEAL):text(cells.optString(i),15,INK),1.7f);
                values.addView(row);
            }
        };
        add(controls,button("重置",()->{step[0]=0;render.run();}),1);
        add(controls,button("上一步",()->{if(step[0]>0){step[0]--;render.run();}}),1.3f);
        add(controls,counter,1);
        add(controls,button("下一步",()->{if(step[0]+1<rows.length()){step[0]++;render.run();}}),1.3f);
        render.run();
        TextView allRows=button("完整轨迹",()->{});
        LinearLayout full=box(false);full.setVisibility(View.GONE);
        allRows.setOnClickListener(v->{
            if(full.getChildCount()==0){
                JSONArray list=new JSONArray().put(columns);
                for(int j=0;j<rows.length();j++)list.put(rows.optJSONArray(j));
                table(full,list);
            }
            full.setVisibility(full.getVisibility()==View.GONE?View.VISIBLE:View.GONE);
        });
        section.addView(allRows);section.addView(full);
    }
    List<JSONObject> matches(String group,String search){
        List<JSONObject> result=new ArrayList<>();
        for(JSONObject item:all){
            String topics=item.optJSONArray("topics").toString();
            boolean linked=false;
            String content=item.optString("id")+item.optString("title")+topics+item.optString("paper")+item.optString("search");
            for(Course subject:courses)if(subject.covers(item.optString("id"))){
                content+=subject.name+(subject==treeCourse?" 判定树":"");
                if(group.equals(subject.topic))linked=true;
            }
            if(!search.isEmpty()&&!content.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT)))continue;
            if(group.isEmpty()||group.equals("全部")||group.equals(item.optString("type"))
                ||group.equals(item.optString("paper"))||group.equals(item.optString("date").substring(0,4))
                ||topics.contains(JSONObject.quote(group))||linked
                ||(group.equals("待复习")&&"review".equals(state(item)))
                ||(group.equals("未标记")&&state(item).isEmpty())
                ||(group.equals("未掌握")&&!"done".equals(state(item)))
                ||(group.equals("已掌握")&&"done".equals(state(item))))result.add(item);
        }
        return result;
    }
    Dialog sheet(LinearLayout panel){
        Dialog d=new Dialog(this);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window window=d.getWindow();window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        panel.setBackground(fill(PAPER,22));panel.setClipToOutline(true);panel.setPadding(dp(10),dp(10),dp(10),dp(8));
        d.setContentView(panel);window.setGravity(Gravity.BOTTOM);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        window.setWindowAnimations(android.R.style.Animation_Dialog);
        d.setCanceledOnTouchOutside(true);d.show();
        window.setLayout(MATCH_PARENT,(int)(getResources().getDisplayMetrics().heightPixels*.81));return d;
    }
    void choose(){chooser(filter,term);}
    void chooser(String initial,String search){chooser(initial,search,false);}
    void chooser(String initial,String search,boolean ask){
        LinearLayout panel=box(false);Dialog dialog=sheet(panel);
        LinearLayout head=box(true);panel.addView(head);
        EditText query=new EditText(this);query.setSingleLine(true);query.setTextSize(15);
        query.setBackground(fill(BG,14));query.setPadding(dp(14),dp(12),dp(14),dp(12));query.setHint("题号、算法、题干关键词");query.setText(search);add(head,query,3);
        add(head,button("收起",dialog::dismiss),1);
        LinearLayout filters=box(true);panel.addView(filters);
        TextView count=text("",13,MUTED);panel.addView(count);
        ScrollView scroller=new ScrollView(this);LinearLayout list=box(false);scroller.addView(list);
        panel.addView(scroller,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
        String[] group={initial};
        Runnable refresh=()->{
            list.removeAllViews();
            String keyword=query.getText().toString().trim();
            List<JSONObject> results=matches(group[0],keyword);
            count.setText((group[0].isEmpty()?"全部":group[0])+"   ·   "+results.size()+" 题");
            if(results.isEmpty())list.addView(text("没有匹配题目，试试清空搜索或切回全部。",14,MUTED));
            if(!ask&&group[0].isEmpty()&&keyword.isEmpty()){
                LinearLayout header=box(true);
                for(String label:new String[]{"考次","第10题","第11题","第12题","第15题"}){
                    TextView h=text(label,12,MUTED);h.setGravity(Gravity.CENTER);add(header,h,1);
                }
                list.addView(header);
                LinearLayout line=null;
                String previous="";
                for(JSONObject item:results){
                    String date=item.optString("date");
                    if(!date.equals(previous)){
                        line=box(true);list.addView(line);previous=date;
                        TextView paper=button(date.substring(0,4)+"."+date.substring(4),()->{
                            group[0]=item.optString("paper");
                            queue.clear();
                            for(JSONObject candidate:results)if(date.equals(candidate.optString("date")))queue.add(candidate);
                            filter=group[0];term="";dialog.dismiss();show(queue.get(0));
                        });
                        paper.setTextSize(11);style(paper,INK,PAPER);add(line,paper,1);
                    }
                    int column=Arrays.asList(10,11,12,15).indexOf(item.optInt("number"))+1;
                    while(line.getChildCount()<column)add(line,text("—",12,MUTED),1);
                    String status=state(item);
                    TextView cell=button(item.optString("label"),()->{
                        dialog.dismiss();
                        if(screen==STUDY&&q==item&&filter.isEmpty()&&term.isEmpty())return;
                        filter=term="";queue.clear();queue.addAll(results);show(item);
                    });
                    cell.setTextSize(12);cell.setPadding(dp(1),0,dp(1),0);
                    cell.setContentDescription(item.optString("paper")+" 第"+item.optInt("number")+"题 "+item.optString("title"));
                    if(item==q)style(cell,TEAL,PAPER);
                    else if("review".equals(status))style(cell,(dark?0xff483221:0xffffefdb),GOLD);
                    else if("done".equals(status))style(cell,SOFT,TEAL);
                    add(line,cell,1);
                    int next=results.indexOf(item)+1;
                    if(next==results.size()||!date.equals(results.get(next).optString("date")))
                        while(line.getChildCount()<5)add(line,text("—",12,MUTED),1);
                }
                scroller.scrollTo(0,0);
                return;
            }
            for(JSONObject item:results){
                String status=state(item);
                LinearLayout row=box(true);
                row.setBackground(fill(item==q?SOFT:list.getChildCount()%2==0?BG:PAPER,12));
                String date=item.optString("date");
                TextView meta=text(date.substring(0,4)+"."+date.substring(4)+"\n第 "+item.optInt("number")+" 题",12,MUTED);
                add(row,meta,1.1f);add(row,text(item.optString("title"),14,INK),3.2f);
                add(row,text("review".equals(status)?"★":"done".equals(status)?"✓":"",16,
                    "review".equals(status)?GOLD:TEAL),.4f);
                row.setOnClickListener(v->{
                    dialog.dismiss();
                    if(ask){tutor.open(item);return;}
                    if(screen==STUDY&&item==q&&filter.equals(group[0])&&term.equals(keyword))return;
                    filter=group[0];term=keyword;queue.clear();queue.addAll(results);show(item);
                });
                list.addView(row);
            }
            scroller.scrollTo(0,0);
        };
        Set<String> topics=new LinkedHashSet<>(),dates=examYears();
        for(JSONObject item:all){
            dates.add(item.optString("paper"));JSONArray ts=item.optJSONArray("topics");
            for(int j=0;j<ts.length();j++)topics.add(ts.optString(j));
        }
        add(filters,button("全部",()->{group[0]="";query.setText("");refresh.run();}),1);
        add(filters,button("考次",()->options("考次",dates,group,refresh)),1);
        add(filters,button("专题",()->options("专题",topics,group,refresh)),1);
        add(filters,button("题型",()->options("题型",Arrays.asList("选择题","非选择题","已掌握"),group,refresh)),1);
        add(filters,button("待复习",()->{group[0]="待复习";refresh.run();}),1.3f);
        watch(query,new Change(){public void afterTextChanged(Editable s){refresh.run();}});
        refresh.run();
    }
    void rounded(AlertDialog.Builder builder){
        AlertDialog dialog=builder.create();
        Window window=dialog.getWindow();
        window.setBackgroundDrawable(fill(PAPER,22));
        window.getDecorView().setClipToOutline(true);
        dialog.show();
        window.setLayout(Math.min(dp(460),getResources().getDisplayMetrics().widthPixels-dp(36)),WRAP_CONTENT);
    }
    void options(String title,Collection<String> names,String[] group,Runnable refresh){
        Dialog dialog=new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window window=dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setDimAmount(.28f);
        LinearLayout panel=box(false);
        panel.setBackground(fill(PAPER,24));panel.setClipToOutline(true);
        panel.setPadding(dp(12),dp(10),dp(12),dp(12));
        LinearLayout head=box(true);panel.addView(head);
        add(head,bold(title,18,INK),1);
        TextView cancel=button("取消",dialog::dismiss);
        style(cancel,PAPER,MUTED);cancel.setMinWidth(dp(54));head.addView(cancel);
        ScrollView scroll=new ScrollView(this){
            @Override protected void onMeasure(int w,int h){
                int max=Math.round(getResources().getDisplayMetrics().heightPixels*.62f);
                super.onMeasure(w,MeasureSpec.makeMeasureSpec(Math.min(max,MeasureSpec.getSize(h)),MeasureSpec.AT_MOST));
            }
        };
        LinearLayout list=box(false);scroll.addView(list);panel.addView(scroll);
        for(String name:names){
            boolean selected=name.equals(group[0]);
            TextView row=text(name,16,selected?TEAL:INK);
            row.setMinHeight(dp(48));row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14),dp(6),dp(14),dp(6));
            row.setSelected(selected);
            if(selected)row.setTypeface(Typeface.DEFAULT_BOLD);
            tap(row,selected?SOFT:PAPER,14,()->{
                group[0]=name;dialog.dismiss();refresh.run();
            });
            list.addView(row);
            if(selected)scroll.post(()->scroll.scrollTo(0,Math.max(0,row.getTop()-dp(48))));
        }
        dialog.setContentView(panel);dialog.setCanceledOnTouchOutside(true);dialog.show();
        window.setLayout(Math.min(dp(420),getResources().getDisplayMetrics().widthPixels-dp(36)),WRAP_CONTENT);
    }
    @Override public Object onRetainNonConfigurationInstance(){
        return tutor==null?null:new Tutor.Memory(tutor);
    }
    @Override protected void onDestroy(){if(tutor!=null)tutor.destroy();super.onDestroy();}
}
