package com.jcw690290.zjalgorithm;

import java.util.*;
import static com.jcw690290.zjalgorithm.Markdown.*;

public final class MarkdownTest {
    private static int checks;
    static void check(boolean ok){
        if(!ok)throw new AssertionError("Markdown check "+(checks+1));
        checks++;
    }
    public static void main(String[] args){
        List<Block> b=parse("## 递归推演\n\n**关键**：`n * 2`，*返回* ~~旧值~~\n\n"+
            "> 注意边界\n\n3. 第一步\n   - 子项\n4. 结束\n\n---");
        check(b.size()==7&&b.get(0).level==2);
        Rich rich=b.get(1).rich;
        check(rich.text.toString().equals("关键：n * 2，返回 旧值"));
        check(rich.runs.size()==4);
        check(rich.runs.get(0).style==Format.BOLD);
        check(rich.runs.get(1).style==Format.CODE);
        check(rich.runs.get(2).style==Format.ITALIC);
        check(rich.runs.get(3).style==Format.STRIKE);
        check(b.get(2).quote==1);
        check(b.get(3).marker.equals("3. ")&&b.get(5).marker.equals("4. "));
        check(b.get(4).indent==2&&b.get(4).marker.equals("• "));
        check(b.get(6).divider);
        String sample="for i in range(4):\n    print(i, '**x**', '$n^2$')  # 注释\n";
        Block code=parse("```python\n"+sample+"```").get(0);
        check("python".equals(code.language)&&code.code.equals(sample));
        check(parse("~~~py\n    a = 2").get(0).code.startsWith("    a = 2"));
        check(parse("    if a < b:").get(0).code.equals("if a < b:\n"));
        Block table=parse("| i | **操作** |\n|---|---|\n| 1 | `b = a` |\n| 2 | a \\| b |").get(0);
        check(table.rows.size()==3&&table.rows.get(2).size()==2);
        check(table.rows.get(1).get(1).runs.get(0).style==Format.CODE);
        check(table.rows.get(2).get(1).text.toString().equals("a | b"));
        check(parse("[说明](https://example.org)").get(0).rich.text.toString().contains("https://example.org"));
        check(!parse("![图](https://example.org/image)").get(0).rich.text.toString().contains("https"));
        check(parse("<script>1</script>").get(0).rich.text.toString().contains("<script>"));
        check(parse("a &lt; b").get(0).rich.text.toString().equals("a < b"));
        check(parse("$O(n^2)$").get(0).rich.text.toString().equals("O(n²)"));
        check(parse("`$n^2$`").get(0).rich.text.toString().equals("$n^2$"));
        check(parse("$2^20$").get(0).rich.text.toString().equals("2^20"));
        check(parse("价格 $3 或 $5").get(0).rich.text.toString().equals("价格 $3 或 $5"));
        String large=String.join("",Collections.nCopies(250,"- 原文\n"));
        check(parse(large).get(0).rich.text.toString().equals(large));
        System.out.println("PASS "+checks+" Markdown checks");
    }
}
