package fit.indicflow.keyboard;
public final class FlowTextTest {
    static int n=0;
    static void eq(Object expected,Object actual){n++;if(!expected.equals(actual))throw new AssertionError("Expected ["+expected+"] got ["+actual+"]");}
    static String f(String text,FlowText.Mode mode){return FlowText.format(text,mode,true,true,"fachs=FACHS\ngithub=GitHub",true);}
    public static void main(String[] args){
        eq(FlowText.Mode.EMAIL,FlowText.context("com.google.android.gm",false,false));
        eq(FlowText.Mode.CHAT,FlowText.context("com.whatsapp",false,false));
        eq(FlowText.Mode.NOTES,FlowText.context("com.google.android.keep",false,false));
        eq(FlowText.Mode.CODE,FlowText.context("com.termux",false,false));
        eq(FlowText.Mode.RAW,FlowText.context("com.whatsapp",true,false));
        eq("Mujhe kal meeting mein jana hai.",f("मुझे कल मीटिंग में जाना है।",FlowText.Mode.CHAT));
        eq("Aaje maare gym javanu chhe.",f("આજે મારે જિમ જવાનું છે.",FlowText.Mode.CHAT));
        eq("I will send the file",f("um I will uh send the file",FlowText.Mode.CHAT));
        eq("Meet Tuesday.",f("meet Monday, sorry Tuesday",FlowText.Mode.EMAIL));
        eq("I am sorry for that",f("I am sorry for that",FlowText.Mode.CHAT));
        eq("Send 5 files",f("send 4 rather 5 files",FlowText.Mode.CHAT));
        eq("Hi Het,\n\nI am going to send it.",f("hi Het, I am gonna send it",FlowText.Mode.EMAIL));
        eq("Plan\n• test\n• ship.",f("plan bullet point test bullet point ship",FlowText.Mode.NOTES));
        eq("FACHS on GitHub",f("fachs on github",FlowText.Mode.CHAT));
        eq("um foo",f("um foo",FlowText.Mode.CODE));
        eq("um foo",f("um foo",FlowText.Mode.RAW));
        eq(" world",FlowText.insertion("hello","world"));
        eq("!",FlowText.insertion("hello","!"));
        eq(false,FlowText.sentenceStart("hello "));
        eq(true,FlowText.sentenceStart("hello. "));
        eq("hello",FlowText.format("hello",FlowText.Mode.CHAT,false,true,"",false));
        eq("१२३",FlowText.format("१२३",FlowText.Mode.RAW,true,true,"",true));
        System.out.println(n+" checks passed");
    }
}
