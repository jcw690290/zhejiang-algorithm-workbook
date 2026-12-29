package com.jcw690290.zjalgorithm;

import android.content.*;
import android.graphics.Typeface;
import android.text.*;
import android.text.style.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.regex.*;
import static android.view.ViewGroup.LayoutParams.*;
import static com.jcw690290.zjalgorithm.MainActivity.*;

final class MarkdownViews {
    final MainActivity a;
    MarkdownViews(MainActivity activity){a=activity;}
    private static void span(SpannableString s,Object style,int from,int to){
        s.setSpan(style,from,to,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
    private static SpannableString rich(Markdown.Rich r){
        SpannableString s=new SpannableString(r.text.toString());
        for(Markdown.Run run:r.runs){
            int l=run.start,h=run.end;
            switch(run.style){
            case CODE:
                span(s,new TypefaceSpan("monospace"),l,h);
                span(s,new BackgroundColorSpan(SOFT),l,h);
                span(s,new ForegroundColorSpan((dark?0xff87edda:0xff075e57)),l,h);break;
            case BOLD:span(s,new StyleSpan(Typeface.BOLD),l,h);break;
            case ITALIC:span(s,new StyleSpan(Typeface.ITALIC),l,h);break;
            case STRIKE:span(s,new StrikethroughSpan(),l,h);break;
            case LINK:span(s,new ForegroundColorSpan(TEAL),l,h);break;
            }
        }
        return s;
    }
    void copy(String label,String raw){
        android.content.ClipboardManager clipboard=(android.content.ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText(label,raw));
        if(android.os.Build.VERSION.SDK_INT<33)Toast.makeText(a,"已复制"+label,Toast.LENGTH_SHORT).show();
    }
    void render(LinearLayout parent,String raw){render(parent,raw,true);}
    void render(LinearLayout parent,String raw,boolean selectable){
        for(Markdown.Block b:Markdown.parse(raw)){
            LinearLayout line=a.box(true);line.setGravity(Gravity.TOP);
            line.setPadding(a.dp(Math.min(b.indent,4)*7),0,0,0);
            if(b.quote>0){
                line.setBackground(a.fill((dark?0xff283340:0xffedf4f5),5));
                View stripe=new View(a);stripe.setBackgroundColor(TEAL);line.addView(stripe,a.dp(3),MATCH_PARENT);
            }
            if(!b.marker.isEmpty())line.addView(a.bold(b.marker,14,TEAL));
            View v;
            if(b.code!=null)v=code(b,selectable);
            else if(!b.rows.isEmpty())v=table(b,selectable);
            else if(b.divider){
                v=new View(a);v.setMinimumHeight(a.dp(1));v.setBackgroundColor(0xffcfdbdf);
            }else{
                TextView prose=a.text("",b.level==0?15:Math.max(15,20-b.level),b.quote>0?MUTED:INK);
                if(b.level>0)prose.setTypeface(Typeface.DEFAULT_BOLD);
                prose.setText(rich(b.rich));prose.setTextIsSelectable(selectable);v=prose;
            }
            line.addView(v,new LinearLayout.LayoutParams(0,WRAP_CONTENT,1));
            if(b.level>0||b.divider)a.space(parent,5);
            parent.addView(line,MATCH_PARENT,WRAP_CONTENT);
            if(b.code!=null||!b.rows.isEmpty()||b.divider)a.space(parent,6);
        }
    }
    private View table(Markdown.Block b,boolean selectable){
        HorizontalScrollView strip=new HorizontalScrollView(a);strip.setFillViewport(true);
        TableLayout grid=new TableLayout(a);grid.setStretchAllColumns(true);
        for(int i=0;i<b.rows.size();i++){
            TableRow row=new TableRow(a);
            row.setBackgroundColor(i==0?SOFT:i%2==1?PAPER:(dark?0xff262936:0xffe9eff2));
            for(Markdown.Rich cell:b.rows.get(i)){
                TextView t=a.text("",13,i==0?TEAL:INK);
                if(i==0)t.setTypeface(Typeface.DEFAULT_BOLD);
                t.setPadding(a.dp(9),a.dp(7),a.dp(9),a.dp(7));
                t.setMaxWidth(a.dp(230));t.setText(rich(cell));t.setTextIsSelectable(selectable);row.addView(t);
            }
            grid.addView(row);
        }
        strip.addView(grid);return strip;
    }
    private View code(Markdown.Block b,boolean selectable){
        LinearLayout panel=a.box(false);panel.setBackground(a.fill(0xff161828,10));
        LinearLayout header=a.box(true);header.setPadding(a.dp(6),0,a.dp(6),0);
        TextView lang=a.bold(b.language.isEmpty()?"代码":b.language,12,0xff8cebd5);
        lang.setSingleLine();lang.setEllipsize(TextUtils.TruncateAt.END);a.add(header,lang,1);
        if(selectable){
            TextView copy=a.button("复制代码",()->copy("代码",b.code));
            a.style(copy,0xff24455b,0xffffffff);copy.setTextSize(12);copy.setMinHeight(a.dp(34));header.addView(copy);
        }
        panel.addView(header);
        HorizontalScrollView strip=new HorizontalScrollView(a);
        TextView code=a.text("",14,0xffeff6ff);code.setTypeface(Typeface.MONOSPACE);
        code.setTextIsSelectable(selectable);code.setPadding(a.dp(11),a.dp(4),a.dp(11),a.dp(10));
        String value=b.code.endsWith("\n")?b.code.substring(0,b.code.length()-1):b.code;
        code.setText(python(value,b.language));
        strip.addView(code);panel.addView(strip);return panel;
    }
    private static final Pattern PY=Pattern.compile(
        "(#[^\\n]*)|(\"[^\"\\n]*+\"|'[^'\\n]*+')|"+
        "\\b(def|return|if|else|elif|for|while|break|continue|in|is|not|and|or|import|from|as|class|pass|try|except|with|True|False|None)\\b"+
        "|\\b(print|range|len|int|str|list|dict|input|sum|enumerate|min|max|sorted)\\b|\\b[0-9]+\\b");
    static CharSequence python(String code,String language){
        if(!language.matches("(?i)py|python3?")||code.length()>12000)return code;
        SpannableString s=new SpannableString(code);
        Matcher m=PY.matcher(code);
        while(m.find()){
            int color=m.group(1)!=null?0xff9db7c4:m.group(2)!=null?0xffb7e9a3:
                m.group(3)!=null?0xffe9b0ff:m.group(4)!=null?0xff75e1df:0xffffcc7c;
            span(s,new ForegroundColorSpan(color),m.start(),m.end());
        }
        return s;
    }
}
