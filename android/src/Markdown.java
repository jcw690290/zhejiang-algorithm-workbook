package com.jcw690290.zjalgorithm;

import java.util.*;
import java.util.regex.*;
import org.commonmark.node.*;
import org.commonmark.parser.Parser;
import org.commonmark.ext.gfm.strikethrough.*;
import org.commonmark.ext.gfm.tables.*;

/** Layout model shared by native chat and practice. No HTML or remote resource loading. */
final class Markdown {
    private static final Parser PARSER=Parser.builder().extensions(Arrays.asList(
        TablesExtension.create(),StrikethroughExtension.create())).build();
    enum Format { BOLD, ITALIC, CODE, STRIKE, LINK }
    static final class Run {
        final Format style;
        final int start,end;
        Run(Format style,int start,int end){this.style=style;this.start=start;this.end=end;}
    }
    static final class Rich {
        final StringBuilder text=new StringBuilder();
        final List<Run> runs=new ArrayList<>();
        void add(String value){text.append(value);}
        void span(Format style,int start){
            if(style!=null&&text.length()>start)runs.add(new Run(style,start,text.length()));
        }
    }
    static final class Block {
        final Rich rich=new Rich();
        final List<List<Rich>> rows=new ArrayList<>();
        int level,indent,quote;
        String language,code,marker="";
        boolean divider;
    }
    private final List<Block> out=new ArrayList<>();
    private int cells;
    static List<Block> parse(String source){
        if(source.length()<=48000){
            try{
                Markdown renderer=new Markdown();
                renderer.walk(PARSER.parse(source),0,0,0);
                if(!renderer.out.isEmpty())return renderer.out;
            }catch(RuntimeException | StackOverflowError ignored){
                // Preserve the full reply as selectable plain text on malformed or excessive nesting.
            }
        }
        Block fallback=new Block();fallback.rich.add(source);return Collections.singletonList(fallback);
    }
    private Block block(int indent,int quote){
        if(out.size()>=240)throw new IllegalArgumentException();
        Block b=new Block();b.indent=indent;b.quote=quote;out.add(b);return b;
    }
    private void walk(Node node,int indent,int quote,int depth){
        if(depth>24)throw new IllegalArgumentException();
        if(node instanceof ListBlock){
            int number=node instanceof OrderedList?((OrderedList)node).getStartNumber():0;
            for(Node child=node.getFirstChild();child!=null;child=child.getNext()){
                int first=out.size();
                walk(child,indent+1,quote,depth+1);
                if(first<out.size())out.get(first).marker=node instanceof OrderedList?(number++)+". ":"• ";
            }
        }else if(node instanceof Document||node instanceof ListItem||node instanceof BlockQuote){
            for(Node child=node.getFirstChild();child!=null;child=child.getNext())
                walk(child,indent,quote+(node instanceof BlockQuote?1:0),depth+1);
        }else{
            Block b=block(indent,quote);
            if(node instanceof TableBlock){
                for(Node section=node.getFirstChild();section!=null;section=section.getNext()){
                    for(Node row=section.getFirstChild();row!=null;row=row.getNext()){
                        List<Rich> values=new ArrayList<>();
                        for(Node cell=row.getFirstChild();cell!=null;cell=cell.getNext()){
                            if(++cells>480)throw new IllegalArgumentException();
                            Rich value=new Rich();inline(cell,value,0);values.add(value);
                        }
                        b.rows.add(values);
                    }
                }
            }else if(node instanceof FencedCodeBlock){
                FencedCodeBlock code=(FencedCodeBlock)node;
                b.language=code.getInfo().trim().split("\\s+",2)[0];b.code=code.getLiteral();
            }else if(node instanceof IndentedCodeBlock){
                b.language="";b.code=((IndentedCodeBlock)node).getLiteral();
            }else if(node instanceof ThematicBreak)b.divider=true;
            else if(node instanceof HtmlBlock)b.rich.add(((HtmlBlock)node).getLiteral());
            else{
                if(node instanceof Heading)b.level=((Heading)node).getLevel();
                inline(node,b.rich,0);
            }
        }
    }
    private static void inline(Node n,Rich r,int depth){
        if(depth>40)throw new IllegalArgumentException();
        int start=r.text.length();Format fmt=null;
        if(n instanceof Text)r.add(math(((Text)n).getLiteral()));
        else if(n instanceof Code){r.add(((Code)n).getLiteral());fmt=Format.CODE;}
        else if(n instanceof SoftLineBreak||n instanceof HardLineBreak)r.add("\n");
        else if(n instanceof HtmlInline){
            String raw=((HtmlInline)n).getLiteral();
            r.add(raw.matches("(?i)<br\\s*/?>")?"\n":raw);
        }else{
            if(n instanceof StrongEmphasis)fmt=Format.BOLD;
            if(n instanceof Emphasis)fmt=Format.ITALIC;
            if(n instanceof Strikethrough)fmt=Format.STRIKE;
            if(n instanceof Image)r.add("[图片 ");
            for(Node child=n.getFirstChild();child!=null;child=child.getNext())inline(child,r,depth+1);
            if(n instanceof Image)r.add("]");
            if(n instanceof Link){
                String url=((Link)n).getDestination();
                if(url.startsWith("https://")||url.startsWith("http://")){
                    if(!url.equals(r.text.substring(start)))r.add(" ("+url+")");
                    fmt=Format.LINK;
                }
            }
        }
        r.span(fmt,start);
    }
    private static final Pattern MATH=Pattern.compile("\\$([^$\\n]{1,150})\\$");
    private static String math(String raw){
        if(raw.indexOf('$')<0)return raw;
        Matcher m=MATH.matcher(raw);StringBuffer result=new StringBuffer();
        while(m.find()){
            String v=m.group(1).replace("\\times","×").replace("\\cdot","·")
                .replace("\\leq","≤").replace("\\geq","≥").replace("\\neq","≠")
                .replace("\\rightarrow","→").replace("\\log","log")
                .replaceAll("\\^2(?![0-9.])","²").replaceAll("\\^3(?![0-9.])","³");
            if(v.contains("\\")||v.trim().isEmpty()||!v.trim().equals(v))continue;
            m.appendReplacement(result,Matcher.quoteReplacement(v));
        }
        m.appendTail(result);return result.toString();
    }
}
