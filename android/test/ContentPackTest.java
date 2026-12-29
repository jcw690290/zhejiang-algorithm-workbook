package com.jcw690290.zjalgorithm;

import java.io.*;
import java.nio.file.*;
import java.util.zip.*;
import org.json.*;

public class ContentPackTest {
    private static JSONObject extract(byte[] data,File dir)throws Exception{
        return ContentPack.extract(new ByteArrayInputStream(data),dir);
    }
    private static void reject(byte[] data,File dir)throws Exception{
        try{extract(data,dir);}
        catch(IOException|JSONException expected){return;}
        throw new AssertionError("accepted invalid archive");
    }
    private static byte[] entry(String name,byte[] raw)throws Exception{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(ZipOutputStream zip=new ZipOutputStream(bytes)){
            zip.putNextEntry(new ZipEntry(name));
            zip.write(raw);
        }
        return bytes.toByteArray();
    }
    public static void main(String[] args)throws Exception{
        File dir=Files.createTempDirectory("content-test").toFile();
        try{
            JSONObject book=extract(Files.readAllBytes(Paths.get(args[0])),dir);
            ByteArrayOutputStream exported=new ByteArrayOutputStream();
            ContentPack.write(name->new FileInputStream(new File(dir,name)),book,exported);
            JSONObject copy=extract(exported.toByteArray(),dir);
            if(!copy.getString("version").equals(book.getString("version")))throw new AssertionError();
            reject(entry("../bad","bad".getBytes("UTF-8")),dir);
            reject(entry("book.json","{}".getBytes("UTF-8")),dir);
            reject(entry("figure0.jpg",new byte[4*1024*1024+1]),dir);
            reject(entry("book.json",book.toString().getBytes("UTF-8")),dir);
            JSONArray questions=book.getJSONArray("questions");
            questions.put(questions.get(0));
            try{ContentPack.validate(book);throw new AssertionError("duplicate question");}
            catch(IOException expected){}
            System.out.println("PASS "+copy.getString("version")+" "+copy.getJSONArray("questions").length()+" questions, "+copy.getJSONArray("extra").length()+" extra chapters");
        }finally{
            for(File file:dir.listFiles())file.delete();
            dir.delete();
        }
    }
}
