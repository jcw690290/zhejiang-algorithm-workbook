package com.jcw690290.zjalgorithm;

import android.graphics.*;
import android.view.*;
import org.json.*;
import java.util.*;
import static com.jcw690290.zjalgorithm.MainActivity.*;

final class InkPad extends View {
    private final Notebook notes;
    private final String id,key;
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ArrayList<Stroke> lines=new ArrayList<>();
    private float w,h,scale=1;
    private int pointer=-1;
    private Stroke current;
    boolean erase;
    private static final class Stroke {
        final JSONArray points=new JSONArray();
        final Path path=new Path();
        boolean rubber;
        void add(int x,int y){
            if(points.length()==0){path.moveTo(x,y);path.lineTo(x+.1f,y);}
            else path.lineTo(x,y);
            points.put(x).put(y);
        }
    }
    InkPad(Notebook notebook,String source){
        super(notebook.a);notes=notebook;id=source;key="ink."+id;
        setContentDescription("手写草稿，抬笔自动保存");
        pen.setStrokeJoin(Paint.Join.ROUND);pen.setStrokeCap(Paint.Cap.ROUND);
        JSONObject saved=notes.read(key);
        w=saved.optInt("width");h=saved.optInt("height");
        JSONArray strokes=saved.optJSONArray("lines");
        if(strokes!=null)for(int i=0;i<strokes.length();i++){
            JSONArray row=strokes.optJSONArray(i);
            Stroke s=new Stroke();s.rubber=row.optBoolean(0);
            for(int j=1;j+1<row.length();j+=2)s.add(row.optInt(j),row.optInt(j+1));
            lines.add(s);
        }
    }
    void undo(){if(!lines.isEmpty()){lines.remove(lines.size()-1);save();}}
    void clear(){lines.clear();w=getWidth();h=getHeight();scale=1;save();}
    private final Runnable write=this::persist;
    private boolean dirty;
    private void save(){
        invalidate();dirty=true;
        removeCallbacks(write);
        postDelayed(write,350);
    }
    @Override protected void onDetachedFromWindow(){
        removeCallbacks(write);
        if(dirty)persist();
        super.onDetachedFromWindow();
    }
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(!focus&&dirty){removeCallbacks(write);persist();}
    }
    private void persist(){
        dirty=false;
        if(lines.isEmpty()){notes.store.edit().remove(key).apply();w=getWidth();h=getHeight();scale=1;return;}
        JSONArray all=new JSONArray();
        for(Stroke s:lines){
            JSONArray row=new JSONArray().put(s.rubber);
            for(int j=0;j<s.points.length();j++)row.put(s.points.optInt(j));
            all.put(row);
        }
        try{notes.save(key,new JSONObject().put("source",id).put("width",(int)w).put("height",(int)h).put("lines",all));}
        catch(JSONException e){notes.a.tutor.toast("草稿保存失败");}
    }
    @Override protected void onSizeChanged(int width,int height,int ow,int oh){
        if(lines.isEmpty()){w=width;h=height;}
        scale=w>0&&h>0?Math.min(width/w,height/h):1;
    }
    private void drawStroke(Canvas c,Stroke s){
        pen.setColor(s.rubber?BG:INK);pen.setStrokeWidth(notes.a.dp(s.rubber?24:2));
        c.drawPath(s.path,pen);
    }
    @Override protected void onDraw(Canvas c){
        c.drawColor(PAPER);c.scale(scale,scale);
        pen.setStyle(Paint.Style.FILL);pen.setColor(BG);c.drawRect(0,0,w,h,pen);
        c.clipRect(0,0,w,h);pen.setStyle(Paint.Style.STROKE);
        for(Stroke s:lines)drawStroke(c,s);
        if(current!=null)drawStroke(c,current);
    }
    private void point(float x,float y){
        current.add(Math.round(x/scale),Math.round(y/scale));
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        int action=e.getActionMasked(),index=e.getActionIndex();
        if(action==MotionEvent.ACTION_CANCEL){pointer=-1;current=null;invalidate();return true;}
        if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN){
            int tool=e.getToolType(index);
            boolean stylus=tool==MotionEvent.TOOL_TYPE_STYLUS||tool==MotionEvent.TOOL_TYPE_ERASER;
            if(!stylus&&(pointer!=-1||notes.store.getBoolean("pen",false)))return true;
            if(e.getX(index)>w*scale||e.getY(index)>h*scale)return true;
            pointer=e.getPointerId(index);current=new Stroke();
            current.rubber=erase||tool==MotionEvent.TOOL_TYPE_ERASER;
            point(e.getX(index),e.getY(index));invalidate();
        }else if(current!=null&&action==MotionEvent.ACTION_MOVE){
            int p=e.findPointerIndex(pointer);
            if(p>=0){
                for(int i=0;i<e.getHistorySize();i++)point(e.getHistoricalX(p,i),e.getHistoricalY(p,i));
                point(e.getX(p),e.getY(p));invalidate();
            }
        }else if(current!=null&&(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP)
                &&pointer==e.getPointerId(index)){
            point(e.getX(index),e.getY(index));lines.add(current);
            current=null;pointer=-1;save();
        }
        return true;
    }
}
