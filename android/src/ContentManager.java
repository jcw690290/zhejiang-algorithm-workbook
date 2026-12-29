package com.jcw690290.zjalgorithm;

import android.app.*;
import android.content.*;
import android.graphics.BitmapFactory;
import android.net.Uri;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;

final class ContentManager {
    private static final int IMPORT=4101,EXPORT=4102;
    private static final String URL="https://github.com/jcw690290/zhejiang-algorithm-workbook/releases/download/content/content.zip";
    private final MainActivity a;
    private final SharedPreferences settings;
    private File active;
    private boolean busy;

    ContentManager(MainActivity activity){
        a=activity;
        settings=a.getSharedPreferences("content",Context.MODE_PRIVATE);
    }
    private File slot(int index){return new File(a.getFilesDir(),"content-"+index);}
    InputStream open(String name)throws IOException{
        if(!name.equals("book.json")&&!name.matches(ContentPack.IMAGE))throw new IOException();
        return active==null?a.getAssets().open(name):new FileInputStream(new File(active,name));
    }
    JSONObject load()throws Exception{
        int index=settings.getInt("slot",-1);
        if(index==0||index==1){
            active=slot(index);
            try{
                JSONObject book=ContentPack.read(this::open);
                ContentPack.check(book.getString("version").equals(settings.getString("version","")));
                return book;
            }catch(Exception e){
                active=null;
                settings.edit().clear().apply();
                a.tutor.toast("更新内容无法读取，已切回内置内容");
            }
        }
        return ContentPack.read(this::open);
    }
    private String summary(JSONObject book){
        int lessons=0;
        for(Course.Kind kind:Course.Kind.values())lessons+=book.optJSONArray(kind.key).length();
        JSONArray extra=book.optJSONArray("extra");
        for(int i=0;i<extra.length();i++)lessons+=extra.optJSONObject(i).optJSONArray("lessons").length();
        return book.optJSONArray("questions").length()+" 道真题  ·  "+lessons+" 节课\n版本 "+book.optString("version");
    }
    void menu(){
        if(busy){a.tutor.toast("正在处理内容包");return;}
        String[] choices={"检查在线更新","导入本地内容包","导出当前内容","恢复内置内容"};
        a.rounded(new AlertDialog.Builder(a).setTitle("内容管理").setItems(choices,(dialog,i)->{
            if(i==0)install(null);
            if(i==1||i==2){
                Intent intent=new Intent(i==1?Intent.ACTION_OPEN_DOCUMENT:Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip");
                if(i==2)intent.putExtra(Intent.EXTRA_TITLE,"content.zip");
                try{a.startActivityForResult(intent,i==1?IMPORT:EXPORT);}
                catch(ActivityNotFoundException e){a.tutor.toast("请先安装系统文件选择器");}
            }
            if(i==3){
                if(active==null){a.tutor.toast("当前已是内置内容");return;}
                confirm(-1,null);
            }
        }).setNegativeButton("关闭",null));
    }
    String current(){return (active==null?"内置内容":"已导入内容")+"  ·  "+summary(a.book);}
    void result(int request,Intent data){
        Uri uri=data==null?null:data.getData();
        if(uri==null||busy)return;
        if(request==IMPORT)install(uri);
        if(request==EXPORT)run("正在导出",()->{
            try(OutputStream out=a.getContentResolver().openOutputStream(uri,"wt")){
                ContentPack.write(this::open,a.book,out);
            }
            return ()->a.tutor.toast("已导出内容包，不含个人记录");
        });
    }
    private void confirm(int index,JSONObject book){
        String message=index<0?"将切回安装时的题库和课程。":"即将使用以下内容\n"+summary(book)+"\n请确认来源可信。";
        a.rounded(new AlertDialog.Builder(a).setTitle(index<0?"恢复内置内容":"更新内容")
            .setMessage(message+"\n\n保留学习记录、笔记和草稿。切换后会回到首页。")
            .setNegativeButton("取消",null).setPositiveButton("确定",(d,i)->{
                if(settings.edit().putInt("slot",index).putString("version",book==null?"":book.optString("version")).commit())
                    a.recreate();
                else a.tutor.toast("无法保存，请检查剩余空间");
            }));
    }
    private void install(Uri uri){
        int index=slot(0).equals(active)?1:0;
        File dir=slot(index);
        run(uri==null?"正在从 GitHub 检查更新":"正在校验内容包",()->{
            if(!dir.isDirectory()&&!dir.mkdir())throw new IOException();
            for(File old:dir.listFiles())if(!old.delete())throw new IOException();
            JSONObject book;
            if(uri==null){
                HttpURLConnection connection=(HttpURLConnection)new URL(URL).openConnection();
                connection.setConnectTimeout(12000);
                connection.setReadTimeout(20000);
                connection.setUseCaches(false);
                try{
                    int status=connection.getResponseCode();
                    if(status==404)return ()->a.tutor.toast("暂未找到公开发布的内容包");
                    if(status!=200)throw new IOException();
                    try(InputStream in=connection.getInputStream()){book=ContentPack.extract(in,dir);}
                }finally{connection.disconnect();}
            }else{
                try(InputStream in=a.getContentResolver().openInputStream(uri)){book=ContentPack.extract(in,dir);}
            }
            Iterator<String> images=book.getJSONObject("images").keys();
            while(images.hasNext()){
                BitmapFactory.Options options=new BitmapFactory.Options();
                options.inJustDecodeBounds=true;
                BitmapFactory.decodeFile(new File(dir,images.next()).getPath(),options);
                ContentPack.check(options.outWidth>0&&options.outHeight>0&&(long)options.outWidth*options.outHeight<=8000000);
            }
            return ()->{
                if(book.optString("version").equals(a.book.optString("version")))a.tutor.toast("与当前内容相同，无需更新");
                else confirm(index,book);
            };
        });
    }
    private interface Task { Runnable execute()throws Exception; }
    private void run(String title,Task task){
        busy=true;
        AlertDialog progress=new AlertDialog.Builder(a).setMessage(title+"…").setCancelable(false).show();
        new Thread(()->{
            Runnable result;
            try{result=task.execute();}
            catch(Exception|StackOverflowError e){
                result=()->a.rounded(new AlertDialog.Builder(a).setTitle("操作未完成")
                    .setMessage("当前内容未改变。请检查网络、文件格式和存储空间后重试。").setPositiveButton("知道了",null));
            }
            Runnable finish=result;
            a.runOnUiThread(()->{
                busy=false;
                if(a.isDestroyed()||a.isFinishing())return;
                progress.dismiss();
                finish.run();
            });
        }).start();
    }
}
