package com.jcw690290.zjalgorithm;

import java.nio.file.*;
import java.util.*;
import org.json.*;

public class WalkLabTest {
    static void check(boolean valid){
        if(!valid)throw new AssertionError();
    }
    public static void main(String[] args)throws Exception{
        String raw=new String(Files.readAllBytes(Paths.get(args[0],"book.json")),"UTF-8");
        JSONObject book=new JSONObject(raw);
        int total=0,steps=0;
        Set<String> linked=new HashSet<>();
        for(String key:new String[]{"arrays","sorting","stack","queue","recursion","advanced","comprehensive"}){
            JSONArray lessons=book.getJSONArray(key);
            for(int index=0;index<lessons.length();index++){
                JSONObject lesson=lessons.getJSONObject(index);
                JSONArray code=lesson.getJSONArray("code");
                JSONArray refs=lesson.getJSONObject("refs").names();
                for(int ref=0;ref<refs.length();ref++)linked.add(refs.getString(ref));
                int snippets=0;
                for(Markdown.Block block:Markdown.parse(lesson.getString("reading"))){
                    if("python".equals(block.language)){
                        snippets++;
                        String[] lines=block.code.split("\n");
                        for(int line=0;line<code.length();line++)check(lines[line].equals(code.getString(line)));
                    }
                }
                check(snippets==1);
                for(int pick=0;pick<2;pick++){
                    JSONArray frames=lesson.getJSONArray("runs").getJSONObject(pick).getJSONArray("frames");
                    int depth=0,returns=0;
                    for(int step=0;step<frames.length();step++){
                        JSONObject frame=frames.getJSONObject(step);
                        check(frame.getJSONObject("state").length()>0);
                        check(!code.getString(frame.getInt("line")).trim().isEmpty());
                        depth=Math.max(depth,frame.getJSONArray("calls").length());
                        if(frame.has("result"))returns++;
                        steps++;
                    }
                    JSONObject last=frames.getJSONObject(frames.length()-1);
                    check(last.getJSONArray("calls").length()==1&&returns==last.getInt("entered"));
                    if(key.equals("recursion")&&index==6&&pick==0)
                        check(depth==4&&returns==7&&last.getString("result").equals("(5, 7)"));
                    if(key.equals("stack")&&index==7&&pick==0)check(last.getString("result").equals("15"));
                    total++;
                }
            }
        }
        check(total==180);
        System.out.println("PASS "+total+" runs, "+steps+" frames, "+linked.size()+" linked questions");
    }
}
