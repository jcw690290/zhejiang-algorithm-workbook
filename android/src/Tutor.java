package com.jcw690290.zjalgorithm;

import android.app.Dialog;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import android.util.Base64;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;
import static android.view.ViewGroup.LayoutParams.*;
import static com.jcw690290.zjalgorithm.MainActivity.*;

final class Tutor {
    private final MainActivity a;
    private final Vault vault;
    private final MarkdownViews markdown;
    private String endpoint="https://openrouter.ai/api/v1", model="openrouter/auto", key="";
    private final ExecutorService storage=Executors.newSingleThreadExecutor();
    private boolean loading=true, unreadable;
    private final AtomicReference<HttpsURLConnection> connection=new AtomicReference<>();
    private volatile int generation;
    private final Map<String,JSONArray> histories=new HashMap<>();
    private final Map<String,JSONObject> exercises=new HashMap<>();

    static final class Memory {
        final Map<String,JSONArray> chats;
        final Map<String,JSONObject> tasks;
        Memory(Tutor t){
            chats=new HashMap<>(t.histories);
            tasks=new HashMap<>(t.exercises);
        }
    }
    Tutor(MainActivity activity){
        Object previous=activity.getLastNonConfigurationInstance();
        if(previous instanceof Memory){
            histories.putAll(((Memory)previous).chats);
            exercises.putAll(((Memory)previous).tasks);
        }
        a=activity;vault=new Vault(a);markdown=new MarkdownViews(a);
        storage.execute(()->{
            try{
                JSONObject saved=vault.load();
                if(saved!=null){
                    String base=saved.getString("url"),name=saved.getString("model"),token=saved.getString("token");
                    a.runOnUiThread(()->{endpoint=base;model=name;key=token;});
                }
            }catch(Exception e){a.runOnUiThread(()->unreadable=true);}
            finally{a.runOnUiThread(()->loading=false);}
        });
    }
    void stop(){
        generation++;
        HttpsURLConnection c=connection.getAndSet(null);
        if(c!=null)new Thread(c::disconnect).start();
    }
    void destroy(){if(active!=null&&active.dialog!=null)active.dialog.dismiss();stop();key="";histories.clear();exercises.clear();storage.shutdown();}
    void toast(String s){Toast.makeText(a,s,Toast.LENGTH_SHORT).show();}
    EditText input(String hint,String value){
        EditText e=new EditText(a);e.setHint(hint);e.setTextSize(14);e.setSingleLine(true);e.setText(value);return e;
    }
    void configure(Runnable changed){
        if(active!=null&&active.busy){toast("请先停止当前回复再修改设置");active.resume();return;}
        if(loading){toast("正在读取本机配置，请稍后再试");return;}
        LinearLayout panel=a.box(false);Dialog d=a.sheet(panel);
        d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout head=a.box(true);panel.addView(head);
        a.add(head,a.bold("AI 设置",17,INK),3);a.add(head,a.button("取消",d::dismiss),1);
        ScrollView scroll=new ScrollView(a);LinearLayout form=a.box(false);scroll.addView(form);
        panel.addView(scroll,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
        CheckBox stream=new CheckBox(a);stream.setText("流式回复");stream.setTextSize(14);
        stream.setChecked(a.prefs.getBoolean("tutor.stream",true));
        stream.setOnCheckedChangeListener((v,checked)->a.prefs.edit().putBoolean("tutor.stream",checked).apply());
        form.addView(stream);
        LinearLayout presets=a.box(true);form.addView(presets);
        EditText url=input("HTTPS 接口根地址",endpoint),name=input("支持图像输入的模型名称",model);
        EditText token=input(key.isEmpty()?"输入 API 密钥":"已配置，留空沿用当前密钥","");
        token.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        token.setSaveEnabled(false);
        if(android.os.Build.VERSION.SDK_INT>=26)token.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        boolean[] reuse={!key.isEmpty()};
        a.watch(url,new MainActivity.Change(){public void afterTextChanged(android.text.Editable s){
            reuse[0]=false;token.setText("");token.setHint("接口已变更，请输入对应密钥");
        }});
        a.add(presets,a.button("OpenRouter",()->{url.setText("https://openrouter.ai/api/v1");name.setText("openrouter/auto");}),1);
        a.add(presets,a.button("DeepSeek",()->{url.setText("https://api.deepseek.com/v1");name.setText("deepseek-chat");}),1);
        form.addView(a.text("接口地址",13,MUTED));form.addView(url);
        form.addView(a.text("模型",13,MUTED));form.addView(name);
        form.addView(a.text("API 密钥",13,MUTED));form.addView(token);
        TextView info=a.text(unreadable?"无法解密旧配置，请清除后重新填写。":Vault.supported()?
            "保存在本机，使用 Android Keystore 加密。发送题图需选择支持视觉输入的模型。":
            "Android 5 仅限本次使用，关闭应用后需重新填写。",13,MUTED);
        form.addView(info);
        LinearLayout actions=a.box(true);panel.addView(actions);
        TextView erase=a.button("清除配置",()->{}),save=a.button(Vault.supported()?"加密保存":"本次使用",()->{});
        a.style(save,TEAL,PAPER);a.add(actions,erase,1);a.add(actions,save,1.5f);
        View.OnClickListener action=v->{
            boolean remove=v==erase;
            String base=remove?"https://openrouter.ai/api/v1":url.getText().toString().trim().replaceAll("/+$","");
            String selected=remove?"openrouter/auto":name.getText().toString().trim();
            String typed=token.getText().toString().trim();
            String secret=remove?"":typed.isEmpty()&&reuse[0]&&endpoint.equals(base)?key:typed;
            if(!remove){
                try{
                    URI uri=new URI(base);
                    if(!"https".equals(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null||
                       uri.getQuery()!=null||uri.getFragment()!=null||selected.isEmpty()||secret.isEmpty())throw new Exception();
                }catch(Exception e){info.setText("请填写 HTTPS 根地址、模型和密钥，地址不含查询参数。");return;}
            }
            loading=true;save.setEnabled(false);erase.setEnabled(false);head.getChildAt(1).setEnabled(false);
            d.setCancelable(false);info.setText("处理中…");
            storage.execute(()->{
                try{
                    if(remove)vault.clear();else if(Vault.supported())vault.save(base,selected,secret);
                    a.runOnUiThread(()->{
                        loading=false;if(a.isDestroyed())return;
                        if(remove||!endpoint.equals(base)||!key.equals(secret)){
                            histories.clear();exercises.clear();
                            if(active!=null&&!active.dialog.isShowing())active=null;
                        }
                        endpoint=base;model=selected;key=secret;unreadable=false;
                        token.setText("");d.dismiss();if(changed!=null)changed.run();
                        toast(remove?"本机配置已清除":Vault.supported()?"已加密保存":"仅本次使用");
                    });
                }catch(Exception e){a.runOnUiThread(()->{
                    loading=false;save.setEnabled(true);erase.setEnabled(true);head.getChildAt(1).setEnabled(true);
                    d.setCancelable(true);info.setText("本机密钥操作失败，请检查设备锁屏设置或清除后重试。未使用明文存储。");
                });}
            });
        };
        save.setOnClickListener(action);erase.setOnClickListener(action);
    }

    String image(String path)throws IOException{
        try(InputStream in=a.content.open(path)){
            String mime=path.endsWith(".png")?"image/png":"image/jpeg";
            return "data:"+mime+";base64,"+Base64.encodeToString(read(in,4000000),Base64.NO_WRAP);
        }
    }
    static byte[] read(InputStream in,int limit)throws IOException{
        ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;
        while((n=in.read(buf))!=-1){if(b.size()+n>limit)throw new IOException();b.write(buf,0,n);}
        return b.toByteArray();
    }
    String post(String base,String secret,JSONObject payload,int ticket,ChatStream.Sink sink)throws Exception{
        byte[] data=payload.toString().getBytes("UTF-8");
        HttpsURLConnection c=(HttpsURLConnection)new URL(base+"/chat/completions").openConnection();
        try{
            c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(120000);
            c.setRequestMethod("POST");c.setDoOutput(true);c.setFixedLengthStreamingMode(data.length);
            c.setRequestProperty("Authorization","Bearer "+secret);c.setRequestProperty("Content-Type","application/json");
            if(payload.optBoolean("stream"))c.setRequestProperty("Accept","text/event-stream, application/json");
            if(ticket!=generation||!connection.compareAndSet(null,c)||ticket!=generation)throw new IOException();
            try(OutputStream out=c.getOutputStream()){out.write(data);}
            int code=c.getResponseCode();
            if(code!=200)throw new IOException("HTTP "+code);
            try(InputStream in=c.getInputStream()){
                return ChatStream.read(in,sink);
            }
        }finally{connection.compareAndSet(c,null);c.disconnect();}
    }
    Session active;
    boolean hasChat(JSONObject item){
        String id=item.optString("id");
        return histories.containsKey(id)||exercises.containsKey(id);
    }
    void open(JSONObject item){ask(item,"");}
    void ask(JSONObject item,String draft){
        if(loading){toast("正在读取配置，请稍后再试");return;}
        if(active!=null&&active.busy){
            if(active.item!=item||!draft.isEmpty())toast("请先等待或停止当前回复");
            active.resume();return;
        }
        if(active!=null&&active.item==item&&draft.isEmpty()){
            active.resume();return;
        }
        active=new Session(item);active.open();
        if(!draft.isEmpty()){
            active.prompt.setText(draft);active.prompt.setSelection(draft.length());
        }
    }
    final class Session {
        final JSONObject item;
        final String id;
        Dialog dialog;
        ScrollView scroller;
        LinearLayout messages;
        TextView status,send,similar,config,modelName;
        CheckBox pictures;
        Turn pending;
        EditText prompt;
        boolean busy;
        final Map<JSONObject,View> replies=new IdentityHashMap<>();
        final String snapshot="chat."+UUID.randomUUID();
        void saveChat(){
            JSONArray history=histories.get(id);
            if(history==null||history.length()==0){toast("有完整的问答后即可保存");return;}
            try{
                a.notes.save(snapshot,new JSONObject().put("source",id).put("messages",history));
                toast("已保存完整问答至首页 · 我的记录 · 对话");
            }catch(JSONException e){toast("未能保存对话");}
        }
        Session(JSONObject item){this.item=item;id=item.optString("id");}
        TutorSheet sheet;
        void resume(){
            if(!dialog.isShowing())sheet.show();
            if(pending!=null){scroller.removeCallbacks(pending);pending.run();}
            else if(messages.getChildCount()>0)scroller.post(()->scroller.scrollTo(0,messages.getHeight()));
        }
        void open(){
            LinearLayout panel=a.box(false);sheet=new TutorSheet(a,panel);dialog=sheet.dialog;
            dialog.setOnDismissListener(x->{
                if(pending!=null)scroller.removeCallbacks(pending);
                if(a.screen==ASSIST&&!a.isDestroyed()&&active==this)a.dashboard(ASSIST);
            });
            LinearLayout head=a.box(true);panel.addView(head);
            head.addView(a.icon(ASSIST,TEAL),a.dp(22),a.dp(22));
            TextView title=a.bold(item.optString("label"),16,INK);
            title.setMinHeight(a.dp(44));title.setGravity(Gravity.CENTER_VERTICAL);
            title.setOnTouchListener(sheet);title.setOnClickListener(v->sheet.expand());
            a.add(head,title,2.4f);
            TextView keep=a.button("保存",this::saveChat);
            keep.setContentDescription("保存完整对话到本机");a.style(keep,PAPER,TEAL);a.add(head,keep,1);
            config=a.button("设置",()->configure(this::redraw));a.style(config,PAPER,MUTED);a.add(head,config,1);
            TextView close=a.button("收起",dialog::dismiss);a.style(close,PAPER,TEAL);a.add(head,close,1);
            modelName=a.text("",12,MUTED);panel.addView(modelName);
            scroller=new ScrollView(a);messages=a.box(false);scroller.addView(messages);
            // Follow the transcript after measurement, including the initial keyboard resize.
            messages.addOnLayoutChangeListener((view,l,t,r,b,ol,ot,or,ob)->{
                if(pending!=null&&pending.follow&&b!=ob)pending.bottom();
            });
            panel.addView(scroller,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
            int count=Practice.images(item);
            LinearLayout options=a.box(true);
            pictures=new CheckBox(a);pictures.setTextSize(13);
            pictures.setText("附题图");pictures.setContentDescription("附上 "+count+" 张题图，需视觉模型");
            if(count>0){
                JSONArray statement=item.optJSONArray("statement");
                for(int i=0;i<statement.length();i++){
                    JSONArray block=statement.optJSONArray(i);
                    if(!"image".equals(block.optString(0)))continue;
                    try(InputStream in=a.content.open(block.optString(1))){
                        android.graphics.Bitmap bitmap=android.graphics.BitmapFactory.decodeStream(in);
                        if(bitmap==null)continue;
                        ImageView thumbnail=new ImageView(a);thumbnail.setImageBitmap(bitmap);
                        thumbnail.setContentDescription("预览题图");thumbnail.setOnClickListener(v->a.zoom(bitmap));
                        options.addView(thumbnail,a.dp(42),a.dp(40));
                    }catch(IOException ignored){}
                }
            }
            if(count>0)a.add(options,pictures,1.25f);
            similar=a.button("出一道同难度练习",()->submit(true));
            similar.setTextSize(13);a.style(similar,SOFT,TEAL);a.add(options,similar,1.65f);panel.addView(options);
            status=a.text("",12,MUTED);panel.addView(status);
            LinearLayout row=a.box(true);panel.addView(row);
            prompt=input("问这道题，或要一点提示","");a.add(row,prompt,3);
            send=a.button("发送",()->{if(pending!=null){stop();pending.interrupted("已停止");}else submit(false);});
            a.style(send,TEAL,PAPER);a.add(row,send,1);
            prompt.setBackground(a.fill(BG,15));prompt.setPadding(a.dp(12),a.dp(12),a.dp(12),a.dp(12));
            prompt.setOnFocusChangeListener((v,focused)->{if(focused)sheet.expand();});
            prompt.setOnClickListener(v->sheet.expand());
            redraw();
            sheet.show();
        }
        void redraw(){
            modelName.setText(key.isEmpty()?"点击设置配置模型和 API 密钥":"发送至 "+uriHost(endpoint));
            status.setText("提问附题干和近期对话，仿题不附对话。可能计费。");
            messages.removeAllViews();
            JSONArray history=histories.get(id);
            View latest=null;
            if(history==null)replies.clear();
            if(history!=null)for(int i=0;i<history.length();i++){
                JSONObject m=history.optJSONObject(i);
                String content=m.optString("content");
                if("assistant".equals(m.optString("role"))){
                    if(replies.containsKey(m)){
                        latest=replies.get(m);messages.addView(latest);a.space(messages,7);continue;
                    }
                    LinearLayout bubble=assistantBubble();formatReply(bubble,content);
                    messages.addView(bubble);replies.put(m,bubble);latest=bubble;
                }else{
                    TextView v=userBubble(content);
                    messages.addView(v);
                }
                a.space(messages,7);
            }
            if(exercises.containsKey(id))messages.addView(a.button("继续上次生成的练习  ›",()->exercise(exercises.get(id))),0);
            if(messages.getChildCount()==0){
                messages.addView(a.bold(item.optString("title"),16,INK));
                for(String suggestion:new String[]{"只给我第一步提示，先别说答案","用表格跟踪关键变量的变化","这道题最容易错在哪里？"}){
                    messages.addView(a.button(suggestion,()->{prompt.setText(suggestion);prompt.setSelection(suggestion.length());}));
                    a.space(messages,6);
                }
            }
            View anchor=latest;
            if(anchor!=null)scroller.post(()->scroller.scrollTo(0,anchor.getTop()));
        }
        TextView userBubble(String text){
            TextView v=a.text("我  "+text,15,INK);
            v.setBackground(a.fill(SOFT,9));v.setTextIsSelectable(true);return v;
        }
        LinearLayout assistantBubble(){
            LinearLayout bubble=a.box(false);bubble.setBackground(a.fill(BG,10));
            bubble.setPadding(a.dp(6),a.dp(3),a.dp(6),a.dp(8));return bubble;
        }
        void formatReply(LinearLayout bubble,String content){
            bubble.removeAllViews();
            LinearLayout bar=a.box(true);
            a.add(bar,a.bold("AI 助教",13,TEAL),1);
            TextView copy=a.button("复制原文",()->markdown.copy("原文",content));
            copy.setTextSize(12);copy.setMinHeight(a.dp(34));a.style(copy,BG,MUTED);
            bar.addView(copy);bubble.addView(bar);
            markdown.render(bubble,content);
        }

        // A pending turn belongs to this dialog only. Commit the pair to model history on success.
        final class Turn implements Runnable {
            final boolean drill;
            final String question;
            final int ticket;
            final LinearLayout bubble=assistantBubble(),content=a.box(false);
            final TextView activity=a.text("",13,TEAL);
            final StringBuffer received=new StringBuffer();
            final long start=android.os.SystemClock.elapsedRealtime();
            int shown;
            boolean follow=true;
            Turn(boolean drill,String question,boolean attach,int ticket){
                this.drill=drill;this.question=question;this.ticket=ticket;
                if(!drill)prompt.setText("");
                JSONArray history=histories.get(id);
                if(history==null||history.length()==0)messages.removeAllViews();
                messages.addView(userBubble((drill?"出一道同难度练习":question)+(attach?"  · 已附图":"")));
                a.space(messages,7);
                bubble.addView(activity);bubble.addView(content);messages.addView(bubble);a.space(messages,7);
                scroller.setOnTouchListener((v,e)->{
                    if(e.getActionMasked()==MotionEvent.ACTION_DOWN)follow=false;
                    if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL)
                        follow=messages.getHeight()-scroller.getScrollY()-scroller.getHeight()<a.dp(36);
                    return false;
                });
                bottom();
            }
            void bottom(){
                scroller.post(()->{
                    if(follow&&ticket==generation&&dialog.isShowing())scroller.scrollTo(0,messages.getHeight());
                });
            }
            void receive(String delta)throws IOException{
                if(generation!=ticket)throw new InterruptedIOException();
                received.append(delta);
            }
            @Override public void run(){
                if(ticket!=generation||pending!=this||!dialog.isShowing())return;
                int n=received.length();
                long elapsed=(android.os.SystemClock.elapsedRealtime()-start)/1000;
                activity.setText("AI 助教  ·  "+(drill?"正在出题":n==0?"等待回复":"正在回答")+
                    "  "+elapsed+" 秒"+(n>0?"  ·  "+n+" 字":""));
                if(n!=shown&&(follow||drill)){
                    // Throttle view updates so an event per token never floods the main looper.
                    if(!drill){
                        String current=received.toString();
                        content.removeAllViews();
                        if(current.length()<6000)markdown.render(content,current);
                        else content.addView(a.text(current,15,INK));
                    }
                    shown=n;bottom();
                }
                scroller.postDelayed(this,n<2500?120:300);
            }
            void finish(){
                scroller.removeCallbacks(this);scroller.setOnTouchListener(null);
                pending=null;setBusy(false);
            }
            void interrupted(String message){
                finish();
                if(!drill){
                    prompt.setText(question);prompt.setSelection(question.length());
                    if(received.length()>0)formatReply(bubble,received.toString());
                    else bubble.removeAllViews();
                }else bubble.removeAllViews();
                bubble.addView(a.text(message,13,GOLD));
                status.setText("本次未加入对话记录");
                if(follow)scroller.post(()->{if(pending==null)scroller.scrollTo(0,messages.getHeight());});
            }
        }
        void setBusy(boolean value){
            busy=value;send.setText(value?"停止":"发送");config.setEnabled(!value);
            pictures.setEnabled(!value);similar.setEnabled(!value);prompt.setEnabled(!value);
        }
        void submit(boolean drill){
            if(busy)return;
            if(loading){toast("请稍等，正在读取配置");return;}
            if(key.isEmpty()){configure(this::redraw);return;}
            String question=prompt.getText().toString().trim();
            if(!drill&&question.isEmpty()){status.setText("输入问题或选择一条提示");return;}
            boolean attach=pictures.isChecked();
            if(drill&&!attach&&Practice.images(item)>0){
                a.rounded(new android.app.AlertDialog.Builder(a).setTitle("这道题包含题图")
                    .setMessage("仿题可能需要图中的数据。附图会将本题图片发给 "+uriHost(endpoint)+"。")
                    .setNegativeButton("取消",null).setNeutralButton("仅题干",(d,i)->request(true,false,""))
                    .setPositiveButton("附图生成",(d,i)->{pictures.setChecked(true);request(true,true,"");}));
            }else request(drill,attach,question);
        }
        void request(boolean drill,boolean attach,String question){
            if(busy||!dialog.isShowing())return;
            final String base=endpoint,secret=key,selected=model;
            final boolean streaming=a.prefs.getBoolean("tutor.stream",true);
            String angleKey="practice.angle."+id;
            int angle=drill?a.prefs.getInt(angleKey,Practice.firstAngle(id)):0;
            int ticket=++generation;
            android.view.inputmethod.InputMethodManager ime=(android.view.inputmethod.InputMethodManager)
                a.getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
            if(ime!=null)ime.hideSoftInputFromWindow(prompt.getWindowToken(),0);
            setBusy(true);status.setText("可以随时停止，已发送的请求可能计费。");
            Turn turn=new Turn(drill,question,attach,ticket);
            pending=turn;turn.run();
            if(!histories.containsKey(id))histories.put(id,new JSONArray());
            JSONArray history=histories.get(id);
            JSONArray context=new JSONArray();
            for(int i=Math.max(0,history.length()-12);i<history.length();i++)context.put(history.opt(i));
            new Thread(()->{
                try{
                    JSONObject data=Practice.request(item,selected,attach,drill,angle,context,question,Tutor.this::image);
                    if(streaming)data.put("stream",true);
                    String answer=post(base,secret,data,ticket,turn::receive);
                    JSONObject task=drill?Practice.parse(answer,item.optInt("number")!=15):null;
                    if(task!=null)task.put("source",id).put("localKey","task."+UUID.randomUUID());
                    JSONObject user=new JSONObject().put("role","user").put("content",question);
                    JSONObject assistant=new JSONObject().put("role","assistant").put("content",answer);
                    a.runOnUiThread(()->{
                        if(generation!=ticket||a.isDestroyed())return;
                        turn.finish();
                        if(drill){
                            a.prefs.edit().putInt(angleKey,Practice.nextAngle(angle)).apply();
                            exercises.put(id,task);redraw();
                            if(dialog.isShowing())exercise(task);
                            else toast("同类练习已生成，可回到助教查看");
                        }
                        else{
                            history.put(user).put(assistant);
                            formatReply(turn.bubble,answer);replies.put(assistant,turn.bubble);
                            status.setText("提问发送题干与近期对话，服务商可能计费。");
                            if(turn.shown>0)turn.bottom();
                            else if(turn.follow)scroller.post(()->{
                                if(generation==ticket)scroller.scrollTo(0,turn.bubble.getTop());
                            });
                        }
                    });
                }catch(Exception error){
                    String reason=String.valueOf(error.getMessage());
                    a.runOnUiThread(()->{
                        if(generation!=ticket||a.isDestroyed())return;
                        turn.interrupted("length".equals(reason)?"达到模型输出上限，回复未完成。":
                            error instanceof EOFException?"连接提前中断，未收到完整回复。":
                            error instanceof JSONException&&drill?"仿题格式不完整，请重试或更换模型。":
                            reason.matches("HTTP [0-9]+")?reason+(attach?"，请检查模型是否支持图片。":"，请检查接口及额度。")+
                                (streaming&&reason.matches("HTTP (400|422)")?"也可关闭流式回复后重试。":""):
                            "请求未完成，请检查网络和服务商配置。");
                    });
                }
            }).start();
        }
    }
    static String uriHost(String base){return URI.create(base).getHost();}
    void exercise(JSONObject original){
        String key=original.optString("localKey");
        JSONObject task=a.notes.store.contains(key)?a.notes.read(key):original;
        LinearLayout panel=a.box(false);Dialog d=a.sheet(panel);
        LinearLayout head=a.box(true);panel.addView(head);
        a.add(head,a.bold("同类练习",17,INK),1.5f);
        String localKey=task.optString("localKey");
        TextView keep=a.button("加入题本",()->{});
        Runnable update=()->{
            boolean saved=a.notes.store.contains(localKey);
            keep.setText(saved?"已入题本":"加入题本");keep.setEnabled(!saved);
            a.style(keep,SOFT,saved?GREEN:TEAL);
        };
        update.run();
        keep.setOnClickListener(v->{a.notes.save(localKey,task);update.run();toast("已保存到我的题本");});
        d.setOnDismissListener(x->{
            if(a.notes.store.contains(localKey))a.notes.save(localKey,task);
            JSONObject latest=exercises.get(task.optString("source"));
            if(latest!=null&&localKey.equals(latest.optString("localKey")))exercises.put(task.optString("source"),task);
        });
        a.add(head,keep,1.3f);a.add(head,a.button("返回",d::dismiss),1);
        panel.addView(a.text("AI 生成，答案供核对。此次练习不计入真题进度。",12,MUTED));
        ScrollView scroller=new ScrollView(a);LinearLayout body=a.box(false);scroller.addView(body);
        panel.addView(scroller,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
        markdown.render(body,task.optString("stem"));
        JSONArray choices=task.optJSONArray("options");
        TextView feedback=a.bold("",15,TEAL);
        String[] pick={task.optString("pick")};
        LinearLayout answers=a.box(false);body.addView(answers);
        if(choices.length()>0){
            Runnable recolor=()->{
                for(int i=0;i<answers.getChildCount();i++){
                    boolean active=pick[0].equals("ABCD".substring(i,i+1));
                    View option=answers.getChildAt(i);
                    option.setBackground(a.fill(active?SOFT:BG,9));
                    option.setSelected(active);
                    ((TextView)((LinearLayout)option).getChildAt(0)).setText(active?"✓ "+pick[0]:"ABCD".substring(i,i+1));
                }
            };
            for(int i=0;i<4;i++){
                String letter="ABCD".substring(i,i+1);
                LinearLayout option=a.box(true);option.setFocusable(true);option.setMinimumHeight(a.dp(44));
                option.addView(a.bold(letter,15,TEAL));
                LinearLayout optionBody=a.box(false);markdown.render(optionBody,choices.optString(i),false);
                a.add(option,optionBody,1);
                option.setOnClickListener(v->{
                    pick[0]=letter;recolor.run();feedback.setText("");
                    try{task.put("pick",letter);}catch(JSONException ignored){}
                });
                option.setGravity(Gravity.CENTER_VERTICAL);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT);
                lp.bottomMargin=a.dp(5);answers.addView(option,lp);
            }
            recolor.run();
        }else{
            EditText draft=input("写下分步答案",task.optString("draft"));draft.setSingleLine(false);
            draft.setMinLines(3);answers.addView(draft);
            a.watch(draft,new Change(){public void afterTextChanged(android.text.Editable s){
                try{task.put("draft",s.toString());}catch(JSONException ignored){}
            }});
        }
        body.addView(feedback);
        LinearLayout solution=a.box(false);
        solution.addView(a.bold("参考答案",15,TEAL));
        markdown.render(solution,task.optString("answer"));
        solution.addView(a.bold("解析",15,TEAL));
        markdown.render(solution,task.optString("explanation"));
        solution.setVisibility(View.GONE);body.addView(solution);
        TextView check=a.button("核对答案与解析",()->{
            if(choices.length()>0&&pick[0].isEmpty()){toast("请先选择一个选项");return;}
            feedback.setText(choices.length()==0?"对照参考答案自评":pick[0].equals(task.optString("answer"))?"回答正确":"再检查一下推导");
            solution.setVisibility(View.VISIBLE);scroller.post(()->scroller.smoothScrollTo(0,feedback.getTop()));
        });
        a.style(check,TEAL,PAPER);panel.addView(check);
    }
}
