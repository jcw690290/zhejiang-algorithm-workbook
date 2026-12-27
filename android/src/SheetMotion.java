package com.jcw690290.zjalgorithm;

/** Positions are distances from the top of the usable window, in pixels. */
final class SheetMotion {
    static int half(int height,int minimum){
        return Math.max(0,Math.min(Math.round(height*.48f),height-minimum));
    }

    static int target(int y,int half,int height,float velocity,float fling,boolean fromFull){
        if(velocity < -fling)return y>half+height*.12f?half:0;
        if(velocity > fling)return fromFull&&half>0&&y<half+height*.12f?half:height;
        if(y>half+(height-half)*.32f)return height;
        return y<half*.5f?0:half;
    }
}
