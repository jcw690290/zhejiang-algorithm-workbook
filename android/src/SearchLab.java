package com.jcw690290.zjalgorithm;

import android.view.*;
import android.widget.*;
import java.util.*;
import static com.jcw690290.zjalgorithm.MainActivity.*;
import static com.jcw690290.zjalgorithm.SearchTrace.Mode.*;

final class SearchLab {
    private static final int[] STANDARD={7,12,24,36,55,78,83}, TIES={2,4,4,4,7,9};
    private static final class Example {
        final String label;
        final SearchTrace.Mode mode;
        final int[] data;
        Example(String label,SearchTrace.Mode mode,int[] data){
            this.label=label;this.mode=mode;this.data=data;
        }
    }
    private final List<Example> examples=new ArrayList<>();
    private final MainActivity a;
    private final LinearLayout grid,targets;
    private final TextView heading,trail,note,position,back,next,play,goal;
    private final List<TextView> tabs=new ArrayList<>();
    private int key,selected,step;
    private int[] shortcuts;
    private SearchTrace trace;
    private boolean playing;
    private void add(String label,SearchTrace.Mode mode,int... data){examples.add(new Example(label,mode,data));}
    private void cases(int lesson){
        shortcuts=new int[0];
        switch(lesson){
            case 0:
                key=78;shortcuts=new int[]{78,7,77};
                add("顺序",SCAN,STANDARD);add("对分",FIND,STANDARD);
                add("乱序误删",FIND,78,12,24,36,55,7,83);break;
            case 1:
                key=55;shortcuts=new int[]{55,56};
                add("闭区间",FIND,STANDARD);add("漏最后一格",SKIP,STANDARD);break;
            case 2:
                key=78;shortcuts=new int[]{78,7,83,84,13};add("单侧计数",FIND,STANDARD);break;
            case 3:
                key=28;shortcuts=new int[]{28,12,22,27};
                add("九个数",FIND,6,12,15,18,22,25,28,35,46);
                add("加上 58",FIND,6,12,15,18,22,25,28,35,46,58);break;
            case 4:
                key=4;shortcuts=new int[]{4,5};
                add("任意一个",FIND,TIES);add("第一个",FIRST,TIES);add("最后一个",LAST,TIES);break;
            case 5:
                key=4;shortcuts=new int[]{4,5,10};add("首个 ≥",LOWER,TIES);add("首个 >",UPPER,TIES);break;
            case 6:
                key=4;shortcuts=new int[]{4,5,1,10};add("两条边界",COUNT,TIES);add("全相同",COUNT,4,4,4,4);break;
            case 7:
                key=177;shortcuts=new int[]{177,161,180};
                int[] scores={198,185,183,182,182,177,177,176,175,163,161,161};
                add("降序找最右",DESC,scores);add("命中即停",DESC_ANY,scores);break;
            case 8:
                key=19;shortcuts=new int[]{19,20,18};
                add("A",NEAR,16,19,18,22,20,29,25);add("B",NEAR,16,19,20,18,22,25,29);
                add("C",NEAR,18,16,19,20,22,29,25);add("D",NEAR,18,16,20,19,25,22,29);break;
            case 9:
                key=7;shortcuts=new int[]{7,9,3};add("错误取左中点",STUCK,4,9);add("正确取右中点",RIGHT,4,9);break;
            case 10:
                key=2;shortcuts=new int[]{1,2,3,4};add("最小日额度",LIMIT,4,5,6,7,8,9,10);break;
            case 11:
                add("单峰",PEAK,1,4,7,12,10,6,2);add("双峰反例",PEAK,1,9,2,3,4,5,1);add("单元素",PEAK,8);break;
            case 12:
                key=3;shortcuts=new int[]{3,9,13,6};add("左段有序",ROTATE,7,9,11,13,1,3,5);
                add("右段有序",ROTATE,11,13,1,3,5,7,9);add("重复反例",ROTATE,1,3,1,1,1);break;
            default:throw new IllegalArgumentException();
        }
    }
    SearchLab(MainActivity activity,LinearLayout dest,int index){
        a=activity;cases(index);
        LinearLayout panel=a.card(dest,false,BG,9),modes=a.box(true);panel.addView(modes);
        for(int i=0;i<examples.size();i++){
            int k=i;TextView tab=a.button(examples.get(i).label,()->{selected=k;reset();});
            tab.setTextSize(13);tabs.add(tab);a.add(modes,tab,1);
        }
        goal=a.bold("",14,INK);panel.addView(goal);
        targets=a.box(true);panel.addView(targets);
        grid=a.box(false);panel.addView(grid);
        panel.addView(a.text("紫色为本轮检查，浅紫为候选，灰色已排除",12,MUTED));
        trail=a.text("",13,TEAL);panel.addView(trail);
        heading=a.bold("",14,INK);panel.addView(heading);
        note=a.text("",15,INK);note.setMinLines(3);panel.addView(note);
        position=a.text("",13,MUTED);panel.addView(position);
        LinearLayout controls=a.box(true);panel.addView(controls);
        a.add(controls,a.button("重置",this::reset),1);
        back=a.button("上一步",()->{pause();show(step-1);});a.add(controls,back,1.3f);
        play=a.button("播放",this::toggle);a.add(controls,play,1);
        next=a.button("下一步",()->{pause();show(step+1);});a.style(next,TEAL,PAPER);a.add(controls,next,1.3f);
        play.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){}
            public void onViewDetachedFromWindow(View v){pause();}
        });
        reset();
    }
    private final Runnable advance=new Runnable(){
        public void run(){
            if(!playing)return;
            show(step+1);
            if(step+1==trace.frames.size())pause();
            else play.postDelayed(this,2400);
        }
    };
    private void pause(){play.removeCallbacks(advance);playing=false;play.setText("播放");}
    private void toggle(){
        if(playing){pause();return;}
        if(step+1==trace.frames.size())show(0);
        playing=true;play.setText("暂停");play.postDelayed(advance,2200);
    }
    private void changeKey(){
        pause();
        EditText input=new EditText(a);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        input.setText(Integer.toString(key));input.selectAll();
        input.setSingleLine(true);
        LinearLayout wrapper=a.box(false);
        wrapper.setPadding(a.dp(22),0,a.dp(22),0);wrapper.addView(input);
        a.rounded(new android.app.AlertDialog.Builder(a).setTitle("查找哪个整数？")
            .setView(wrapper).setNegativeButton("取消",null).setPositiveButton("开始", (d,i)->{
                try{key=Integer.parseInt(input.getText().toString().trim());reset();}
                catch(NumberFormatException e){Toast.makeText(a,"请输入有效的 32 位整数",Toast.LENGTH_SHORT).show();}
            }));
    }
    private void reset(){
        pause();
        Example ex=examples.get(selected);
        trace=new SearchTrace(ex.mode,ex.data,key);
        for(int i=0;i<tabs.size();i++)a.style(tabs.get(i),i==selected?TEAL:PAPER,i==selected?PAPER:MUTED);
        boolean days=ex.mode==LIMIT;
        goal.setText(days?"期限 "+key+" 天  ·  下方是每天可读的页数":ex.mode==PEAK?"寻找峰顶  ·  对照相邻两格":
            "目标 "+key+"   ·   点此输入整数，或点下方数据");
        if(!days&&ex.mode!=PEAK){
            goal.setMinHeight(a.dp(42));goal.setGravity(Gravity.CENTER_VERTICAL);
            a.tap(goal,PAPER,10,this::changeKey);
        }
        targets.removeAllViews();
        for(int x:shortcuts){
            TextView v=a.button(x+(days?" 天":""),()->{key=x;reset();});
            a.style(v,x==key?SOFT:PAPER,x==key?TEAL:INK);a.add(targets,v,1);
        }
        show(0);
    }
    private void show(int at){
        if(at<0||at>=trace.frames.size())return;
        step=at;
        SearchTrace.Frame f=trace.frames.get(step);
        boolean end=step+1==trace.frames.size();
        int n=trace.data.length;
        int columns=n<=6?n:(n+1)/2;
        grid.removeAllViews();
        LinearLayout row=null;
        for(int i=0;i<n;i++){
            if(i%columns==0){row=a.box(true);grid.addView(row);}
            int value=trace.data[i];
            boolean checked=i>=f.from&&i<=f.to,active=i>=f.left&&i<=f.right;
            int color=checked?(end?(f.error?GOLD:GREEN):TEAL):active?SOFT:(dark?0xff303443:0xffe6e7ed);
            TextView cell=a.bold((f.mid==i&&trace.mode!=SCAN?"m":"")+i+"\n"+value,13,checked?PAPER:active?INK:MUTED);
            cell.setPadding(0,a.dp(6),0,a.dp(6));cell.setGravity(Gravity.CENTER);
            cell.setContentDescription("下标 "+i+"，值 "+value+(checked?"，当前检查":""));
            if(trace.mode==PEAK||trace.mode==LIMIT)cell.setBackground(a.fill(color,9));
            else a.tap(cell,color,9,()->{key=value;reset();});
            a.add(row,cell,1);
        }
        for(int i=n;i%columns!=0;i++)a.add(row,new Space(a),1);
        StringBuilder path=new StringBuilder();
        for(int i=0;i<=step;i++){
            SearchTrace.Frame frame=trace.frames.get(i);
            if(frame.mid<0)break;
            for(int k=frame.from;k<=frame.to;k++){
                if(path.length()>0)path.append(i>0&&k==frame.from?" → ":"、");
                path.append(trace.data[k]);
            }
        }
        trail.setText(path.length()==0?"无需进入循环":"检查记录   "+path);
        heading.setText(f.heading);note.setText(f.note);
        note.setTextColor(f.error?GOLD:end?GREEN:INK);
        position.setText("步骤  "+(step+1)+" / "+trace.frames.size()+(end?"":trace.mode==SCAN?"    ·    上排为下标":"    ·    上排为下标，m 是中点"));
        back.setEnabled(step>0);next.setEnabled(!end);back.setAlpha(step>0?1:.4f);next.setAlpha(end?.4f:1);
    }
}
