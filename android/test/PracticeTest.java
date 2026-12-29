package com.jcw690290.zjalgorithm;

import java.nio.file.*;
import java.util.Base64;
import org.json.*;

public class PracticeTest {
    static void require(boolean check){if(!check)throw new AssertionError();}
    static void rejects(String example,boolean choice) throws Exception {
        try{Practice.parse(example,choice);throw new AssertionError();}
        catch(JSONException expected){}
    }
    public static void main(String[] args)throws Exception{
        Path assets=Paths.get(args[0]);
        JSONArray questions=new JSONObject(new String(Files.readAllBytes(assets.resolve("book.json")),"UTF-8")).getJSONArray("questions");
        int images=0;
        JSONArray history=new JSONArray().put(new JSONObject().put("role","user").put("content","SECRET_HISTORY"))
            .put(new JSONObject().put("role","assistant").put("content","SECRET_REPLY"));
        for(int i=0;i<questions.length();i++){
            JSONObject q=questions.getJSONObject(i);
            int first=Practice.firstAngle(q.getString("id")),angle=first;
            java.util.Set<String> directions=new java.util.HashSet<>();
            for(int turn=0;turn<6;turn++){
                JSONObject req=Practice.request(q,"model",false,true,angle,history,"",file->null);
                String system=req.getJSONArray("messages").getJSONObject(0).getString("content");
                require(system.contains("本次考法")&&system.contains("核心考点")&&!system.contains("保持原题的大问数"));
                require(system.contains(q.getInt("number")==15?"非选择综合题":"四选一题"));
                require(directions.add(system));
                angle=Practice.nextAngle(angle);
            }
            require(angle==first);
            int count=Practice.images(q);
            images+=count;
            q.put("answer","SECRET_ANSWER").put("draft","SECRET_DRAFT");
            for(boolean drill:new boolean[]{true,false})for(boolean attach:new boolean[]{true,false}){
                JSONObject body=Practice.request(q,"vision-model",attach,drill,Practice.firstAngle(q.getString("id")),history,"HELLO",file->{
                    require(attach);
                    return "data:image/"+(file.endsWith(".jpg")?"jpeg":"png")+";base64,"+
                        Base64.getEncoder().encodeToString(Files.readAllBytes(assets.resolve(file)));
                });
                JSONArray messages=body.getJSONArray("messages");
                require(messages.length()==(drill?2:4));
                String data=body.toString();
                require(!data.contains("SECRET_DRAFT")&&!data.contains("SECRET_ANSWER"));
                require(data.contains("SECRET_HISTORY")!=drill);
                require(data.contains("HELLO")!=drill);
                if(drill)require(data.contains(q.getInt("number")==15?"非选择综合题":"四选一题"));
                JSONObject last=messages.getJSONObject(messages.length()-1);
                if(attach&&count>0){
                    JSONArray parts=last.getJSONArray("content");
                    require(parts.length()==count+1);
                    require(parts.getJSONObject(0).getString("type").equals("text"));
                    for(int n=1;n<parts.length();n++){
                        String url=parts.getJSONObject(n).getJSONObject("image_url").getString("url");
                        require(url.startsWith("data:image/")&&url.length()>1000);
                    }
                }else require(last.get("content") instanceof String&&!data.contains("image_url"));
            }
        }
        require(images==8&&questions.length()==32);
        String valid="{\"stem\":\"例题\",\"options\":[\"一\",\"二\",\"三\",\"四\"],\"answer\":\"A\",\"explanation\":\"推演\"}";
        Practice.parse("```json\n"+valid+"\n```",true);
        rejects(valid.replace("四","一"),true);
        rejects(valid.replace("A","E"),true);
        rejects(valid.replace("推演",""),true);
        rejects(valid,false);
        rejects("{}",true);
        Practice.parse("{\"stem\":\"例题\",\"options\":[],\"answer\":\"（1）x\",\"explanation\":\"推演\"}",false);
        System.out.println("PASS 192 rotating prompts, 128 request variants, 8 images, 7 response cases");
    }
}
