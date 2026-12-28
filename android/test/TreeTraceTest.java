package com.jcw690290.zjalgorithm;

import java.nio.file.*;
import java.util.*;
import org.json.*;

public class TreeTraceTest {
    private static int checks;
    private static void check(boolean value){
        if(!value)throw new AssertionError("Failed at check "+checks);
        checks++;
    }
    private static void verify(TreeTrace tree){
        int size=tree.data.length,success=0,failure=0,height=0;
        Set<Integer> gaps=new TreeSet<>(),indices=new TreeSet<>();
        check(tree.nodes.size()==2*size+1);
        for(TreeTrace.Node node:tree.nodes){
            if(node.gap()){
                check(node.low==node.high+1&&gaps.add(node.low));
                failure+=node.level-1;
            }else{
                check(indices.add(node.index)&&node.low<=node.index&&node.index<=node.high);
                check(node.left.high==node.index-1&&node.left.low==node.low);
                check(node.right.low==node.index+1&&node.right.high==node.high);
                success+=node.level;height=Math.max(height,node.level);
            }
        }
        check(indices.size()==size&&gaps.size()==size+1);
        check(tree.height==height&&tree.successSum==success&&tree.failureSum==failure);
        check(failure==success+size);
    }
    private static void paths(int[] data,boolean upper){
        TreeTrace base=new TreeTrace(data,0,upper);
        verify(base);
        check(base.height==32-Integer.numberOfLeadingZeros(data.length));
        int success=0,failure=0;
        for(TreeTrace.Node node:base.nodes){
            int target=base.example(node);
            TreeTrace tree=new TreeTrace(data,target,upper);
            int low=0,high=data.length-1,visits=0,left=0,right=0;
            while(low<=high){
                int mid=(int)(upper?Math.ceil((low+high)/2.0):Math.floor((low+high)/2.0));
                TreeTrace.Node read=tree.path.get(visits++);
                check(read.index==mid&&read.low==low&&read.high==high);
                if(data[mid]==target)break;
                if(data[mid]<target){low=mid+1;right++;}
                else{high=mid-1;left++;}
            }
            check(tree.rounds()==visits);
            check(tree.report(100).contains("L 右移 "+right+"    R 左移 "+left));
            TreeTrace.Node last=tree.path.get(tree.path.size()-1);
            check(last.gap()==(low>high)&&last.index==node.index&&last.low==node.low);
            if(last.gap())failure+=visits;else success+=visits;
        }
        check(success==base.successSum&&failure==base.failureSum);
    }
    private static void route(TreeTrace trace,int... expected){
        check(trace.rounds()==expected.length);
        for(int index=0;index<expected.length;index++)
            check(trace.data[trace.path.get(index).index]==expected[index]);
    }
    public static void main(String[] args)throws Exception{
        for(int count=1;count<=TreeTrace.MAX;count++){
            paths(TreeTrace.june(count),false);paths(TreeTrace.june(count),true);
        }
        paths(TreeTrace.JAN,false);paths(TreeTrace.JAN,true);
        route(new TreeTrace(TreeTrace.june(9),28,false),22,28);
        route(new TreeTrace(TreeTrace.june(10),28,false),22,35,25,28);
        route(new TreeTrace(TreeTrace.june(6),15,true),18,12,15);
        route(new TreeTrace(TreeTrace.june(4),13,false),12,15);
        TreeTrace four=new TreeTrace(TreeTrace.june(4),14,false);
        check(four.successSum==8&&four.failureSum==12&&four.report(2).contains("12 < 目标 < 15"));
        for(int[] order:new int[][]{TreeTrace.JAN,TreeTrace.MIXED,TreeTrace.BALANCED}){
            TreeTrace base=new TreeTrace(TreeTrace.JAN,83,false,order);
            verify(base);
            for(TreeTrace.Node node:base.nodes){
                TreeTrace trace=new TreeTrace(TreeTrace.JAN,base.example(node),false,order);
                TreeTrace.Node last=trace.path.get(trace.path.size()-1);
                check(last.index==node.index&&last.low==node.low&&last.level==node.level);
            }
        }
        route(new TreeTrace(TreeTrace.JAN,50,false,TreeTrace.MIXED),24,78,36,55);
        route(new TreeTrace(TreeTrace.JAN,83,false,TreeTrace.BALANCED),36,78,83);
        route(new TreeTrace(TreeTrace.JAN,83,false,TreeTrace.JAN),TreeTrace.JAN);
        String raw=new String(Files.readAllBytes(Paths.get(args[0],"book.json")),"UTF-8");
        JSONArray lessons=new JSONObject(raw).getJSONArray("treeLessons");
        int snippets=0;
        check(lessons.length()==10);
        for(int index=0;index<lessons.length();index++){
            JSONObject item=lessons.getJSONObject(index);
            List<Markdown.Block> blocks=Markdown.parse(item.getString("reading"));
            check(blocks.size()>4&&!item.getString("task").isEmpty());
            for(Markdown.Block block:blocks)if("python".equals(block.language))snippets++;
        }
        check(snippets==4);
        System.out.println("PASS "+checks+" tree checks");
    }
}
