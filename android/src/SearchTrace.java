package com.jcw690290.zjalgorithm;

import java.util.*;

final class SearchTrace {
    enum Mode {SCAN, FIND, SKIP, FIRST, LAST, LOWER, UPPER, COUNT, DESC, DESC_ANY,
        NEAR, STUCK, RIGHT, LIMIT, PEAK, ROTATE}
    static final class Frame {
        final int left,right,mid,from,to;
        final String heading,note;
        final boolean error;
        Frame(int l,int r,int m,int first,int last,String title,String text,boolean warn){
            left=l;right=r;mid=m;from=first;to=last;heading=title;note=text;error=warn;
        }
    }
    final List<Frame> frames=new ArrayList<>();
    final int[] data;
    final int key;
    final Mode mode;
    int rounds,moves,result=-1;
    boolean failed;

    SearchTrace(Mode mode,int[] a,int key){
        this.mode=mode;this.data=a;this.key=key;
        switch(mode){
            case LOWER:case UPPER:case COUNT:
                int lo=mode==Mode.UPPER?-1:boundary(false);
                int hi=mode==Mode.LOWER?-1:boundary(true);
                if(mode==Mode.COUNT){
                    result=hi-lo;
                    finish(lo,hi-1,"lo = "+lo+"，hi = "+hi+"。共有 "+hi+" − "+lo+" = "+result+" 个 "+key+"。");
                }else{
                    result=lo>=0?lo:hi;
                    finish(result,result,"分界位置为 "+result+"。"+(result==a.length?"插在末尾，不能再读这一格。":
                        "这里的值为 "+a[result]+"。"));
                }
                break;
            case RIGHT:case STUCK:case LIMIT:case PEAK:converge();break;
            default:exact();
        }
    }
    private void finish(int first,int last,String text){
        frames.add(new Frame(0,-1,-1,first,last,"结束   ·   共 "+rounds+" 轮",text,failed));
    }
    private int boundary(boolean strict){
        int l=0,r=data.length;
        while(l<r){
            int m=(l+r)/2,v=data[m];
            boolean reject=strict?v<=key:v<key;
            rounds++;
            frames.add(new Frame(l,r-1,m,m,m,(strict?"首个 > ":"首个 ≥ ")+key+"    ["+l+", "+r+")    m = "+m,
                v+(reject?" 不够大，连同左侧排除。L = "+(m+1):" 合格，分界最晚在这里。R = "+m),false));
            if(reject)l=m+1;else r=m;
        }
        return l;
    }
    private void exact(){
        boolean scan=mode==Mode.SCAN,desc=mode==Mode.DESC||mode==Mode.DESC_ANY;
        int l=0,r=data.length-1;
        while(mode==Mode.SKIP?l<r:l<=r){
            int m=scan?l:(l+r)/2,v=data[m],first=m,last=m;
            int oldL=l,oldR=r;
            rounds++;
            String note="";
            if(mode==Mode.NEAR){
                first=Math.max(l,m-1);last=Math.min(r,m+1);
                StringBuilder checked=new StringBuilder();
                for(int k=first;k<=last;k++){
                    if(checked.length()>0)checked.append("、");
                    checked.append(data[k]);
                    if(data[k]==key){result=k;last=k;break;}
                }
                note="依次查 "+checked+"。";
            }else if(v==key)result=m;
            boolean stop=false;
            if(v==key&&(mode==Mode.FIRST||mode==Mode.LAST||mode==Mode.DESC)){
                note="命中，先记下标 "+m+"。";
                if(mode==Mode.FIRST){r=m-1;note+="继续向左。";}
                else{l=m+1;moves++;note+="继续向右。";}
            }else if(v==key||(mode==Mode.NEAR&&result!=-1)){
                stop=true;note+="命中下标 "+result+"，立即返回。";
            }else if(scan){
                l++;note=v+" 不等于 "+key+"，继续往后。";
            }else if(mode==Mode.ROTATE){
                boolean leftSorted=data[l]<=v;
                boolean keepLeft=leftSorted?data[l]<=key&&key<v:!(v<key&&key<=data[r]);
                note=(leftSorted?"程序判断左段有序。":"程序判断右段有序。")+(keepLeft?"往左找。":"往右找。");
                if(keepLeft)r=m-1;else l=m+1;
            }else{
                boolean right=desc?v>key:v<key;
                int delta=mode==Mode.NEAR?2:1;
                note+=v+(v>key?" > ":" < ")+key+(right?"，往右找。":"，往左找。");
                if(right){l=m+delta;moves++;}else r=m-delta;
            }
            if(!stop)note+=" 下一轮 ["+l+", "+r+"]。";
            if(mode==Mode.FIRST||mode==Mode.LAST||mode==Mode.DESC)note+=" 便签 "+result+"。";
            String title=scan?"下标 "+m:"["+oldL+", "+oldR+"]   m = "+m;
            if(mode==Mode.FIND)title+="   右移 "+moves+" 次";
            frames.add(new Frame(oldL,oldR,m,first,last,"第 "+rounds+" 轮   "+title,note,false));
            if(stop)break;
        }
        int actual=-1;
        for(int i=0;i<data.length;i++)if(data[i]==key){actual=i;break;}
        failed=result==-1&&actual!=-1;
        String message=failed?"程序返回 -1，但下标 "+actual+" 就是 "+key+"。回看它在哪一步被漏掉。":
            result<0?"返回 -1。顺序复核也没有找到 "+key+"。":"返回下标 "+result+"，值为 "+key+"。";
        if(mode==Mode.FIND)message+=" L 右移 "+moves+" 次。";
        if(mode==Mode.SKIP&&l==r)message+=" L = R = "+l+"，这一格没有检查。";
        finish(failed?actual:result,failed?actual:result,message);
    }
    private void converge(){
        int l=0,r=data.length-1;
        boolean floor=mode==Mode.RIGHT||mode==Mode.STUCK;
        if(floor&&(data.length==0||data[0]>key)){
            finish(-1,-1,"没有合格位置，返回 -1。");return;
        }
        while(l<r){
            int m=(l+r+(mode==Mode.RIGHT?1:0))/2,v=data[m];
            int oldL=l,oldR=r;
            String note;
            rounds++;
            if(floor){
                if(v<=key){l=m;note=v+" 合格，保留它，L = "+m+"。";}
                else{r=m-1;note=v+" 太大，R = "+r+"。";}
            }else if(mode==Mode.PEAK){
                if(v<data[m+1]){l=m+1;note=v+" < "+data[m+1]+"，还在上坡，L = "+l+"。";}
                else{r=m;note=v+" > "+data[m+1]+"，中点可能就是峰顶，R = "+r+"。";}
            }else{
                int days=1,used=0;
                for(int pages:new int[]{3,2,4,1}){
                    if(used+pages>v){days++;used=0;}
                    used+=pages;
                }
                note="每天 "+v+" 页，需要 "+days+" 天。";
                if(days<=key){r=m;note+="够用，试试更小的额度。";}
                else{l=m+1;note+="超时了，必须加大额度。";}
            }
            failed=l==oldL&&r==oldR;
            frames.add(new Frame(oldL,oldR,m,m,mode==Mode.PEAK?m+1:m,
                "["+oldL+", "+oldR+"]   m = "+m,note+(failed?" 两端都没变！":" 剩 ["+l+", "+r+"]。"),failed));
            if(failed){finish(l,r,"同一个区间会反复出现，演示已停止。试试改用偏右中点。");return;}
        }
        result=l;
        String note="返回下标 "+l+"，值为 "+data[l]+"。";
        if(mode==Mode.LIMIT){result=data[l];note="最小日额度为 "+result+" 页。";}
        if(mode==Mode.PEAK)for(int v:data)if(v>data[l]){
            failed=true;note+="但表里还有更高的 "+v+"。单峰条件不成立。";break;
        }
        finish(l,l,note);
    }
}
