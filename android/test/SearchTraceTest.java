package com.jcw690290.zjalgorithm;

import java.nio.file.*;
import java.util.*;
import org.json.*;
import static com.jcw690290.zjalgorithm.SearchTrace.Mode.*;

public class SearchTraceTest {
    static int checks;
    static void check(boolean condition){
        checks++;if(!condition)throw new AssertionError("check "+checks);
    }
    static void ordered(int[] a,int i,int min){
        if(i<a.length){
            for(int v=min;v<=3;v++){a[i]=v;ordered(a,i+1,v);}
            return;
        }
        int[] d=new int[a.length];
        for(int j=0;j<a.length;j++)d[j]=a[a.length-1-j];
        for(int x=-1;x<=4;x++){
            int lo=0,hi=0;
            for(int v:a){if(v<x)lo++;if(v<=x)hi++;}
            int first=lo==hi?-1:lo,last=lo==hi?-1:hi-1;
            check(new SearchTrace(SCAN,a,x).result==first);
            check(new SearchTrace(FIRST,a,x).result==first);
            check(new SearchTrace(LAST,a,x).result==last);
            check(new SearchTrace(LOWER,a,x).result==lo);
            check(new SearchTrace(UPPER,a,x).result==hi);
            check(new SearchTrace(COUNT,a,x).result==hi-lo);
            check(new SearchTrace(RIGHT,a,x).result==hi-1);
            check(new SearchTrace(DESC,d,x).result==(first<0?-1:a.length-1-first));
            for(SearchTrace.Mode mode:new SearchTrace.Mode[]{FIND,DESC_ANY,NEAR}){
                int[] input=mode==DESC_ANY?d:a;
                SearchTrace trace=new SearchTrace(mode,input,x);
                check(!trace.failed&&(first<0?trace.result==-1:input[trace.result]==x));
            }
        }
    }
    public static void main(String[] args)throws Exception{
        for(int n=0;n<=8;n++)ordered(new int[n],0,0);
        int[] scores={198,185,183,182,182,177,177,176,175,163,161,161};
        SearchTrace t=new SearchTrace(DESC,scores,177);
        check(t.result==6&&t.rounds==4);
        int[] std={7,12,24,36,55,78,83};
        t=new SearchTrace(FIND,std,78);
        check(t.rounds==2&&t.moves==1);
        check(new SearchTrace(SKIP,std,55).failed);
        int[] nine={6,12,15,18,22,25,28,35,46};
        int[] ten=Arrays.copyOf(nine,10);ten[9]=58;
        Set<Integer> possible=new TreeSet<>();
        for(int x=0;x<65;x++)if(new SearchTrace(FIND,nine,x).rounds<=2)
            possible.add(new SearchTrace(FIND,ten,x).rounds);
        check(possible.equals(new TreeSet<>(Arrays.asList(1,2,4))));
        int[][] opts={{16,19,18,22,20,29,25},{16,19,20,18,22,25,29},
            {18,16,19,20,22,29,25},{18,16,20,19,25,22,29}};
        for(int i=0;i<4;i++)for(int x:opts[i])
            check(new SearchTrace(NEAR,opts[i],x).failed==(i==1&&x==19));
        check(new SearchTrace(STUCK,new int[]{4,9},7).failed);
        int[] limits={10,5,5,4};
        for(int k=1;k<=4;k++)check(new SearchTrace(LIMIT,new int[]{4,5,6,7,8,9,10},k).result==limits[k-1]);
        check(new SearchTrace(PEAK,new int[]{1,4,7,12,10,6,2},0).result==3);
        check(new SearchTrace(PEAK,new int[]{1,9,2,3,4,5,1},0).failed);
        check(new SearchTrace(ROTATE,new int[]{1,3,1,1,1},3).failed);
        for(int n=1;n<=16;n++)for(int k=0;k<n;k++){
            int[] a=new int[n];
            for(int i=0;i<n;i++)a[i]=(i+k)%n;
            for(int x=-1;x<=n;x++)check(new SearchTrace(ROTATE,a,x).result==
                (x<0||x>=n?-1:(x-k+n)%n));
        }
        String raw=new String(Files.readAllBytes(Paths.get(args[0],"book.json")),"UTF-8");
        JSONArray lessons=new JSONObject(raw).getJSONArray("searchLessons");
        check(lessons.length()==13);
        int snippets=0;
        for(int i=0;i<lessons.length();i++){
            JSONObject item=lessons.getJSONObject(i);
            List<Markdown.Block> blocks=Markdown.parse(item.getString("reading"));
            check(blocks.size()>4);
            for(Markdown.Block b:blocks)if("python".equals(b.language))snippets++;
        }
        check(snippets==14);
        System.out.println("PASS "+checks+" search checks");
    }
}
