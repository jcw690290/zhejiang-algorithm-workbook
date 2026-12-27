package com.jcw690290.zjalgorithm;

import android.animation.ValueAnimator;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import static android.view.ViewGroup.LayoutParams.*;

/** A stationary window keeps touch coordinates stable as the bottom panel moves. */
final class TutorSheet extends FrameLayout implements View.OnTouchListener {
    final Dialog dialog;
    private final LinearLayout panel;
    private final int minimum,slop,fling;
    private int height,half,offset,start;
    private boolean full,dragging;
    private float down;
    private ValueAnimator motion;
    private VelocityTracker tracker;

    TutorSheet(MainActivity a,LinearLayout content){
        super(a);
        minimum=a.dp(360);
        slop=ViewConfiguration.get(a).getScaledTouchSlop();
        fling=a.dp(820);
        dialog=new Dialog(a);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window window=dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE |
            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        window.setDimAmount(.32f);
        dialog.setContentView(this,new FrameLayout.LayoutParams(MATCH_PARENT,MATCH_PARENT));
        window.setLayout(MATCH_PARENT,MATCH_PARENT);
        setOnClickListener(v->dialog.dismiss());
        panel=content;
        panel.setClickable(true);
        panel.setFocusableInTouchMode(true);
        panel.setBackground(a.fill(MainActivity.PAPER,22));
        panel.setPadding(a.dp(12),0,a.dp(12),a.dp(8));
        addView(panel,new LayoutParams(MATCH_PARENT,MATCH_PARENT,Gravity.BOTTOM));
        FrameLayout handle=new FrameLayout(a);
        View bar=new View(a);bar.setBackground(a.fill(0xffc2c3d0,3));
        handle.addView(bar,new LayoutParams(a.dp(46),a.dp(5),Gravity.CENTER));
        panel.addView(handle,MATCH_PARENT,a.dp(38));
        handle.setContentDescription("展开或缩小助教面板");
        handle.setOnClickListener(v->settle(full?half:0));
        handle.setOnTouchListener(this);
    }
    void show(){
        dialog.show();
        dialog.getWindow().setLayout(MATCH_PARENT,MATCH_PARENT);
    }
    void expand(){if(!full&&!dragging)settle(0);}

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int available=MeasureSpec.getSize(heightSpec);
        if(height!=available){
            stopAnimation();
            height=available;
            half=SheetMotion.half(height,minimum);
            offset=full?0:half;
        }
        // Below the lower stop slide the whole panel out, preserving input layout.
        panel.getLayoutParams().height=height-Math.min(half,offset);
        panel.setTranslationY(Math.max(0,offset-half));
        super.onMeasure(widthSpec,heightSpec);
    }
    private void move(int y){
        offset=Math.max(0,Math.min(height,y));
        requestLayout();
    }
    private void stopAnimation(){
        if(motion!=null){motion.cancel();motion=null;}
    }
    private void settle(int target){
        stopAnimation();
        boolean hide=target==height&&height>0;
        full=target==0;
        if(target==offset){
            if(hide)dialog.dismiss();
            return;
        }
        motion=ValueAnimator.ofInt(offset,target);
        motion.setDuration(150+Math.abs(target-offset)*140/Math.max(1,height));
        motion.setInterpolator(new DecelerateInterpolator(1.6f));
        motion.addUpdateListener(anim->{
            move((Integer)anim.getAnimatedValue());
            if(hide&&anim.getAnimatedFraction()>=1f)dialog.dismiss();
        });
        motion.start();
    }
    private void clearTouch(){
        if(tracker!=null){tracker.recycle();tracker=null;}
        dragging=false;
    }
    @Override protected void onDetachedFromWindow(){
        stopAnimation();clearTouch();
        offset=full?0:half;
        super.onDetachedFromWindow();
    }
    @Override public boolean onTouch(View view,MotionEvent event){
        int action=event.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            stopAnimation();clearTouch();
            tracker=VelocityTracker.obtain();
            down=event.getRawY();start=offset;
        }
        if(tracker==null)return true;
        if(action==MotionEvent.ACTION_CANCEL||event.getPointerCount()>1){
            clearTouch();settle(full?0:half);return true;
        }
        // Local coordinates shift with the handle. Compute velocity in screen space.
        MotionEvent raw=MotionEvent.obtain(event);
        raw.offsetLocation(0,event.getRawY()-event.getY());
        tracker.addMovement(raw);raw.recycle();
        float dy=event.getRawY()-down;
        if(Math.abs(dy)>slop)dragging=true;
        if(dragging)move(start+Math.round(dy));
        if(action==MotionEvent.ACTION_UP){
            if(!dragging)view.performClick();
            else{
                tracker.computeCurrentVelocity(1000);
                settle(SheetMotion.target(offset,half,height,tracker.getYVelocity(),fling,full));
            }
            clearTouch();
        }
        return true;
    }
}
