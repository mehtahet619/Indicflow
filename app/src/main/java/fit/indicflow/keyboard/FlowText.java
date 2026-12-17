package fit.indicflow.keyboard;
import java.util.*;
import java.util.regex.*;

/** Local, bounded, deterministic formatter. Never reads or sends editor contents. */
public final class FlowText {
    public enum Mode { AUTO, CHAT, EMAIL, NOTES, CODE, RAW }
    private static final Pattern CORRECTION = Pattern.compile("(?i)\\b([\\p{L}\\p{N}]+)\\s*,?\\s+(?:sorry|rather|i mean)\\s*,?\\s+([\\p{L}\\p{N}]+)\\b");
    public static Mode context(String pkg, boolean emailField, boolean searchField) {
        String p=pkg==null?"":pkg.toLowerCase(Locale.ROOT);
        if(emailField||searchField)return Mode.RAW;
        if(p.contains("gmail")||p.contains("com.google.android.gm")||p.contains("outlook")||p.contains("email")||p.contains("mail"))return Mode.EMAIL;
        if(p.contains("whatsapp")||p.contains("telegram")||p.contains("messaging")||p.contains("signal")||p.contains("discord")||p.contains("instagram"))return Mode.CHAT;
        if(p.contains("termux")||p.contains("codeeditor")||p.contains("acode"))return Mode.CODE;
        if(p.contains("keep")||p.contains("notion")||p.contains("notes")||p.contains("docs"))return Mode.NOTES;
        return Mode.CHAT;
    }
    private static String term(String s,String key,String replacement){
        return s.replaceAll("(?iu)(?<![\\p{L}\\p{N}_])"+Pattern.quote(key)+"(?![\\p{L}\\p{N}_])",Matcher.quoteReplacement(replacement));
    }
    private static String caseFirst(String s){return s.isEmpty()?s:Character.toUpperCase(s.charAt(0))+s.substring(1);}
    private static boolean terminal(String s){return s.matches("(?s).*?[.!?…।]$");}
    private static String corrections(String s){
        Set<String> days=new HashSet<>(Arrays.asList("monday","tuesday","wednesday","thursday","friday","saturday","sunday"));
        Matcher m=CORRECTION.matcher(s);StringBuffer b=new StringBuffer();
        while(m.find()){
            String a=m.group(1).toLowerCase(Locale.ROOT),c=m.group(2).toLowerCase(Locale.ROOT);
            boolean safe=(days.contains(a)&&days.contains(c))||(a.matches("[0-9]+")&&c.matches("[0-9]+"));
            m.appendReplacement(b,Matcher.quoteReplacement(safe?m.group(2):m.group()));
        }m.appendTail(b);return b.toString();
    }
    public static String format(String raw,Mode mode,boolean roman,boolean smart,String vocabulary, boolean sentenceStart){
        String s=raw==null?"":raw.trim(); if(s.isEmpty())return s;
        if(mode==Mode.RAW||mode==Mode.CODE)return s;
        if(roman)s=Romanizer.convert(s);
        if(smart){
            s=s.replaceAll("(?iu),\\s*(?:um+|uh+|erm+)\\s*,", " ");
            s=s.replaceAll("(?iu)(?<![\\p{L}\\p{N}])(?:um+|uh+|erm+)(?![\\p{L}\\p{N}])[, ]*", "");
            s=corrections(s);
            s=term(s,"new paragraph","\n\n");s=term(s,"new line","\n");s=term(s,"question mark","?");s=term(s,"full stop",".");s=term(s,"exclamation mark","!");
            if(mode==Mode.NOTES)s=term(s,"bullet point","\n• ");
            if(mode==Mode.EMAIL){
                s=term(s,"gonna","going to");s=term(s,"wanna","want to");
                s=s.replaceFirst("(?i)^(hi|hello|dear) ([\\p{L}]+)[, ]+", "$1 $2,\n\n");
            }
            s=s.replaceAll("[ \\t]+"," ").replaceAll(" *\\n *","\n").replaceAll(" +([,.!?;:])","$1").trim();
        }
        if(vocabulary!=null){for(String line:vocabulary.split("\\n")){int i=line.indexOf('=');if(i>0){String k=line.substring(0,i).trim(),v=line.substring(i+1).trim();if(!k.isEmpty()&&!v.isEmpty()&&k.length()<=100&&v.length()<=100)s=term(s,k,v);}}}
        if(smart && sentenceStart)s=caseFirst(s);
        if(smart && !s.isEmpty() && (mode==Mode.EMAIL||mode==Mode.NOTES) && !terminal(s)&&!s.endsWith(":"))s+=".";
        return s;
    }
    public static boolean sentenceStart(String before){return before==null||before.isEmpty()||before.endsWith("\n")||before.trim().matches("(?s).*[.!?।]$");}
    public static String insertion(String before,String text){
        if(text.isEmpty()||before==null||before.isEmpty())return text;
        char c=before.charAt(before.length()-1),d=text.charAt(0);
        return !Character.isWhitespace(c)&&!Character.isWhitespace(d)&&",.!?;:)]}".indexOf(d)<0&&"([{/@".indexOf(c)<0?" "+text:text;
    }
}
