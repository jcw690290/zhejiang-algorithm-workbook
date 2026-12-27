package com.jcw690290.zjalgorithm;

import java.util.ArrayList;
import java.util.List;

/** Follow each card at most once, even when a learner creates a cycle. */
final class ChainPath {
    final List<Integer> order=new ArrayList<>();
    final List<Integer> outside=new ArrayList<>();
    final int repeat;
    ChainPath(int head,int[] next){
        boolean[] seen=new boolean[next.length];
        int p=head;
        while(p!=-1&&!seen[p]){
            seen[p]=true;
            order.add(p);
            p=next[p];
        }
        repeat=p;
        for(int i=0;i<next.length;i++)if(!seen[i])outside.add(i);
    }
}
