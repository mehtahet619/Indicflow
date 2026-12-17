package fit.indicflow.keyboard;

import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.inputmethodservice.InputMethodService;
import android.os.*;
import android.speech.*;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.*;

public class FlowKeyboard extends InputMethodService {
    private SharedPreferences prefs; private LinearLayout root,keys; private TextView status,preview; private Button speak,insert,downloadModel,provider,source, cancel; private LinearLayout recovery,voiceActions; private int bg,letterBg,actionBg,accentBg,ink,muted,accentInk;  private boolean localAttempt;
    private SpeechRecognizer recognizer; private final Handler handler=new Handler(Looper.getMainLooper());
    private String pending="",language="en-IN",before=""; private boolean listening,working,shift,symbols,privateField=true;
    private int generation,selectionStart=-1,selectionEnd=-1,originalStart=-1,originalEnd=-1;
    private FlowText.Mode selected=FlowText.Mode.AUTO, captureMode=FlowText.Mode.CHAT;
    private InputConnection target; private boolean roman,smart; private String vocab; private Runnable timeout;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(){super.onCreate();prefs=getSharedPreferences(MainActivity.PREF,MODE_PRIVATE);}
    private void palette(){
        boolean dark=(getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES;
        bg=dark?0xff202124:0xffdfe3ec;letterBg=dark?0xff3c4043:0xffffffff;
        actionBg=dark?0xff51565c:0xffc4cbd8;accentBg=dark?0xffa8c7fa:0xffc2e7ff;
        ink=dark?0xfff1f3f4:0xff202124;muted=dark?0xffc4c7c5:0xff414956;accentInk=0xff123154;
    }
    private android.graphics.drawable.Drawable keyBg(int color,int radius){
        android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();
        shape.setColor(color);shape.setCornerRadius(dp(radius));
        return new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x330080ff),shape,null);
    }
    private TextView label(String s,int color,int size){TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);t.setPadding(dp(8),dp(3),dp(8),dp(3));return t;}
    private LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setOrientation(0);r.setGravity(Gravity.CENTER_VERTICAL);return r;}
    private Button key(LinearLayout r,String s,Runnable fn,float weight){
        return key(r,s,fn,weight,false,false,48);
    }
    private Button key(LinearLayout r,String s,Runnable fn,float weight,boolean special,boolean accent,int height){
        Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextSize(height<=40?13:19);
        b.setGravity(Gravity.CENTER);b.setIncludeFontPadding(false);b.setSingleLine(true);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(dp(2),0,dp(2),0);
        b.setStateListAnimator(null);b.setElevation(0);b.setBackground(keyBg(accent?accentBg:special?actionBg:letterBg,special?18:8));
        b.setTextColor(new android.content.res.ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},new int[]{muted,accent?accentInk:ink}));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(height),weight);lp.setMargins(dp(2),dp(3),dp(2),dp(3));r.addView(b,lp);
        b.setOnClickListener(v->fn.run());return b;
    }
    private void gap(LinearLayout r,float weight){r.addView(new View(this),new LinearLayout.LayoutParams(0,1,weight));}
    private Spinner spinner(String[] values){
        Context themed=new android.view.ContextThemeWrapper(this,android.R.style.Theme_Material);
        Spinner s=new Spinner(themed);
        ArrayAdapter<String> a=new ArrayAdapter<String>(themed,android.R.layout.simple_spinner_item,values){
            @Override public View getView(int position,View view,android.view.ViewGroup parent){TextView t=(TextView)super.getView(position,view,parent);t.setTextColor(ink);t.setTextSize(13);t.setPadding(dp(6),0,0,0);return t;}
            @Override public View getDropDownView(int position,View view,android.view.ViewGroup parent){TextView t=(TextView)super.getDropDownView(position,view,parent);t.setTextColor(ink);t.setBackgroundColor(bg);return t;}
        };
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);s.setBackgroundTintList(android.content.res.ColorStateList.valueOf(muted));return s;
    }
    @Override public View onCreateInputView(){
        palette();root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(5),dp(4),dp(5),dp(6));root.setBackgroundColor(bg);
        LinearLayout options=row();
        Button settings=key(options,"⚙",()->{reset();ready();Intent i=new Intent(this,MainActivity.class);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);},0.65f,true,false,38);settings.setTextSize(20);settings.setContentDescription("IndicFlow settings");
        Spinner lang=spinner(new String[]{"English","Hindi","Gujarati"});String[] codes={"en-IN","hi-IN","gu-IN"};int li=Arrays.asList(codes).indexOf(prefs.getString("lang","en-IN"));lang.setSelection(Math.max(0,li));
        lang.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> a){}public void onItemSelected(AdapterView<?> a,View v,int p,long id){if(!language.equals(codes[p])){reset();language=codes[p];prefs.edit().putString("lang",language).apply();ready();}}});
        language=codes[Math.max(0,li)];options.addView(lang,new LinearLayout.LayoutParams(0,dp(40),1.5f));
        Spinner mode=spinner(new String[]{"Auto","Chat","Email","Notes","Code","Raw"});mode.setSelection(selected.ordinal());mode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> a){}public void onItemSelected(AdapterView<?> a,View v,int p,long id){selected=FlowText.Mode.values()[p];if(!working&&!listening&&pending.isEmpty())ready();}});options.addView(mode,new LinearLayout.LayoutParams(0,dp(40),1.15f));
        source=key(options,"Offline",this::speechOptions,1.1f,true,false,38);source.setContentDescription("Speech recognition mode");
        speak=key(options,"Mic",this::voice,0.9f,true,true,38);speak.setContentDescription("Start voice typing");
        root.addView(options);
        status=label("",muted,12);root.addView(status);
        preview=label("",ink,16);preview.setBackground(keyBg(letterBg,12));preview.setMaxLines(3);preview.setMovementMethod(new android.text.method.ScrollingMovementMethod());preview.setVisibility(View.GONE);root.addView(preview);
        voiceActions=row();
        cancel=key(voiceActions,"Cancel",()->{reset();ready();},1,true,false,36);
        insert=key(voiceActions,"Insert text",this::commitPending,1,true,true,36);
        root.addView(voiceActions);voiceActions.setVisibility(View.GONE);
        recovery=row();
        downloadModel=key(recovery,"Offline download",this::downloadOffline,1,true,false,38);
        provider=key(recovery,"Use system speech",this::chooseSystem,1,true,true,38);
        recovery.setVisibility(View.GONE);root.addView(recovery);
        keys=new LinearLayout(this);keys.setOrientation(1);root.addView(keys);drawKeys();ready();return root;
    }
    private void drawKeys(){
        if(keys==null)return;keys.removeAllViews();
        String[] rows=symbols?new String[]{"1234567890","@#$%&-+()","!?.,:;/"}:new String[]{"qwertyuiop","asdfghjkl","zxcvbnm"};
        for(int ri=0;ri<rows.length;ri++){
            LinearLayout r=row();
            if(ri==1)gap(r,0.5f);
            if(ri==2)key(r,symbols?"ABC":shift?"⬆":"⇧",()->{if(symbols)symbols=false;else shift=!shift;drawKeys();},1.5f,true,false,48).setContentDescription("Shift or letters");
            for(char ch:rows[ri].toCharArray()){String s=String.valueOf(shift?Character.toUpperCase(ch):ch);key(r,s,()->{manual(s);if(shift&&!symbols){shift=false;drawKeys();}},1);}
            if(ri==1)gap(r,0.5f);
            if(ri==2)key(r,"⌫",this::backspace,1.5f,true,false,48).setContentDescription("Backspace");
            keys.addView(r);
        }
        LinearLayout bottom=row();
        key(bottom,symbols?"ABC":"?123",()->{symbols=!symbols;drawKeys();},1.4f,true,false,48).setTextSize(14);
        key(bottom,",",()->manual(","),0.8f,true,false,48);
        key(bottom,"◎",()->{reset();ready();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker();},0.9f,true,false,48).setContentDescription("Switch keyboard");
        Button space=key(bottom,"English",()->manual(" "),4.3f,false,false,48);space.setTextSize(13);space.setTextColor(muted);space.setContentDescription("Space");
        key(bottom,".",()->manual("."),0.8f,true,false,48);
        key(bottom,"↵",()->manual("\n"),1.4f,true,true,48).setContentDescription("New line");
        keys.addView(bottom);
    }
    private void backspace(){reset();InputConnection c=getCurrentInputConnection();if(c!=null){CharSequence s=c.getSelectedText(0);if(s!=null&&s.length()>0)c.commitText("",1);else c.deleteSurroundingTextInCodePoints(1,0);}ready();}
    private void speechOptions(){
        if(privateField)return;
        if(prefs.getBoolean("online",false)){
            reset();prefs.edit().putBoolean("online",false).apply();ready();message("Offline mode selected. Tap Mic to dictate.");
        }else offerRecovery("Internet is allowed only in system speech mode. Your speech provider may process audio online.");
    }
    private void manual(String s){reset();InputConnection c=getCurrentInputConnection();if(c!=null)c.commitText(s,1);ready();}
    private boolean sensitive(EditorInfo e){if(e==null)return true;int cls=e.inputType&InputType.TYPE_MASK_CLASS, v=e.inputType&InputType.TYPE_MASK_VARIATION;if(cls!=InputType.TYPE_CLASS_TEXT)return true;return v==InputType.TYPE_TEXT_VARIATION_PASSWORD||v==InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD||v==InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD||(e.imeOptions&EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)!=0;}
    private FlowText.Mode mode(){EditorInfo e=getCurrentInputEditorInfo();if(e!=null){int v=e.inputType&InputType.TYPE_MASK_VARIATION;if(v==InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS||v==InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS||v==InputType.TYPE_TEXT_VARIATION_URI||(e.imeOptions&EditorInfo.IME_MASK_ACTION)==EditorInfo.IME_ACTION_SEARCH)return FlowText.Mode.RAW;}if(selected!=FlowText.Mode.AUTO)return selected;if(!prefs.getBoolean("context",true)||e==null)return FlowText.Mode.CHAT;return FlowText.context(e.packageName,false,false);}
    private void message(String s){if(status!=null)status.setText(s);}
    private void ready(){if(recovery!=null)recovery.setVisibility(View.GONE);if(voiceActions!=null)voiceActions.setVisibility(View.GONE);if(speak!=null){speak.setText("Mic");speak.setEnabled(!privateField);}if(source!=null){source.setText(prefs.getBoolean("online",false)?"System":"Offline");source.setEnabled(!privateField);}if(insert!=null)insert.setEnabled(false);if(preview!=null){preview.setText("");preview.setVisibility(View.GONE);}message(privateField?"Voice off in private fields":mode().name()+" • "+(prefs.getBoolean("online",false)?"System speech (may use internet)":"Offline • tap Offline to use internet"));}
    private void closeRecognizer(){if(timeout!=null){handler.removeCallbacks(timeout);timeout=null;}SpeechRecognizer r=recognizer;recognizer=null;if(r!=null){try{r.cancel();}catch(Exception ignored){}try{r.destroy();}catch(Exception ignored){}}}
    private void reset(){generation++;closeRecognizer();listening=false;working=false;pending="";before="";target=null;vocab=null;}
    @Override public void onStartInput(EditorInfo e,boolean restarting){super.onStartInput(e,restarting);reset();privateField=sensitive(e);selectionStart=e==null?-1:e.initialSelStart;selectionEnd=e==null?-1:e.initialSelEnd;ready();}
    @Override public void onStartInputView(EditorInfo e,boolean restarting){super.onStartInputView(e,restarting);privateField=sensitive(e);ready();}
    @Override public void onFinishInputView(boolean finishingInput){reset();ready();super.onFinishInputView(finishingInput);}
    @Override public void onFinishInput(){reset();privateField=true;ready();super.onFinishInput();}
    @Override public void onDestroy(){reset();super.onDestroy();}
    @Override public void onUpdateSelection(int oldS,int oldE,int newS,int newE,int candidatesS,int candidatesE){super.onUpdateSelection(oldS,oldE,newS,newE,candidatesS,candidatesE);selectionStart=newS;selectionEnd=newE;if(target!=null&&(newS!=originalStart||newE!=originalEnd)){reset();ready();message("Cursor moved; dictation discarded.");}}
    private void voice(){if(privateField)return;if(listening){listening=false;working=true;speak.setEnabled(false);speak.setText("…");message("Finishing speech…");try{recognizer.stopListening();}catch(Exception e){fail("Could not stop speech");}return;}if(working)return;reset();ready();
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){message("Grant mic permission in the IndicFlow app.");return;}
        target=getCurrentInputConnection();if(target==null){message("No active text field.");return;}
        originalStart=selectionStart;originalEnd=selectionEnd;
        if(originalStart<0||originalEnd<0){reset();ready();message("Editor does not report its cursor; switch editors.");return;}
        try{CharSequence b=target.getTextBeforeCursor(32,0);before=b==null?"":b.toString();}catch(Exception e){before="";}
        captureMode=mode();roman=prefs.getBoolean("roman",true);smart=prefs.getBoolean("smart",true);vocab=prefs.getString("vocab",MainActivity.VOCAB);
        try{boolean allow=prefs.getBoolean("online",false);boolean local=!allow&&SpeechRecognizer.isOnDeviceRecognitionAvailable(this);localAttempt=!allow;if(local){recognizer=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);}else if(allow&&SpeechRecognizer.isRecognitionAvailable(this)){recognizer=SpeechRecognizer.createSpeechRecognizer(this);}else{if(!allow)offerRecovery("No on-device speech service for this phone.");else fail("System speech service unavailable. Enable or update your phone speech provider.");return;}
            final int token=generation;recognizer.setRecognitionListener(new RecognitionListener(){
                public void onReadyForSpeech(Bundle b){if(token==generation&&listening)message("Listening • tap Stop when done");}
                public void onBeginningOfSpeech(){}public void onRmsChanged(float r){}public void onBufferReceived(byte[] b){}
                public void onEndOfSpeech(){if(token==generation){listening=false;working=true;speak.setEnabled(false);speak.setText("…");message("Formatting…");}}
                public void onError(int e){if(token!=generation)return;if(localAttempt&&(e==SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED||e==SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE||e==SpeechRecognizer.ERROR_CLIENT||e==SpeechRecognizer.ERROR_SERVER||e==SpeechRecognizer.ERROR_NETWORK||e==SpeechRecognizer.ERROR_NETWORK_TIMEOUT)){offerRecovery(error(e));}else fail(error(e));}
                public void onResults(Bundle b){if(token!=generation)return;ArrayList<String> a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(a==null||a.isEmpty()){fail("No speech detected.");return;}String out=FlowText.format(a.get(0),captureMode,roman,smart,vocab,FlowText.sentenceStart(before));generation++;closeRecognizer();listening=false;working=false;pending=out;speak.setEnabled(true);speak.setText("Mic");insert.setEnabled(!out.isEmpty());voiceActions.setVisibility(out.isEmpty()?View.GONE:View.VISIBLE);preview.setText(out);preview.setVisibility(out.isEmpty()?View.GONE:View.VISIBLE);message(out.isEmpty()?"No text detected":"Preview • tap Insert to type");}
                public void onPartialResults(Bundle b){if(token==generation&&listening){ArrayList<String> a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(a!=null&&!a.isEmpty()){preview.setText(a.get(0));preview.setVisibility(View.VISIBLE);}}}
                public void onEvent(int e,Bundle b){}
            });Intent i=speechIntent(local);listening=true;speak.setText("Stop");voiceActions.setVisibility(View.VISIBLE);insert.setEnabled(false);message(local?"Starting on-device speech…":"Starting system speech (provider may use internet)…");recognizer.startListening(i);timeout=()->{if(token==generation)fail("Speech timed out; try a shorter phrase.");};handler.postDelayed(timeout,90000);
        }catch(Exception e){if(localAttempt)offerRecovery("Offline speech service could not start.");else fail("System speech service unavailable. Check language and permissions.");}}
    private Intent speechIntent(boolean local){
        Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,language);
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true);
        i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,local);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1);
        return i;
    }
    private void offerRecovery(String why){
        reset();ready();
        message(why+" Download the language model, or select system speech (audio may be sent to your speech provider).");
        if(recovery!=null){
            recovery.setVisibility(View.VISIBLE);
            downloadModel.setEnabled(Build.VERSION.SDK_INT>=33&&SpeechRecognizer.isOnDeviceRecognitionAvailable(this));
            provider.setEnabled(SpeechRecognizer.isRecognitionAvailable(this));
        }
    }
    private void chooseSystem(){
        if(privateField)return;
        // A deliberate tap after the disclosure opts in; never retry audio automatically.
        prefs.edit().putBoolean("online",true).apply();
        reset();ready();message("System speech enabled. Audio may use internet. Tap Mic to record again. Turn off in IndicFlow settings anytime.");
    }
    private void downloadOffline(){
        if(privateField)return;
        if(Build.VERSION.SDK_INT<33||!SpeechRecognizer.isOnDeviceRecognitionAvailable(this)){offerRecovery("Offline download not supported by this phone.");return;}
        reset();prefs.edit().putBoolean("online",false).apply();ready();final int token=generation;
        try{
            recognizer=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
            Intent i=speechIntent(true);
            if(Build.VERSION.SDK_INT>=34){
                recognizer.triggerModelDownload(i,getMainExecutor(),new ModelDownloadListener(){
                    public void onProgress(int progress){if(token==generation)message("Downloading offline model: "+progress+"%");}
                    public void onSuccess(){if(token==generation){reset();ready();message("Offline language ready. Tap Mic.");}}
                    public void onScheduled(){if(token==generation){reset();ready();message("Download scheduled by phone. Try Mic after the model is ready.");}}
                    public void onError(int error){if(token==generation)offerRecovery("Offline model download failed ("+error+").");}
                });
                message("Requesting offline language download…");
            }else{
                recognizer.triggerModelDownload(i);
                message("Offline download requested. Your speech provider manages installation. Try Mic again after download.");
            }
        }catch(Exception e){offerRecovery("Your speech provider could not download this model.");}
    }
    private String error(int e){switch(e){case SpeechRecognizer.ERROR_NETWORK:case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:return "Speech provider network error. Check mobile data and try again.";case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:return "Microphone permission missing.";case SpeechRecognizer.ERROR_NO_MATCH:case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:return "No speech detected.";case SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED:case SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE:return localAttempt?"Selected language unavailable offline.":"Selected language unavailable in system speech. Try another language or update your speech provider.";default:return "Speech recognition failed ("+e+"). Try again.";}}
    private void fail(String s){reset();ready();message(s);}
    private void commitPending(){if(pending.isEmpty()||privateField)return;InputConnection c=getCurrentInputConnection();if(c==null||c!=target||selectionStart!=originalStart||selectionEnd!=originalEnd){fail("Editor changed. Dictate again.");return;}try{CharSequence b=c.getTextBeforeCursor(32,0);String now=b==null?"":b.toString();if(!before.equals(now)){fail("Text changed. Dictate again.");return;}String text=captureMode==FlowText.Mode.RAW||captureMode==FlowText.Mode.CODE?pending:FlowText.insertion(before,pending);boolean ok=c.commitText(text,1);reset();ready();message(ok?"Inserted • not sent":"Editor rejected text.");}catch(Exception e){fail("Could not insert into this editor.");}}
}
