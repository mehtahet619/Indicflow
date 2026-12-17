package fit.indicflow.keyboard;
import java.util.*;
import java.util.regex.*;
final class Romanizer {
    private static final Map<String,String> WORDS = new HashMap<>();
    private static final Map<Integer,String> CONS = new HashMap<>(), VOWELS = new HashMap<>(), MARKS = new HashMap<>(), NUKTA = new HashMap<>(), PRE = new HashMap<>();
    private static void put(Map<Integer,String> m,int start,String values){int i=start;for(String s:values.split(" "))m.put(i++,s);}
    static {
        String pairs="मैं=main में=mein हूँ=hoon हूं=hoon है=hai हैं=hain था=tha थी=thi थे=the मुझे=mujhe तुम्हें=tumhe तुम्हारे=tumhare आपको=aapko आप=aap आज=aaj कल=kal और=aur नहीं=nahi करना=karna करने=karne करेंगे=karenge चाहिए=chahiye रहा=raha रही=rahi जाना=jana जाने=jane वाला=wala वाली=wali बात=baat ठीक=theek बहुत=bahut क्या=kya क्यों=kyun कैसे=kaise ये=ye यह=yeh वह=woh दोस्त=dost शुक्रिया=shukriya धन्यवाद=dhanyavaad मीटिंग=meeting जिम=gym कोड=code प्रोजेक्ट=project ऐप=app ईमेल=email टेस्ट=test टीम=team वर्कआउट=workout फिटनेस=fitness कल्चर=culture फाइल=file कंप्यूटर=computer प्लीज=please मैंने=maine तुमने=tumne हमने=humne कर=kar करो=karo करके=karke करता=karta करती=karti अपना=apna अपने=apne समय=samay काम=kaam बताओ=batao सकता=sakta सकती=sakti वक्त=waqt હું=hu છું=chhu છે=chhe છો=chho આજે=aaje કાલે=kaale મારે=maare મને=mane તમારે=tamaare તમે=tame આપણે=aapne અને=ane નથી=nathi નહીં=nahi શું=shu કેમ=kem જવાનું=javanu કરવાનું=karvanu કરવું=karvu જવું=javu થઈ=thai થાય=thay ગયું=gayu બહુ=bahu સારું=saru માટે=maate પણ=pan બસ=bas જિમ=gym મીટિંગ=meeting કોડ=code પ્રોજેક્ટ=project એપ=app ઈમેલ=email વર્કઆઉટ=workout ટીમ=team";
        for(String pair:pairs.split(" ")){String[] p=pair.split("=");WORDS.put(p[0],p[1]);}
        put(CONS,21,"k kh g gh ng ch chh j jh ny t th d dh n t th d dh n n p ph b bh m y r r l l l v sh sh s h");
        put(VOWELS,4,"a a aa i ee u oo ri li e e e ai o o o au");
        put(VOWELS,96,"ri li");
        put(MARKS,62,"aa i ee u oo ri ri e e e ai o o o au");
        put(MARKS,98,"li li");
        NUKTA.put(21,"q");NUKTA.put(22,"kh");NUKTA.put(23,"gh");NUKTA.put(28,"z");NUKTA.put(33,"r");NUKTA.put(34,"rh");NUKTA.put(43,"f");NUKTA.put(47,"y");
        put(PRE,88,"q kh gh z r rh f y");
    }
    private static final Pattern INDIC = Pattern.compile("[\\u0900-\\u0963\\u0971-\\u097F]+|[\\u0A81-\\u0AE3\\u0AF9-\\u0AFF]+");
    static String word(String w) {
        if (WORDS.containsKey(w)) return WORDS.get(w);
        int base=w.charAt(0)<0x0a80?0x0900:0x0a80;
        int[] a=w.chars().map(x->x-base).toArray();
        StringBuilder b=new StringBuilder();
        for(int i=0;i<a.length;) {
            int v=a[i];String c=CONS.get(v);if(c==null&&base==0x0900)c=PRE.get(v);
            if(c!=null){
                i++;if(i<a.length&&a[i]==0x3c){c=NUKTA.getOrDefault(v,c);i++;}
                if(i<a.length&&a[i]==0x4d){i++;b.append(c);}
                else if(i<a.length&&MARKS.containsKey(a[i])){b.append(c).append(MARKS.get(a[i++]));}
                else{b.append(c);if(i<a.length||a.length==1)b.append('a');}
                continue;
            }
            if(VOWELS.containsKey(v))b.append(VOWELS.get(v));
            else if(MARKS.containsKey(v))b.append(MARKS.get(v));
            else if(v==1||v==2)b.append(i+1<a.length&&a[i+1]>=0x2a&&a[i+1]<=0x2e?'m':'n');
            else if(v==3)b.append('h');
            else if(v!=0x3c&&v!=0x4d)b.append(w.charAt(i));
            i++;
        }
        return b.toString();
    }
    static String convert(String text){
        Matcher m=INDIC.matcher(text);StringBuffer out=new StringBuffer();
        while(m.find())m.appendReplacement(out,Matcher.quoteReplacement(word(m.group())));
        m.appendTail(out);String s=out.toString().replace('।','.').replace('॥','.');
        StringBuilder b=new StringBuilder();for(char c:s.toCharArray()){
            if(c>=0x0966&&c<=0x096f)c=(char)('0'+c-0x0966);
            if(c>=0x0ae6&&c<=0x0aef)c=(char)('0'+c-0x0ae6);
            b.append(c);
        }return b.toString();
    }
}
