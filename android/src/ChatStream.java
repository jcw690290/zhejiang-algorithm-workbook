package com.jcw690290.zjalgorithm;

import java.io.*;
import org.json.*;

/** Reads either Chat Completions SSE or an ordinary JSON response from one request. */
final class ChatStream {
    interface Sink { void accept(String text) throws IOException; }
    private final Sink sink;
    private final StringBuilder answer=new StringBuilder();
    private ChatStream(Sink sink){this.sink=sink;}

    private static final class Limited extends FilterInputStream {
        private int remaining=8000000;
        Limited(InputStream in){super(in);}
        @Override public int read(byte[] b,int off,int count)throws IOException{
            int n=super.read(b,off,Math.min(count,remaining+1));
            if(n>0&&(remaining-=n)<0)throw new IOException("size");
            return n;
        }
        @Override public int read()throws IOException{
            int b=super.read();
            if(b!=-1&&--remaining<0)throw new IOException("size");
            return b;
        }
    }
    static String read(InputStream input,Sink sink)throws IOException,JSONException{
        BufferedReader reader=new BufferedReader(new InputStreamReader(new Limited(input),"UTF-8"));
        ChatStream stream=new ChatStream(sink);
        StringBuilder event=new StringBuilder();
        String line;
        boolean first=true,done=false;
        while((line=reader.readLine())!=null){
            if(first&&line.startsWith("\ufeff"))line=line.substring(1);
            if(first&&line.trim().isEmpty())continue;
            if(first&&line.trim().startsWith("{")){
                StringBuilder json=new StringBuilder(line);
                while((line=reader.readLine())!=null)json.append('\n').append(line);
                stream.consume(json.toString(),false);
                done=true;
                break;
            }
            first=false;
            if(line.isEmpty()){
                if(event.length()==0)continue;
                done=stream.consume(event.toString(),true);
                event.setLength(0);
                if(done)break;
            }else if(line.startsWith("data:")){
                if(event.length()>0)event.append('\n');
                event.append(line,line.startsWith("data: ")?6:5,line.length());
            }
            // Ignore SSE comments, retry directives, event ids and keepalives.
        }
        if(!done&&event.length()>0)done=stream.consume(event.toString(),true);
        if(!done)throw new EOFException("interrupted");
        String text=stream.answer.toString().trim();
        if(text.isEmpty())throw new IOException("empty");
        return text;
    }
    private boolean consume(String raw,boolean streaming)throws IOException,JSONException{
        if("[DONE]".equals(raw.trim()))return true;
        JSONObject data=new JSONObject(raw);
        if(data.optJSONObject("error")!=null)throw new IOException("provider");
        JSONArray choices=data.optJSONArray("choices");
        if(choices==null||choices.length()==0)return false;
        JSONObject choice=choices.getJSONObject(0);
        if(choice.optJSONObject("error")!=null)throw new IOException("provider");
        JSONObject part=choice.optJSONObject("delta");
        if(part==null)part=choice.optJSONObject("message");
        if(part!=null&&part.opt("content") instanceof String){
            String text=part.getString("content");
            if(!text.isEmpty()){
                if(answer.length()+text.length()>1000000)throw new IOException("size");
                answer.append(text);
                if(streaming)sink.accept(text);
            }
        }
        String reason=choice.optString("finish_reason","");
        if("length".equals(reason))throw new IOException("length");
        if("content_filter".equals(reason)||"error".equals(reason))throw new IOException("provider");
        return "stop".equals(reason);
    }
}
