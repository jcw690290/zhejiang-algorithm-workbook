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
    static final int INK=0xff132c42, TEAL=0xff00786d, SOFT=0xffdbf4ec,
        PAPER=0xffffffff, BG=0xfff2f5f6, MUTED=0xff526a7a, GOLD=0xff9a5005;
    SharedPreferences prefs;
    JSONObject book;
    final List<JSONObject> all=new ArrayList<>(), queue=new ArrayList<>();
    JSONObject q;
    LinearLayout body, top, footer;
    ScrollView reader;
    TextView flag, learned;
    String filter="", term="";
    Tutor tutor;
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
        v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x23008077),fill(bg,9),null));
    }
    TextView button(String label,Runnable action){
        TextView v=text(label,14,INK);
        v.setGravity(Gravity.CENTER);v.setMinHeight(dp(42));v.setTypeface(Typeface.DEFAULT_BOLD);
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
        super.onCreate(saved);
        prefs=getSharedPreferences("nativeBook",MODE_PRIVATE);
        getWindow().setStatusBarColor(INK);getWindow().setNavigationBarColor(INK);
        LinearLayout root=box(false);root.setBackgroundColor(PAPER);
        top=box(true);top.setPadding(dp(6),dp(4),dp(6),dp(4));top.setBackgroundColor(INK);
        root.addView(top);
        reader=new ScrollView(this);reader.setFillViewport(true);
        body=box(false);body.setPadding(dp(10),dp(8),dp(10),dp(18));reader.addView(body);
        root.addView(reader,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
        footer=box(true);footer.setPadding(dp(5),dp(4),dp(5),dp(4));root.addView(footer);
        setContentView(root);
        tutor=new Tutor(this);
        try(InputStream stream=getAssets().open("book.json")){
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            byte[] buf=new byte[8192];int n;
            while((n=stream.read(buf))!=-1)bytes.write(buf,0,n);
            book=new JSONObject(bytes.toString("UTF-8"));
            JSONArray questions=book.getJSONArray("questions");
            for(int i=0;i<questions.length();i++)all.add(questions.getJSONObject(i));
        }catch(Exception error){body.addView(text("题库无法读取，请重新安装。",16,INK));return;}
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
        show(q);
    }
    void show(JSONObject item){
        hideKeyboard();q=item;
        prefs.edit().putString("last",id()).putString("filter",filter).putString("term",term).apply();
        int index=queue.indexOf(q);
        top.removeAllViews();footer.removeAllViews();body.removeAllViews();
        TextView catalog=button("☰ 选题",this::choose);style(catalog,0xff27445d,PAPER);
        add(top,catalog,1.1f);
        TextView date=text(q.optString("paper")+" · 第"+q.optInt("number")+"题",14,PAPER);
        date.setGravity(Gravity.CENTER);add(top,date,2.7f);
        TextView ai=button("AI 助教",()->tutor.open(q));style(ai,0xff27445d,0xff79f2d9);add(top,ai,1.2f);
        TextView title=text(q.optString("title"),18,INK);title.setTypeface(Typeface.DEFAULT_BOLD);body.addView(title);
        HorizontalScrollView tags=new HorizontalScrollView(this);
        LinearLayout chips=box(true);
        JSONArray topics=q.optJSONArray("topics");
        for(int i=0;i<topics.length();i++){
            final String topic=topics.optString(i);
            TextView chip=text(topic,12,TEAL);chip.setBackground(fill(SOFT,5));
            chip.setOnClickListener(v->chooser(topic,""));chips.addView(chip);chips.addView(new Space(this),dp(5),1);
        }
        tags.addView(chips);body.addView(tags);space(body,5);
        blocks(body,q.optJSONArray("statement"));
        space(body,8);
        if(q.optInt("number")==15)draft();else choices();
        LinearLayout marks=box(true);
        flag=button("",()->mark("review"));learned=button("",()->mark("done"));
        add(marks,flag,1);add(marks,learned,1);body.addView(marks);updateMarks();
        fold("参考答案","answer");fold("逐步执行","trace");fold("教学解析","explanation");fold("原题解析","original");
        body.addView(button("题目来源与许可",this::credits));
        TextView prev=button("‹ 上一题",()->show(queue.get(index-1)));
        TextView next=button("下一题 ›",()->show(queue.get(index+1)));
        style(next,TEAL,PAPER);
        if(index==0){prev.setEnabled(false);prev.setAlpha(.35f);}
        if(index==queue.size()-1){next.setEnabled(false);next.setAlpha(.35f);}
        add(footer,prev,1);
        TextView progress=button((index+1)+" / "+queue.size()+" · "+(filter.isEmpty()?(term.isEmpty()?"全部":"搜索"):filter),this::choose);
        progress.setMaxLines(1);progress.setEllipsize(TextUtils.TruncateAt.END);progress.setTextSize(12);
        style(progress,PAPER,MUTED);add(footer,progress,1.45f);add(footer,next,1);
        reader.scrollTo(0,0);
    }
    void credits(){
        new AlertDialog.Builder(this).setTitle("来源与许可").setMessage(book.optString("credits")+"\n\n"+q.optString("url")+
            "\n\n自有代码采用 MIT。试题、配图和原解析保留原权利。\n\n"+book.optString("license"))
            .setPositiveButton("关闭",null).show();
    }
    void updateMarks(){
        boolean review="review".equals(state(q)),done="done".equals(state(q));
        flag.setText(review?"★ 已加入复习":"☆ 待复习");learned.setText(done?"✓ 已掌握":"标记掌握");
        style(flag,review?0xffffefdb:BG,review?GOLD:MUTED);style(learned,done?SOFT:BG,done?TEAL:MUTED);
    }
    void mark(String s){save(id()+".state",s.equals(state(q))?"":s);updateMarks();}
    void draft(){
        String key=id()+".draft";
        EditText v=new EditText(this);v.setHint("填写各小题答案或草稿");v.setMinLines(3);
        v.setTextSize(15);v.setGravity(Gravity.TOP);v.setText(prefs.getString(key,""));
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
                style(v,active?(checked&&!right?0xffb54833:TEAL):BG,active?PAPER:INK);
            }
            feedback.setText(checked?(right?"回答正确":"回答有误，已加入复习"):"");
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
        });style(check,INK,PAPER);add(row,check,1.5f);refresh.run();
    }
    void fold(String name,String key){
        LinearLayout section=box(false);section.setVisibility(View.GONE);
        TextView toggle=button("＋  "+name,()->{});
        toggle.setGravity(Gravity.CENTER_VERTICAL);toggle.setPadding(dp(12),0,0,0);
        toggle.setOnClickListener(v->{
            boolean open=section.getVisibility()==View.GONE;
            if(open&&section.getChildCount()==0){
                if("answer".equals(key))section.addView(text(q.optString(key),16,TEAL));
                else if("trace".equals(key))trace(section,q.optJSONObject(key));
                else blocks(section,q.optJSONArray(key));
            }
            toggle.setText((open?"－  ":"＋  ")+name);
            section.setVisibility(open?View.VISIBLE:View.GONE);
        });
        space(body,6);body.addView(toggle);body.addView(section);
    }
    void blocks(LinearLayout dest,JSONArray blocks){
        for(int i=0;i<blocks.length();i++){
            JSONArray block=blocks.optJSONArray(i);
            String kind=block.optString(0),s=block.optString(1);
            if("table".equals(kind)){table(dest,block.optJSONArray(1));continue;}
            if("image".equals(kind)){
                try(InputStream stream=getAssets().open(s)){
                    Bitmap bitmap=BitmapFactory.decodeStream(stream);
                    ImageView picture=new ImageView(this);picture.setImageBitmap(bitmap);
                    picture.setAdjustViewBounds(true);picture.setContentDescription("题图，点击放大");
                    picture.setOnClickListener(view->zoom(bitmap));dest.addView(picture,MATCH_PARENT,WRAP_CONTENT);
                }catch(IOException error){dest.addView(text("题图加载失败",14,GOLD));}
                continue;
            }
            if("code".equals(kind)){
                HorizontalScrollView strip=new HorizontalScrollView(this);strip.setBackground(fill(INK,9));
                TextView code=text(s,14,0xffedfff9);code.setTypeface(Typeface.MONOSPACE);
                code.setTextIsSelectable(true);code.setPadding(dp(12),dp(10),dp(12),dp(10));
                strip.addView(code);dest.addView(strip);space(dest,4);continue;
            }
            boolean heading="heading".equals(kind);
            TextView v=text(s,heading?16:15,heading?TEAL:INK);
            if(heading)v.setTypeface(Typeface.DEFAULT_BOLD);
            v.setTextIsSelectable(true);dest.addView(v);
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
                add(row,text(columns.optString(i),13,MUTED),1);add(row,text(cells.optString(i),15,INK),1.7f);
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
            String content=item.optString("id")+item.optString("title")+topics+item.optString("paper")+item.optString("search");
            if(!search.isEmpty()&&!content.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT)))continue;
            if(group.isEmpty()||group.equals("全部")||group.equals(item.optString("type"))
                ||group.equals(item.optString("paper"))||group.equals(item.optString("date").substring(0,4))
                ||topics.contains(JSONObject.quote(group))
                ||(group.equals("待复习")&&"review".equals(state(item)))
                ||(group.equals("已掌握")&&"done".equals(state(item))))result.add(item);
        }
        return result;
    }
    Dialog sheet(LinearLayout panel){
        Dialog d=new Dialog(this);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window window=d.getWindow();window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        panel.setBackground(fill(PAPER,16));panel.setPadding(dp(10),dp(10),dp(10),dp(8));
        d.setContentView(panel);window.setGravity(Gravity.BOTTOM);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        d.setCanceledOnTouchOutside(true);d.show();
        window.setLayout(MATCH_PARENT,(int)(getResources().getDisplayMetrics().heightPixels*.81));return d;
    }
    void choose(){chooser(filter,term);}
    void chooser(String initial,String search){
        LinearLayout panel=box(false);Dialog dialog=sheet(panel);
        LinearLayout head=box(true);panel.addView(head);
        EditText query=new EditText(this);query.setSingleLine(true);query.setTextSize(15);
        query.setHint("题号、算法、题干关键词");query.setText(search);add(head,query,3);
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
            if(group[0].isEmpty()&&keyword.isEmpty()){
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
                    String status=state(item);
                    TextView cell=button(item.optString("label"),()->{
                        dialog.dismiss();
                        if(q==item&&filter.isEmpty()&&term.isEmpty())return;
                        filter=term="";queue.clear();queue.addAll(results);show(item);
                    });
                    cell.setTextSize(12);cell.setPadding(dp(1),0,dp(1),0);
                    cell.setContentDescription(item.optString("paper")+" 第"+item.optInt("number")+"题 "+item.optString("title"));
                    if(item==q)style(cell,TEAL,PAPER);
                    else if("review".equals(status))style(cell,0xffffefdb,GOLD);
                    else if("done".equals(status))style(cell,SOFT,TEAL);
                    add(line,cell,1);
                }
                scroller.scrollTo(0,0);
                return;
            }
            for(JSONObject item:results){
                String status=state(item);
                LinearLayout row=box(true);
                row.setBackgroundColor(item==q?SOFT:list.getChildCount()%2==0?BG:PAPER);
                String date=item.optString("date");
                TextView meta=text(date.substring(0,4)+"."+date.substring(4)+"\n第 "+item.optInt("number")+" 题",12,MUTED);
                add(row,meta,1.1f);add(row,text(item.optString("title"),14,INK),3.2f);
                add(row,text("review".equals(status)?"★":"done".equals(status)?"✓":"",16,
                    "review".equals(status)?GOLD:TEAL),.4f);
                row.setOnClickListener(v->{
                    dialog.dismiss();
                    if(item==q&&filter.equals(group[0])&&term.equals(keyword))return;
                    filter=group[0];term=keyword;queue.clear();queue.addAll(results);show(item);
                });
                list.addView(row);
            }
            scroller.scrollTo(0,0);
        };
        Set<String> topics=new LinkedHashSet<>(),dates=new LinkedHashSet<>(Arrays.asList("2026","2025","2024","2023"));
        for(JSONObject item:all){
            dates.add(item.optString("paper"));JSONArray ts=item.optJSONArray("topics");
            for(int j=0;j<ts.length();j++)topics.add(ts.optString(j));
        }
        add(filters,button("全部",()->{group[0]="";query.setText("");refresh.run();}),1);
        add(filters,button("考次",()->options(dates,group,refresh)),1);
        add(filters,button("专题",()->options(topics,group,refresh)),1);
        add(filters,button("题型",()->options(Arrays.asList("选择题","非选择题","已掌握"),group,refresh)),1);
        add(filters,button("待复习",()->{group[0]="待复习";refresh.run();}),1.3f);
        watch(query,new Change(){public void afterTextChanged(Editable s){refresh.run();}});
        refresh.run();
    }
    void options(Collection<String> names,String[] group,Runnable refresh){
        String[] labels=names.toArray(new String[0]);
        new AlertDialog.Builder(this).setItems(labels,(d,i)->{group[0]=labels[i];refresh.run();}).show();
    }
    @Override protected void onDestroy(){if(tutor!=null)tutor.stop();super.onDestroy();}
}
