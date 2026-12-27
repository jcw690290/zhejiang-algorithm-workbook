package com.jcw690290.zjalgorithm;

import java.io.*;
import java.util.concurrent.*;
import org.json.*;

public class ChatStreamTest {
    static int checks;
    static void check(boolean condition){
        if(!condition)throw new AssertionError("Stream check "+(checks+1));
        checks++;
    }
    static String frame(String text)throws Exception{
        JSONObject delta=new JSONObject().put("content",text);
        return "data: "+new JSONObject().put("choices",new JSONArray().put(new JSONObject().put("delta",delta)))+"\n\n";
    }
    static String read(String wire,ChatStream.Sink sink)throws Exception{
        InputStream fragmented=new ByteArrayInputStream(wire.getBytes("UTF-8")){
            @Override public int read(byte[] b,int offset,int len){return super.read(b,offset,Math.min(len,1));}
        };
        return ChatStream.read(fragmented,sink);
    }
    static void fail(String wire,String reason)throws Exception{
        try{read(wire,t->{});throw new AssertionError("Expected "+reason);}
        catch(IOException ex){check(reason.equals(ex.getMessage()));}
    }
    public static void main(String[] args)throws Exception{
        String done="data: [DONE]\n\n";
        String finish="data: {\"choices\":[{\"delta\":{},\"finish_reason\":\"stop\"}]}\n\n";
        // Do not send the second part until the first has actually reached the callback.
        CountDownLatch first=new CountDownLatch(1);
        PipedInputStream pipe=new PipedInputStream();
        ExecutorService worker=Executors.newSingleThreadExecutor();
        try(PipedOutputStream writer=new PipedOutputStream(pipe)){
            Future<String> result=worker.submit(()->ChatStream.read(pipe,t->{if("开头".equals(t))first.countDown();}));
            writer.write(frame("开头").getBytes("UTF-8"));writer.flush();
            check(first.await(3,TimeUnit.SECONDS)&&!result.isDone());
            writer.write((frame("结尾")+done).getBytes("UTF-8"));writer.flush();
            check(result.get(3,TimeUnit.SECONDS).equals("开头结尾"));
        }finally{pipe.close();worker.shutdownNow();}
        String prefix="\ufeff: keep-alive\n\nevent: message\nid: 3\ndata: {\"choices\":[{\"delta\":{\"role\":\"assistant\",\"reasoning_content\":\"hidden\"}}]}\n\n";
        StringBuffer delta=new StringBuffer();
        String wire=prefix+frame("你好🌱")+frame("\n    print(1)")+"data: {\"choices\":[]}\n\n"+done;
        String value=read(wire.replace("\n","\r\n"),delta::append);
        check(value.equals("你好🌱\n    print(1)"));check(value.equals(delta.toString()));
        check(read(frame("A")+finish,t->{}).equals("A"));
        check(read(frame("B")+"data:[DONE]",t->{}).equals("B"));
        check(read("data: {\"choices\":\ndata: [{\"delta\":{\"content\":\"C\"}}]}\n\n"+done,t->{}).equals("C"));
        check(read("\n{\n \"choices\":[{\"message\":{\"content\":\"一次性回复\"}}]\n}",t->{throw new AssertionError();}).equals("一次性回复"));
        fail(frame("未结束"),"interrupted");
        fail(done,"empty");
        fail(frame("截断")+finish.replace("stop","length"),"length");
        fail("data: {\"error\":{\"message\":\"do not echo\"}}\n\n","provider");
        fail(finish.replace("stop","content_filter"),"provider");
        try{read(frame("首")+frame("尾")+done,t->{throw new InterruptedIOException();});throw new AssertionError();}
        catch(InterruptedIOException expected){check(true);}
        try{read("data: {bad\n\n",t->{});throw new AssertionError();}
        catch(JSONException expected){check(true);}
        System.out.println("PASS "+checks+" streaming checks");
    }
}
