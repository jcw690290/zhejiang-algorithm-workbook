package com.jcw690290.zjalgorithm;

import java.util.*;

final class TreeTrace {
    static final int[] JAN={7,12,24,36,55,78,83};
    static final int[] BALANCED={36,12,78,7,24,55,83};
    static final int[] MIXED={24,7,78,12,36,83,55};
    static final int MAX=31;
    static int[] june(int count){
        if(count<1||count>MAX)throw new IllegalArgumentException();
        int[] data=Arrays.copyOf(new int[]{6,12,15,18,22,25,28,35,46,58},count);
        for(int index=10;index<count;index++)data[index]=data[index-1]+4;
        return data;
    }
    static final class Node {
        final int index;
        int low,high,level;
        Node left,right;
        Node(int index){this.index=index;}
        boolean gap(){return index<0;}
    }
    final int[] data;
    final int target;
    final boolean bst;
    final Node root;
    final List<Node> nodes=new ArrayList<>(),path=new ArrayList<>();
    int height,successSum,failureSum;
    TreeTrace(int[] values,int target,boolean upper){
        this(values,target,upper,null);
    }
    TreeTrace(int[] values,int target,boolean upper,int[] order){
        data=values;this.target=target;bst=order!=null;
        root=bst?insert(order):split(0,data.length-1,upper);
        complete(root,0,data.length-1,1);
        Node current=root;
        while(true){
            path.add(current);
            if(current.gap()||target==data[current.index])break;
            current=target<data[current.index]?current.left:current.right;
        }
    }
    private Node split(int low,int high,boolean upper){
        if(low>high)return new Node(-1);
        int mid=(low+high+(upper?1:0))/2;
        Node node=new Node(mid);
        node.left=split(low,mid-1,upper);
        node.right=split(mid+1,high,upper);
        return node;
    }
    private Node insert(int[] order){
        Node start=null;
        for(int value:order){
            Node next=new Node(Arrays.binarySearch(data,value));
            if(start==null){start=next;continue;}
            Node cursor=start;
            while(true){
                if(next.index<cursor.index){
                    if(cursor.left==null){cursor.left=next;break;}
                    cursor=cursor.left;
                }else{
                    if(cursor.right==null){cursor.right=next;break;}
                    cursor=cursor.right;
                }
            }
        }
        return start;
    }
    private void complete(Node node,int low,int high,int level){
        nodes.add(node);node.low=low;node.high=high;node.level=level;
        if(node.gap()){failureSum+=level-1;return;}
        height=Math.max(height,level);successSum+=level;
        if(node.left==null)node.left=new Node(-1);
        if(node.right==null)node.right=new Node(-1);
        complete(node.left,low,node.index-1,level+1);
        complete(node.right,node.index+1,high,level+1);
    }
    int example(Node node){
        if(!node.gap())return data[node.index];
        return node.low==0?data[0]-1:data[node.low-1]+1;
    }
    String range(Node node){
        if(node.low==0)return "目标 < "+data[0];
        if(node.low==data.length)return "目标 > "+data[node.low-1];
        return data[node.low-1]+" < 目标 < "+data[node.low];
    }
    int rounds(){return path.size()-(path.get(path.size()-1).gap()?1:0);}
    String report(int step){
        Node node=path.get(Math.min(step,path.size()-1));
        int right=0,left=0;
        StringBuilder trail=new StringBuilder();
        for(Node seen:path){
            if(trail.length()>0)trail.append(" → ");
            if(seen.gap())trail.append("空");
            else{
                int value=data[seen.index];
                trail.append(value);
                if(value<target)right++;
                if(value>target)left++;
            }
            if(seen==node)break;
        }
        int visits=node.gap()?node.level-1:node.level;
        trail.append("   ·   ").append(visits).append(" 轮\n");
        if(!bst)trail.append("[").append(node.low).append(", ").append(node.high).append("]   ");
        if(node.gap())trail.append(range(node)).append("，未找到");
        else{
            int value=data[node.index];
            if(!bst)trail.append("m=").append(node.index).append("   ");
            if(value==target)trail.append("命中 ").append(value);
            else trail.append(target).append(target<value?" < ":" > ").append(value)
                .append(target<value?"，往左":"，往右");
        }
        trail.append("\n").append(bst?"往右 ":"L 右移 ").append(right)
            .append(bst?"    往左 ":"    R 左移 ").append(left);
        return trail.toString();
    }
}
