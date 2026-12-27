package com.jcw690290.zjalgorithm;

import java.nio.file.*;
import java.util.*;
import org.json.*;

public class ChainPathTest {
    static void check(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        // Four cards, each exit and the head can hold -1 or any of 0..3.
        for(int caseNo=0;caseNo<3125;caseNo++){
            int code=caseNo,head=code%5-1;
            int[] edges=new int[4];
            for(int i=0;i<4;i++){code/=5;edges[i]=code%5-1;}
            ChainPath path=new ChainPath(head,edges);
            int p=head;
            Set<Integer> seen=new HashSet<>();
            for(int card:path.order){
                check(card==p&&seen.add(card));
                p=edges[p];
            }
            check(path.repeat==p&&(p==-1||seen.contains(p)));
            for(int i=0;i<4;i++)check(seen.contains(i)!=path.outside.contains(i));
        }
        String raw=new String(Files.readAllBytes(Paths.get(args[0],"book.json")),"UTF-8");
        JSONArray lessons=new JSONObject(raw).getJSONArray("lessons");
        String[] outcomes={"1","201","203","1203","2103","23","2103","3120","13","021","203"};
        check(lessons.length()==outcomes.length);
        int frames=0,snippets=0;
        for(int i=0;i<lessons.length();i++){
            JSONObject lesson=lessons.getJSONObject(i);
            List<Markdown.Block> blocks=Markdown.parse(lesson.getString("reading"));
            check(blocks.size()>4);
            for(Markdown.Block block:blocks)if(block.code!=null)snippets++;
            JSONArray steps=lesson.getJSONArray("frames");
            for(int f=0;f<steps.length();f++){
                JSONObject state=steps.getJSONObject(f);
                int[] edges=new int[4];
                for(int n=0;n<4;n++)edges[n]=state.getJSONArray("links").getInt(n);
                ChainPath path=new ChainPath(state.getInt("head"),edges);
                check(path.repeat==-1);
                if(f+1==steps.length()){
                    String result="";
                    for(int n:path.order)result+=n;
                    check(result.equals(outcomes[i]));
                }
                frames++;
            }
        }
        check(snippets==14);
        System.out.println("PASS 3125 possible diagrams, "+frames+" demo frames, 11 lessons, 14 snippets");
    }
}
