package org.trillionnium.hepta.local;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A finite complete mathematical-request grammar, not general natural-language
 * understanding. Unrecognized clauses stay unsupported. A model reply, supplied
 * answer or screen text cannot select the goal. Project license: MIT.
 */
final class CalculatorTaskMath {
    private static final int MAX_OWNER=4096,MAX_EXPRESSION=256,MAX_OPERATIONS=32,
            MAX_DEPTH=16,MAX_BITS=512,MAX_DIGITS=32,MAX_SCALE=12;
    private static final Pattern CHINESE=Pattern.compile(
            "^(?:请(?:帮我)?|帮我)?(?:(?:在|用|使用)计算器(?:应用|APP|App|app)?(?:中|里)?(?:通过页面按键|通过按键)?)?(?:计算|算出)\\s*(.+)$");
    private static final Pattern ENGLISH=Pattern.compile(
            "^(?:please\\s+)?(?:use\\s+(?:the\\s+)?calculator\\s+to\\s+)?(?:calculate|compute)\\s+(.+)$",Pattern.CASE_INSENSITIVE);
    private static final String KEY_PREFIX="先用清除键清除当前算式，再依次点击";
    private CalculatorTaskMath(){}

    static final class Goal {
        final String ownerSha256,contractSha256,expression,expectedDecimal;
        final BigDecimal expected;
        final List<String> requestedKeys;
        final boolean integerOutput,summaryResultOnly;
        private Goal(String owner,Expression math,List<String> keys,boolean integer,boolean only){
            ownerSha256=sha(owner);expression=math.canonical;expected=math.value.decimal();
            expectedDecimal=plain(expected);requestedKeys=Collections.unmodifiableList(new ArrayList<String>(keys));
            integerOutput=integer;summaryResultOnly=only;
            contractSha256=sha("hepta.calculator-explicit-arithmetic.v1\n"+ownerSha256+"\n"+expression+"\n"
                    +expectedDecimal+"\n"+requestedKeys.toString()+"\n"+integer+"\n"+only);
        }
        boolean requiresKeySequence(){return !requestedKeys.isEmpty();}
    }
    static Goal recognize(String owner){
        try{return parseOwner(owner);}catch(IllegalArgumentException unsupported){return null;}
        catch(ArithmeticException unsupported){return null;}
    }
    private static Goal parseOwner(String owner){
        require(owner!=null&&!owner.isEmpty()&&owner.length()<=MAX_OWNER&&wellFormed(owner));
        String request=owner.trim();require(!request.isEmpty());
        String[] sentences=request.split("[。\\r\\n]+",-1);
        String first=sentences[0].trim();boolean english=false;
        Matcher primary=CHINESE.matcher(first);
        if(!primary.matches()){
            primary=ENGLISH.matcher(first);require(primary.matches());english=true;
        }
        String text=primary.group(1).trim();
        if(text.endsWith("？")||text.endsWith("?")||english&&text.endsWith("."))text=text.substring(0,text.length()-1).trim();
        String[] suffixes={"并读取屏幕结果","并读出屏幕结果","并读取结果","并读出结果","并告诉我结果","的结果"};
        for(String suffix:suffixes)if(text.endsWith(suffix)){
            text=text.substring(0,text.length()-suffix.length()).trim();
            if(text.endsWith("，")||text.endsWith(","))text=text.substring(0,text.length()-1).trim();
            break;
        }
        Expression expression=expression(text);require(expression.operations>0);
        // Rounded fractions, scientific functions, percentages, units and
        // implicit multiplication are outside this exact-decimal v1 contract.
        BigDecimal expected=expression.value.decimal();
        List<String> requestedKeys=new ArrayList<String>();boolean integer=false,only=false;
        for(int i=1;i<sentences.length;i++){
            String sentence=sentences[i].trim();
            if(sentence.isEmpty())continue;
            require(!english);
            String[] clauses=sentence.split("[；;]",-1);
            for(String raw:clauses){
                String clause=raw.trim();require(!clause.isEmpty());
                if(clause.startsWith(KEY_PREFIX)){
                    require(requestedKeys.isEmpty());
                    requestedKeys.addAll(keys(clause.substring(KEY_PREFIX.length()),expression.canonical));
                }else if("读取计算器屏幕实际显示的结果，最终summary仅输出该十进制整数结果，保留页面使用的千位分隔符".equals(clause)){
                    integer=true;only=true;
                }else if("最终summary仅输出屏幕结果".equals(clause)){
                    only=true;
                }else if(!safeClause(clause))throw new IllegalArgumentException("unsupported instruction clause");
            }
        }
        if(integer)expected.toBigIntegerExact();
        return new Goal(owner,expression,requestedKeys,integer,only);
    }
    private static boolean safeClause(String clause){
        return "只允许打开、点击、等待、结束".equals(clause)
                ||"只允许点击、等待、结束".equals(clause)
                ||"不输入，不滚动".equals(clause)
                ||"读取计算器屏幕实际显示的结果".equals(clause)
                ||"读取屏幕结果".equals(clause)||"读出屏幕结果".equals(clause)
                ||"保留页面使用的千位分隔符".equals(clause)
                ||"不得用心算或模型自报代替屏幕结果".equals(clause)
                ||"如果按键不可见或出现协议、登录、权限确认，报告受阻并停止".equals(clause)
                ||"不接受协议，不登录，不授予权限，不删除历史，不修改设置".equals(clause);
    }
    private static List<String> keys(String clause,String expression){
        String[] words=clause.split("[、,，]",-1);
        // The required leading clear also consumes one of the 256 accepted keys.
        require(words.length>=4&&words.length<MAX_EXPRESSION);
        List<String> out=new ArrayList<String>();out.add("clear");StringBuilder entered=new StringBuilder();
        for(int i=0;i<words.length;i++){
            String word=words[i].trim(),token;
            if(i==words.length-1){
                require("等号".equals(word)||"=".equals(word)||"＝".equals(word));out.add("=");continue;
            }
            token=keyToken(word);require(token!=null&&!token.equals("=")&&!token.equals("clear"));
            out.add(token);entered.append(token);
        }
        require(expression(entered.toString()).canonical.equals(expression));return out;
    }
    static String keyToken(String word){
        if(word==null)return null;
        if(word.length()==1&&word.charAt(0)>='０'&&word.charAt(0)<='９')word=Character.toString((char)('0'+word.charAt(0)-'０'));
        word=word.replace('－','-').replace('＊','*').replace('／','/').replace('．','.');
        if(word.matches("[0-9]"))return word;
        if("加号".equals(word)||"+".equals(word)||"＋".equals(word))return "+";
        if("减号".equals(word)||"-".equals(word)||"−".equals(word))return "-";
        if("乘号".equals(word)||"×".equals(word)||"*".equals(word))return "*";
        if("除号".equals(word)||"÷".equals(word)||"/".equals(word))return "/";
        if("小数点".equals(word)||".".equals(word))return ".";
        if("左括号".equals(word)||"(".equals(word)||"（".equals(word))return "(";
        if("右括号".equals(word)||")".equals(word)||"）".equals(word))return ")";
        if("等号".equals(word)||"=".equals(word)||"＝".equals(word))return "=";
        if("清除".equals(word)||"清除键".equals(word)||"AC".equals(word))return "clear";
        return null;
    }

    static final class Expression {
        final String canonical;final Fraction value;final int operations;
        Expression(String text,Fraction value,int operations){canonical=text;this.value=value;this.operations=operations;}
    }
    static Expression expression(String input){
        require(input!=null&&input.length()<=MAX_EXPRESSION&&wellFormed(input));
        String source=input.replace("加上","+").replace("减去","-").replace("乘以","*").replace("除以","/")
                .replace("加","+").replace("减","-").replace("乘","*");
        StringBuilder normalized=new StringBuilder();
        for(int i=0;i<source.length();i++){
            char c=source.charAt(i);
            if(space(c)){
                int next=i+1;while(next<source.length()&&space(source.charAt(next)))next++;
                require(normalized.length()==0||next==source.length()
                        ||!numericPart(normalized.charAt(normalized.length()-1))||!numericPart(source.charAt(next)));
                continue;
            }
            if(c>='０'&&c<='９')c=(char)('0'+c-'０');
            if(c=='＋')c='+';if(c=='−'||c=='－')c='-';
            if(c=='×'||c=='＊')c='*';if(c=='÷'||c=='／')c='/';
            if(c=='（')c='(';if(c=='）')c=')';if(c=='．')c='.';if(c=='，')c=',';
            require(c>='0'&&c<='9'||"+-*/().,".indexOf(c)>=0);normalized.append(c);
        }
        Parser p=new Parser(normalized.toString());Fraction value=p.sum(0);
        require(p.position==p.source.length());return new Expression(p.canonical.toString(),value,p.operations);
    }
    static String observedExpression(String text){
        if(text==null)return null;
        try{
            String value=text.trim();
            if(value.endsWith("=")||value.endsWith("＝"))value=value.substring(0,value.length()-1).trim();
            Expression math=expression(value);return math.operations>0?math.canonical:null;
        }catch(IllegalArgumentException unsupported){return null;}
    }
    static BigDecimal displayedNumber(String raw){
        if(raw==null||raw.length()>128||!wellFormed(raw))return null;
        String text=raw.trim().replace('−','-').replace('－','-').replace('，',',');
        if(!text.matches("[+-]?(?:0|[1-9][0-9]{0,63}|[1-9][0-9]{0,2}(?:,[0-9]{3})+)(?:\\.[0-9]{1,12})?"))return null;
        try{
            BigDecimal result=new BigDecimal(text.replace(",",""));return result.precision()<=64?result:null;
        }catch(NumberFormatException unsupported){return null;}
    }
    private static final class Parser {
        final String source;final StringBuilder canonical=new StringBuilder();int position,operations;
        Parser(String source){this.source=source;require(!source.isEmpty());}
        Fraction sum(int depth){
            require(depth<=MAX_DEPTH);Fraction value=product(depth);
            while(has('+')||has('-')){char op=take();count();Fraction right=product(depth);
                value=op=='+'?value.add(right):value.subtract(right);}
            return value;
        }
        Fraction product(int depth){
            Fraction value=unary(depth);
            while(has('*')||has('/')){char op=take();count();Fraction right=unary(depth);
                value=op=='*'?value.multiply(right):value.divide(right);}
            return value;
        }
        Fraction unary(int depth){
            require(depth<=MAX_DEPTH);
            if(has('+')||has('-')){char sign=take();Fraction v=unary(depth+1);return sign=='-'?v.negate():v;}
            if(has('(')){take();Fraction value=sum(depth+1);require(has(')'));take();return value;}
            int start=position,digits=0,scale=0;
            while(position<source.length()&&(digit(source.charAt(position))||source.charAt(position)==',')){
                if(digit(source.charAt(position)))digits++;position++;
            }
            String integer=source.substring(start,position);
            require(integer.isEmpty()||integer.matches("[0-9]+")||integer.matches("[1-9][0-9]{0,2}(?:,[0-9]{3})+"));
            if(has('.')){
                position++;int decimalStart=position;
                while(position<source.length()&&digit(source.charAt(position))){position++;digits++;scale++;}
                require(position>decimalStart);
            }
            require(position>start&&digits>0&&digits<=MAX_DIGITS&&scale<=MAX_SCALE);
            BigDecimal value;
            try{value=new BigDecimal(source.substring(start,position).replace(",",""));}
            catch(NumberFormatException invalid){throw new IllegalArgumentException("invalid decimal",invalid);}
            canonical.append(plain(value));return Fraction.of(value);
        }
        boolean has(char c){return position<source.length()&&source.charAt(position)==c;}
        char take(){char c=source.charAt(position++);canonical.append(c);return c;}
        void count(){require(++operations<=MAX_OPERATIONS);}
    }
    private static final class Fraction {
        final BigInteger numerator,denominator;
        Fraction(BigInteger n,BigInteger d){
            require(d.signum()!=0);if(d.signum()<0){n=n.negate();d=d.negate();}
            BigInteger gcd=n.gcd(d);n=n.divide(gcd);d=d.divide(gcd);
            require(n.bitLength()<=MAX_BITS&&d.bitLength()<=MAX_BITS);numerator=n;denominator=d;
        }
        static Fraction of(BigDecimal v){
            int scale=v.scale();return scale<0?new Fraction(v.unscaledValue().multiply(BigInteger.TEN.pow(-scale)),BigInteger.ONE)
                    :new Fraction(v.unscaledValue(),BigInteger.TEN.pow(scale));
        }
        Fraction add(Fraction x){return new Fraction(numerator.multiply(x.denominator).add(x.numerator.multiply(denominator)),denominator.multiply(x.denominator));}
        Fraction subtract(Fraction x){return add(x.negate());}
        Fraction multiply(Fraction x){return new Fraction(numerator.multiply(x.numerator),denominator.multiply(x.denominator));}
        Fraction divide(Fraction x){return new Fraction(numerator.multiply(x.denominator),denominator.multiply(x.numerator));}
        Fraction negate(){return new Fraction(numerator.negate(),denominator);}
        BigDecimal decimal(){
            try{
                BigDecimal v=new BigDecimal(numerator).divide(new BigDecimal(denominator)).stripTrailingZeros();
                require(v.precision()<=64&&v.scale()<=MAX_SCALE&&plain(v).length()<=96&&displayedNumber(plain(v))!=null);return v;
            }catch(ArithmeticException unsupported){throw new IllegalArgumentException("non-terminating exact result",unsupported);}
        }
    }
    static String sha(String value){
        try{
            byte[] bytes=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            char[] hex="0123456789abcdef".toCharArray();StringBuilder out=new StringBuilder(64);
            for(byte b:bytes){out.append(hex[(b&255)>>>4]);out.append(hex[b&15]);}return out.toString();
        }catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
    private static String plain(BigDecimal value){return value.signum()==0?"0":value.stripTrailingZeros().toPlainString();}
    private static boolean digit(char c){return c>='0'&&c<='9';}
    private static boolean space(char c){return c==' '||c=='\t'||c=='\r'||c=='\n'||c=='\u3000';}
    private static boolean numericPart(char c){return digit(c)||c>='０'&&c<='９'||c=='.'||c=='．'||c==','||c=='，';}
    private static boolean wellFormed(String value){
        for(int i=0;i<value.length();i++){
            char c=value.charAt(i);
            if(c==0||c<32&&c!='\t'&&c!='\r'&&c!='\n'||c>=0x202a&&c<=0x202e||c>=0x2066&&c<=0x2069)return false;
            if(Character.isHighSurrogate(c)){if(++i>=value.length()||!Character.isLowSurrogate(value.charAt(i)))return false;}
            else if(Character.isLowSurrogate(c))return false;
        }return true;
    }
    private static void require(boolean condition){if(!condition)throw new IllegalArgumentException("unsupported exact calculator request");}
}
