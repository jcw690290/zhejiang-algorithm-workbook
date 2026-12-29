package com.jcw690290.zjalgorithm;

import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;
import org.json.*;

final class ContentPack {
    static final int MB=1024*1024;
    static final String IMAGE="figure[0-9]{1,6}\\.(png|jpg)";
    interface Source { InputStream open(String name) throws IOException; }

    static void check(boolean valid)throws IOException{
        if(!valid)throw new IOException("内容格式或版本不兼容");
    }
    static int copy(InputStream in,OutputStream out,int limit)throws IOException{
        byte[] buffer=new byte[16384];
        int size=0,n;
        while((n=in.read(buffer))!=-1){
            size+=n;
            if(size>limit)throw new IOException("文件过大");
            out.write(buffer,0,n);
        }
        return size;
    }
    static String digest(byte[] data)throws Exception{
        byte[] hash=MessageDigest.getInstance("SHA-256").digest(data);
        StringBuilder result=new StringBuilder();
        for(byte b:hash)result.append(String.format(Locale.ROOT,"%02x",b&255));
        return result.toString();
    }
    static JSONObject read(Source source)throws Exception{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(InputStream in=source.open("book.json")){copy(in,bytes,12*MB);}
        JSONObject book=new JSONObject(bytes.toString("UTF-8"));
        book.put("version",digest(bytes.toByteArray()).substring(0,12));
        return book;
    }
    static void write(Source source,JSONObject book,OutputStream stream)throws Exception{
        try(ZipOutputStream zip=new ZipOutputStream(stream)){
            List<String> names=new ArrayList<>();
            names.add("book.json");
            Iterator<String> images=book.getJSONObject("images").keys();
            while(images.hasNext())names.add(images.next());
            for(String name:names){
                zip.putNextEntry(new ZipEntry(name));
                try(InputStream in=source.open(name)){copy(in,zip,12*MB);}
                zip.closeEntry();
            }
        }
    }
    static JSONObject extract(InputStream stream,File dir)throws Exception{
        Set<String> names=new HashSet<>();
        int remaining=32*MB;
        try(ZipInputStream zip=new ZipInputStream(new BufferedInputStream(stream))){
            ZipEntry entry;
            while((entry=zip.getNextEntry())!=null){
                String name=entry.getName();
                boolean book=name.equals("book.json");
                check((book||name.matches(IMAGE))&&names.add(name)&&names.size()<=512);
                try(OutputStream out=new FileOutputStream(new File(dir,name))){
                    remaining-=copy(zip,out,Math.min(remaining,(book?12:4)*MB));
                }
                zip.closeEntry();
            }
        }
        check(names.remove("book.json"));
        JSONObject book=read(name->new FileInputStream(new File(dir,name)));
        JSONObject images=book.getJSONObject("images");
        check(images.length()==names.size());
        for(String name:names){
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            try(InputStream in=new FileInputStream(new File(dir,name))){copy(in,bytes,4*MB);}
            check(digest(bytes.toByteArray()).equals(images.getString(name)));
        }
        validate(book);
        return book;
    }
    static JSONArray array(JSONObject item,String key)throws Exception{
        JSONArray values=item.getJSONArray(key);
        check(values.length()>0);
        return values;
    }
    static void validate(JSONObject book)throws Exception{
        check(book.getInt("format")==1);
        book.getString("credits");
        book.getString("license");
        Set<String> ids=new HashSet<>(),pictures=new HashSet<>();
        JSONArray questions=array(book,"questions");
        for(int i=0;i<questions.length();i++){
            JSONObject q=questions.getJSONObject(i);
            String date=q.getString("date"),id=q.getString("id");
            int number=q.getInt("number");
            check(date.matches("[0-9]{4}(0[1-9]|1[012])")&&Arrays.asList(10,11,12,15).contains(number));
            check(id.equals(date+"-Q"+number)&&ids.add(id));
            for(String field:new String[]{"paper","title","label","answer","type","url"})q.getString(field);
            array(q,"topics");
            JSONObject trace=q.getJSONObject("trace");
            JSONArray rows=array(trace,"rows"),columns=array(trace,"columns");
            for(int j=0;j<rows.length();j++)check(rows.getJSONArray(j).length()==columns.length());
            for(String key:new String[]{"statement","explanation","original"}){
                JSONArray blocks=array(q,key);
                for(int j=0;j<blocks.length();j++){
                    JSONArray block=blocks.getJSONArray(j);
                    String type=block.getString(0);
                    if(type.equals("image")){
                        String path=block.getString(1);
                        check(path.matches(IMAGE)&&book.getJSONObject("images").has(path));
                        pictures.add(path);
                    }else if(type.equals("table")){
                        JSONArray table=block.getJSONArray(1);
                        for(int k=0;k<table.length();k++)check(table.getJSONArray(k).length()>0);
                    }else check(Arrays.asList("text","heading","code").contains(type)&&block.get(1) instanceof String);
                }
            }
        }
        check(pictures.size()==book.getJSONObject("images").length());
        for(String key:new String[]{"arrays","sorting","queue","stack","recursion","advanced","comprehensive","lessons","treeLessons","searchLessons"}){
            JSONArray lessons=array(book,key);
            if(key.equals("treeLessons"))check(lessons.length()==10);
            if(key.equals("searchLessons"))check(lessons.length()==13);
            validateLessons(lessons,key,ids);
        }
        JSONArray extra=book.getJSONArray("extra");
        Set<String> keys=new HashSet<>();
        for(int i=0;i<extra.length();i++){
            JSONObject course=extra.getJSONObject(i);
            String key=course.getString("key");
            check(key.matches("[a-z0-9-]{1,50}")&&keys.add(key)&&!course.getString("name").isEmpty());
            validateLessons(array(course,"lessons"),"extra",ids);
        }
    }
    private static void validateLessons(JSONArray lessons,String key,Set<String> ids)throws Exception{
        for(int i=0;i<lessons.length();i++){
            JSONObject lesson=lessons.getJSONObject(i);
            for(String field:new String[]{"title","reading","task","question","why"})lesson.getString(field);
            check(array(lesson,"choices").length()==3&&lesson.getInt("correct")>=0&&lesson.getInt("correct")<3);
            Iterator<String> refs=lesson.getJSONObject("refs").keys();
            check(refs.hasNext());
            while(refs.hasNext())check(ids.contains(refs.next()));
            if(key.equals("extra")||key.equals("searchLessons")||key.equals("treeLessons"))continue;
            if(key.equals("lessons")){
                check(array(lesson,"values").length()==4);
                JSONArray frames=array(lesson,"frames");
                for(int j=0;j<frames.length();j++){
                    JSONObject frame=frames.getJSONObject(j);
                    JSONArray links=array(frame,"links");
                    check(links.length()==4);
                    for(int k=0;k<4;k++)check(links.getInt(k)>=-1&&links.getInt(k)<4);
                    for(String field:new String[]{"head","focus"})check(frame.getInt(field)>=-1&&frame.getInt(field)<4);
                }
                continue;
            }
            JSONArray runs=array(lesson,"runs"),code=array(lesson,"code");
            check(runs.length()==2);
            for(int j=0;j<2;j++){
                JSONArray frames=array(runs.getJSONObject(j),"frames");
                for(int k=0;k<frames.length();k++){
                    JSONObject frame=frames.getJSONObject(k);
                    frame.getJSONObject("state");
                    if(key.equals("recursion"))frame.getJSONArray("calls");
                    check(frame.getInt("line")>=0&&frame.getInt("line")<code.length());
                }
            }
        }
    }
}
