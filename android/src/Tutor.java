package com.jcw690290.zjalgorithm;

import android.app.Dialog;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;
import static android.view.ViewGroup.LayoutParams.*;

/** User-supplied credentials and question conversations live only in this activity. */
final class Tutor {
    private final MainActivity a;
    private String endpoint="https://openrouter.ai/api/v1", model="openrouter/auto", key="";
    private volatile HttpsURLConnection connection;
    private volatile int generation;
    private final java.util.Map<String,JSONArray> histories=new java.util.HashMap<>();
    Tutor(MainActivity activity){a=activity;}
    void stop(){
        generation++;
        HttpsURLConnection c=connection;connection=null;
        if(c!=null)new Thread(c::disconnect).start();
    }
    EditText input(String hint,String value){
        EditText e=new EditText(a);e.setHint(hint);e.setTextSize(14);e.setSingleLine(true);e.setText(value);return e;
    }
    String plain(JSONObject item){
        StringBuilder b=new StringBuilder(item.optString("title"));
        JSONArray blocks=item.optJSONArray("statement");
        for(int i=0;i<blocks.length();i++){
            JSONArray block=blocks.optJSONArray(i);
            b.append("\n").append("image".equals(block.optString(0))?"[题图未发送]":block.optString(1));
        }
        return b.toString();
    }
    void open(JSONObject item){
        String id=item.optString("id");
        if(!histories.containsKey(id))histories.put(id,new JSONArray());
        JSONArray history=histories.get(id);
        LinearLayout panel=a.box(false);Dialog d=a.sheet(panel);
        d.setOnDismissListener(x->stop());
        LinearLayout head=a.box(true), settings=a.box(false), presets=a.box(true);
        panel.addView(head);panel.addView(settings);settings.addView(presets);
        a.add(head,a.text(id,14,a.INK),1.6f);
        a.add(head,a.button("配置",()->settings.setVisibility(settings.getVisibility()==View.GONE?View.VISIBLE:View.GONE)),1);
        a.add(head,a.button("收起",d::dismiss),1);
        EditText url=input("HTTPS 接口根地址",endpoint), name=input("模型名称",model), token=input("API 密钥，仅保留在内存",key);
        token.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        token.setSaveEnabled(false);
        Runnable reset=()->{token.setText("");key="";};
        a.add(presets,a.button("OpenRouter",()->{reset.run();url.setText("https://openrouter.ai/api/v1");name.setText("openrouter/auto");}),1);
        a.add(presets,a.button("DeepSeek",()->{reset.run();url.setText("https://api.deepseek.com/v1");name.setText("deepseek-chat");}),1);
        a.add(presets,a.button("清除密钥",reset),1);
        a.watch(url,new MainActivity.Change(){public void afterTextChanged(android.text.Editable s){reset.run();}});
        settings.addView(url);settings.addView(name);settings.addView(token);
        if(!key.isEmpty())settings.setVisibility(View.GONE);
        panel.addView(a.text("发送本题文字与本题对话给所选服务商，可能计费。题图和草稿不发送。",12,a.MUTED));
        ScrollView scroller=new ScrollView(a);TextView chat=a.text("",15,a.INK);chat.setTextIsSelectable(true);scroller.addView(chat);
        panel.addView(scroller,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
        Runnable redraw=()->{
            StringBuilder s=new StringBuilder();
            for(int i=0;i<history.length();i++){
                JSONObject m=history.optJSONObject(i);
                s.append(i%2==0?"我  ":"助教  ").append(m.optString("content")).append("\n\n");
            }
            chat.setText(s.toString());scroller.post(()->scroller.fullScroll(View.FOCUS_DOWN));
        };
        redraw.run();
        TextView status=a.text("",12,a.TEAL);panel.addView(status);
        LinearLayout row=a.box(true);panel.addView(row);
        EditText prompt=input("针对当前题目提问","");a.add(row,prompt,3);
        TextView send=a.button("发送",()->{});a.add(row,send,1);
        send.setOnClickListener(v->{
            if(!send.getText().equals("发送")){stop();send.setText("发送");status.setText("已停止");return;}
            endpoint=url.getText().toString().trim().replaceAll("/+$","");
            key=token.getText().toString().trim();model=name.getText().toString().trim();
            String message=prompt.getText().toString().trim();
            if(!endpoint.startsWith("https://")||key.isEmpty()||model.isEmpty()||message.isEmpty()){
                settings.setVisibility(View.VISIBLE);status.setText("请填写 HTTPS 地址、模型、密钥和问题");return;
            }
            settings.setVisibility(View.GONE);send.setText("停止");status.setText("正在回答…");
            int ticket=++generation;
            final String base=endpoint, secret=key, selected=model;
            new Thread(()->{
                HttpsURLConnection c=null;
                try{
                    JSONObject user=new JSONObject().put("role","user").put("content",message);
                    JSONArray messages=new JSONArray().put(new JSONObject().put("role","system")
                        .put("content","你是浙江选考算法助教，用中文解释思路。当前题目如下。\n"+plain(item)));
                    for(int i=Math.max(0,history.length()-12);i<history.length();i++)messages.put(history.get(i));
                    messages.put(user);
                    byte[] data=new JSONObject().put("model",selected).put("messages",messages).toString().getBytes("UTF-8");
                    c=(HttpsURLConnection)new URL(base+"/chat/completions").openConnection();
                    c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(120000);
                    c.setRequestMethod("POST");c.setDoOutput(true);c.setFixedLengthStreamingMode(data.length);
                    c.setRequestProperty("Authorization","Bearer "+secret);c.setRequestProperty("Content-Type","application/json");
                    if(ticket!=generation)return;
                    connection=c;
                    try(OutputStream out=c.getOutputStream()){out.write(data);}
                    int code=c.getResponseCode();
                    if(code!=200)throw new IOException("HTTP "+code);
                    ByteArrayOutputStream buf=new ByteArrayOutputStream();
                    try(InputStream in=c.getInputStream()){
                        byte[] bytes=new byte[4096];int n;
                        while((n=in.read(bytes))!=-1){if(buf.size()+n>2000000)throw new IOException();buf.write(bytes,0,n);}
                    }
                    JSONObject reply=new JSONObject(buf.toString("UTF-8")).getJSONArray("choices").getJSONObject(0).getJSONObject("message");
                    String answer=reply.optString("content","").trim();
                    if(answer.isEmpty()||reply.isNull("content"))throw new IOException();
                    JSONObject assistant=new JSONObject().put("role","assistant").put("content",answer);
                    a.runOnUiThread(()->{
                        if(generation!=ticket)return;
                        history.put(user).put(assistant);prompt.setText("");send.setText("发送");status.setText("");redraw.run();
                    });
                }catch(Exception error){
                    String reason=String.valueOf(error.getMessage());
                    a.runOnUiThread(()->{if(generation==ticket){
                        status.setText(reason.matches("HTTP [0-9]+")?reason+"，请检查服务配置":"请求失败，请检查网络、地址及模型");
                        send.setText("发送");
                    }});
                }finally{if(c!=null)c.disconnect();if(ticket==generation)connection=null;}
            }).start();
        });
    }
}
