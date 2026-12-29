package com.jcw690290.zjalgorithm;

import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;
import static com.jcw690290.zjalgorithm.MainActivity.*;

final class TreeLab {
    private final MainActivity app;
    private final LinearLayout options,boards,reports;
    private final TextView play,back,next,goal;
    private TextView lowerBack,lowerNext;
    private final List<Diagram> diagrams=new ArrayList<>();
    private final boolean january,bst;
    private boolean upper,playing;
    private int count,target,compare,order,step,steps;
    private static final int[][] ORDERS={TreeTrace.MIXED,TreeTrace.BALANCED,TreeTrace.JAN};
    private static final String[] NAMES={"混合插入","先插中间","升序插入"};
    TreeLab(MainActivity activity,LinearLayout parent,int lesson){
        app=activity;
        bst=lesson>=8;
        january=lesson==0||lesson==2||bst;
        count=new int[]{7,6,7,4,9,9,8,4,7,7}[lesson];
        target=new int[]{55,15,78,13,27,28,46,18,55,83}[lesson];
        compare=lesson==1?1:lesson==5?2:0;
        order=lesson==9?1:0;
        LinearLayout panel=app.card(parent,false,BG,8);
        options=app.box(false);panel.addView(options);
        goal=app.button("",this::input);app.style(goal,SOFT,TEAL);panel.addView(goal);
        panel.addView(app.text("点数字换目标，点空心方块试一次失败。宽图可横滑。",12,MUTED));
        LinearLayout controls=app.box(true);panel.addView(controls);
        app.add(controls,app.button("重来",()->move(0)),1);
        back=app.button("上一步",()->move(step-1));app.add(controls,back,1.3f);
        play=app.button("播放",this::toggle);app.add(controls,play,1);
        next=app.button("下一步",()->move(step+1));app.style(next,TEAL,PAPER);app.add(controls,next,1.3f);
        reports=app.box(false);panel.addView(reports);
        boards=app.box(false);panel.addView(boards);
        panel.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View view){}
            public void onViewDetachedFromWindow(View view){pause();}
        });
        reset();
    }
    private void input(){
        pause();
        EditText field=new EditText(app);
        field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        field.setSingleLine(true);field.setText(""+target);field.selectAll();
        LinearLayout wrapper=app.box(false);wrapper.setPadding(app.dp(22),0,app.dp(22),0);wrapper.addView(field);
        app.rounded(new android.app.AlertDialog.Builder(app).setTitle("查找哪个整数？")
            .setView(wrapper).setNegativeButton("取消",null).setPositiveButton("查找",(dialog,which)->{
                try{target=Integer.parseInt(field.getText().toString().trim());reset();}
                catch(NumberFormatException error){Toast.makeText(app,"请输入有效的 32 位整数",Toast.LENGTH_SHORT).show();}
            }));
    }
    private void choice(LinearLayout row,String label,boolean selected,Runnable action){
        TextView button=app.button(label,()->{action.run();reset();});button.setTextSize(13);
        app.style(button,selected?TEAL:PAPER,selected?PAPER:INK);app.add(row,button,1);
    }
    private void reset(){
        pause();options.removeAllViews();reports.removeAllViews();boards.removeAllViews();diagrams.clear();steps=0;
        goal.setText("查找  "+target+"    ·    点此改目标");
        LinearLayout first=app.box(true);options.addView(first);
        if(bst){
            for(int index=0;index<ORDERS.length;index++){
                int pick=index;
                choice(first,NAMES[index],order==index,()->order=pick);
            }
            insertion(order);
            insertion(order==2?1:2);
        }else{
            if(!january){
                TextView minus=app.button("−",()->{count--;reset();});
                minus.setEnabled(count>1);first.addView(minus,app.dp(46),WRAP_CONTENT);
                TextView size=app.bold(count+" 个数",14,INK);size.setGravity(Gravity.CENTER);app.add(first,size,1);
                TextView plus=app.button("＋",()->{count++;reset();});
                plus.setEnabled(count<TreeTrace.MAX);first.addView(plus,app.dp(46),WRAP_CONTENT);
                first=app.box(true);options.addView(first);
            }
            choice(first,"左中点",!upper,()->upper=false);
            choice(first,"右中点",upper,()->upper=true);
            LinearLayout modes=app.box(true);options.addView(modes);
            choice(modes,"单棵树",compare==0,()->compare=0);
            choice(modes,"比中点",compare==1,()->compare=1);
            if(!january)choice(modes,"比长度",compare==2,()->compare=2);
            binary(count,upper);
            if(compare==1)binary(count,!upper);
            if(compare==2)binary(count==TreeTrace.MAX?count-1:count+1,upper);
        }
        if(diagrams.size()>1){
            LinearLayout controls=app.box(true);boards.addView(controls);
            lowerBack=app.button("‹  上一步",()->move(step-1));app.add(controls,lowerBack,1);
            app.add(controls,app.button("回到起点",()->move(0)),1);
            lowerNext=app.button("下一步  ›",()->move(step+1));app.add(controls,lowerNext,1);
        }else{
            lowerBack=lowerNext=null;
        }
        show(0);
    }
    private void insertion(int index){
        addTree(NAMES[index],NAMES[index]+"  "+Arrays.toString(ORDERS[index]),
            new TreeTrace(TreeTrace.JAN,target,false,ORDERS[index]));
    }
    private void binary(int size,boolean right){
        String mid=right?"右中点":"左中点";
        addTree(compare==1?mid:size+" 个数",size+" 个数   ·   "+mid,
            new TreeTrace(january?TreeTrace.JAN:TreeTrace.june(size),target,right));
    }
    private void addTree(String hint,String label,TreeTrace trace){
        steps=Math.max(steps,trace.path.size());
        app.space(boards,6);
        LinearLayout block=app.card(boards,false,PAPER,6);
        boolean comparing=bst||compare!=0;
        String name=diagrams.isEmpty()?"上图":"下图";
        block.addView(app.bold((comparing?name+"   ·   ":"")+label,14,INK));
        TextView report=app.text("",14,TEAL);report.setMinLines(3);
        if(comparing){
            LinearLayout line=app.box(true);reports.addView(line);
            line.addView(app.bold(name+"\n"+hint,12,MUTED));app.add(line,report,1);
        }else block.addView(report);
        HorizontalScrollView strip=new HorizontalScrollView(app);strip.setFillViewport(true);
        Diagram diagram=new Diagram(trace,strip,report);
        strip.addView(diagram,WRAP_CONTENT,app.dp(42*(trace.height+1)));
        block.addView(strip);diagrams.add(diagram);
        block.addView(app.text("最多 "+trace.height+" 轮    ·    "+(trace.data.length+1)+" 个空位\n等概率平均轮数    命中 "+
            trace.successSum+"/"+trace.data.length+"    失败 "+trace.failureSum+"/"+(trace.data.length+1),12,MUTED));
    }
    private void move(int position){pause();show(position);}
    private void show(int position){
        step=Math.min(steps-1,Math.max(0,position));
        for(Diagram diagram:diagrams)diagram.highlight();
        back.setEnabled(step>0);back.setAlpha(step>0?1:.4f);
        next.setEnabled(step+1<steps);next.setAlpha(next.isEnabled()?1:.4f);
        if(lowerBack!=null){
            lowerBack.setEnabled(back.isEnabled());lowerBack.setAlpha(back.getAlpha());
            lowerNext.setEnabled(next.isEnabled());lowerNext.setAlpha(next.getAlpha());
        }
        play.setEnabled(steps>1);play.setAlpha(steps>1?1:.4f);
    }
    private void pause(){playing=false;play.removeCallbacks(advance);play.setText("播放");}
    private final Runnable advance=new Runnable(){
        public void run(){
            if(!playing)return;
            show(step+1);
            if(step+1>=steps)pause();else play.postDelayed(this,1800);
        }
    };
    private void toggle(){
        if(playing){pause();return;}
        if(step+1>=steps)show(0);
        playing=true;play.setText("暂停");play.postDelayed(advance,1500);
    }
    private final class Diagram extends FrameLayout {
        final TreeTrace trace;
        final HorizontalScrollView strip;
        final TextView report;
        final Paint edge=new Paint(Paint.ANTI_ALIAS_FLAG);
        TreeTrace.Node current;
        Diagram(TreeTrace tree,HorizontalScrollView scroller,TextView detail){
            super(TreeLab.this.app);
            trace=tree;strip=scroller;report=detail;
            setMinimumWidth(app.dp(36+tree.data.length*29));setWillNotDraw(false);
            edge.setStrokeCap(Paint.Cap.ROUND);
            for(TreeTrace.Node node:tree.nodes){
                TextView point=app.bold(node.gap()?"□":""+tree.data[node.index],node.gap()?17:12,INK);
                point.setSingleLine(true);point.setGravity(Gravity.CENTER);point.setPadding(0,0,0,0);
                point.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,node.gap()?17:12);
                point.setContentDescription(node.gap()?"空位，"+tree.range(node):"第 "+node.level+" 层，"+tree.data[node.index]);
                point.setOnClickListener(view->{target=tree.example(node);reset();});
                addView(point,app.dp(node.gap()?28:34),app.dp(34));
            }
        }
        private int center(TreeTrace.Node node){
            float rank=node.gap()?node.low:node.index+.5f;
            return app.dp(18)+Math.round((getWidth()-app.dp(36))*rank/trace.data.length);
        }
        private int row(TreeTrace.Node node){return app.dp(21+42*(node.level-1));}
        @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
            super.onLayout(changed,left,top,right,bottom);
            for(int index=0;index<getChildCount();index++){
                TreeTrace.Node node=trace.nodes.get(index);
                View point=getChildAt(index);
                int start=center(node)-point.getMeasuredWidth()/2,above=row(node)-point.getMeasuredHeight()/2;
                point.layout(start,above,start+point.getMeasuredWidth(),above+point.getMeasuredHeight());
            }
            if(changed)follow();
        }
        private boolean visited(TreeTrace.Node node){
            return node.level<=current.level&&trace.path.get(node.level-1)==node;
        }
        private void follow(){
            int offset=center(current)-strip.getWidth()/2;
            if(step==0)strip.scrollTo(offset,0);else strip.smoothScrollTo(offset,0);
        }
        void highlight(){
            current=trace.path.get(Math.min(step,trace.path.size()-1));
            report.setText(trace.report(step));
            for(int index=0;index<getChildCount();index++){
                TreeTrace.Node node=trace.nodes.get(index);
                TextView point=(TextView)getChildAt(index);
                boolean active=node==current,seen=visited(node);
                int color=node.gap()?GOLD:trace.target==trace.data[node.index]?GREEN:TEAL;
                point.setTextColor(active?PAPER:seen?TEAL:node.gap()?MUTED:INK);
                point.setBackground(app.fill(active?color:seen?SOFT:node.gap()?PAPER:(dark?0xff35394a:0xffeef0f6),17));
            }
            if(getWidth()>0)follow();
            invalidate();
        }
        private void branch(Canvas canvas,TreeTrace.Node parent,TreeTrace.Node child){
            boolean lit=visited(child);
            edge.setColor(lit?TEAL:0xffc7cbdb);edge.setStrokeWidth(app.dp(lit?3:1));
            canvas.drawLine(center(parent),row(parent),center(child),row(child),edge);
        }
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);
            for(TreeTrace.Node node:trace.nodes)if(!node.gap()){
                branch(canvas,node,node.left);branch(canvas,node,node.right);
            }
        }
    }
}
