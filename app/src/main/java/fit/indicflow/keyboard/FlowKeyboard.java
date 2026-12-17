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
    private SharedPreferences prefs; private LinearLayout root,keys; private TextView status,preview; private Button speak,insert;
    private SpeechRecognizer recognizer; private final Handler handler=new Handler(Looper.getMainLooper());
    private String pending="",language="en-IN",before=""; private boolean listening,working,shift,symbols,privateField=true;
    private int generation,selectionStart=-1,selectionEnd=-1,originalStart=-1,originalEnd=-1;
    private FlowText.Mode selected=FlowText.Mode.AUTO, captureMode=FlowText.Mode.CHAT;
    private InputConnection target; private boolean roman,smart; private String vocab; private Runnable timeout;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(){super.onCreate();prefs=getSharedPreferences(MainActivity.PREF,MODE_PRIVATE);}
    private TextView label(String s,int color,int size){TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);t.setPadding(dp(8),dp(3),dp(8),dp(3));return t;}
    private LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setOrientation(0);return r;}
    private Button key(LinearLayout r,String s,Runnable fn,float weight){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextSize(14);b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(0,0,0,0);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(44),weight);lp.setMargins(dp(1),dp(1),dp(1),dp(1));r.addView(b,lp);b.setOnClickListener(v->fn.run());return b;}
    private Spinner spinner(String[] values){Spinner s=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,values);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);return s;}
    @Override public View onCreateInputView(){root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(4),dp(4),dp(4),dp(4));root.setBackgroundColor(0xff101a18);
        status=label("IndicFlow",0xff8ce0b6,13);root.addView(status);
        LinearLayout options=row();Spinner lang=spinner(new String[]{"English","Hindi","Gujarati"});String[] codes={"en-IN","hi-IN","gu-IN"};int li=Arrays.asList(codes).indexOf(prefs.getString("lang","en-IN"));lang.setSelection(Math.max(0,li));lang.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> a){}public void onItemSelected(AdapterView<?> a,View v,int p,long id){language=codes[p];prefs.edit().putString("lang",language).apply();}});language=codes[Math.max(0,li)];options.addView(lang,new LinearLayout.LayoutParams(0,dp(42),1));
        Spinner mode=spinner(new String[]{"Auto","Chat","Email","Notes","Code","Raw"});mode.setSelection(selected.ordinal());mode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> a){}public void onItemSelected(AdapterView<?> a,View v,int p,long id){selected=FlowText.Mode.values()[p];if(!working&&!listening&&pending.isEmpty())ready();}});options.addView(mode,new LinearLayout.LayoutParams(0,dp(42),1));key(options,"Switch",()->{reset();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker();},0.8f);root.addView(options);
        preview=label("",0xffe5f6ee,15);preview.setMaxLines(4);preview.setMovementMethod(new android.text.method.ScrollingMovementMethod());preview.setVisibility(View.GONE);root.addView(preview);
        LinearLayout actions=row();speak=key(actions,"Speak",this::voice,1.4f);insert=key(actions,"Insert",this::commitPending,1);key(actions,"Cancel",()->{reset();ready();},1);root.addView(actions);
        keys=new LinearLayout(this);keys.setOrientation(1);root.addView(keys);drawKeys();ready();return root;}
    private void drawKeys(){if(keys==null)return;keys.removeAllViews();String[] rows=symbols?new String[]{"1234567890","@#$%&-+()","!?.,:;/"}:new String[]{"qwertyuiop","asdfghjkl","zxcvbnm"};for(String letters:rows){LinearLayout r=row();for(char c:letters.toCharArray()){String s=String.valueOf(shift?Character.toUpperCase(c):c);key(r,s,()->{manual(s);if(shift&&!symbols){shift=false;drawKeys();}},1);}keys.addView(r);}LinearLayout bottom=row();key(bottom,symbols?"ABC":"123",()->{symbols=!symbols;drawKeys();},1);key(bottom,"Shift",()->{shift=!shift;drawKeys();},1);key(bottom,"Space",()->manual(" "),2.1f);key(bottom,"⌫",()->{reset();InputConnection c=getCurrentInputConnection();if(c!=null){CharSequence s=c.getSelectedText(0);if(s!=null&&s.length()>0)c.commitText("",1);else c.deleteSurroundingTextInCodePoints(1,0);}ready();},1);key(bottom,"↵",()->manual("\n"),1);keys.addView(bottom);}
    private void manual(String s){reset();InputConnection c=getCurrentInputConnection();if(c!=null)c.commitText(s,1);ready();}
    private boolean sensitive(EditorInfo e){if(e==null)return true;int cls=e.inputType&InputType.TYPE_MASK_CLASS, v=e.inputType&InputType.TYPE_MASK_VARIATION;if(cls!=InputType.TYPE_CLASS_TEXT)return true;return v==InputType.TYPE_TEXT_VARIATION_PASSWORD||v==InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD||v==InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD||(e.imeOptions&EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)!=0;}
    private FlowText.Mode mode(){EditorInfo e=getCurrentInputEditorInfo();if(e!=null){int v=e.inputType&InputType.TYPE_MASK_VARIATION;if(v==InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS||v==InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS||v==InputType.TYPE_TEXT_VARIATION_URI||(e.imeOptions&EditorInfo.IME_MASK_ACTION)==EditorInfo.IME_ACTION_SEARCH)return FlowText.Mode.RAW;}if(selected!=FlowText.Mode.AUTO)return selected;if(!prefs.getBoolean("context",true)||e==null)return FlowText.Mode.CHAT;return FlowText.context(e.packageName,false,false);}
    private void message(String s){if(status!=null)status.setText(s);}
    private void ready(){if(speak!=null){speak.setText("Speak");speak.setEnabled(!privateField);}if(insert!=null)insert.setEnabled(false);if(preview!=null){preview.setText("");preview.setVisibility(View.GONE);}message(privateField?"Voice disabled in private / non-text fields":"IndicFlow • "+mode().name()+" • Tap Speak");}
    private void closeRecognizer(){if(timeout!=null){handler.removeCallbacks(timeout);timeout=null;}SpeechRecognizer r=recognizer;recognizer=null;if(r!=null){try{r.cancel();}catch(Exception ignored){}try{r.destroy();}catch(Exception ignored){}}}
    private void reset(){generation++;closeRecognizer();listening=false;working=false;pending="";before="";target=null;vocab=null;}
    @Override public void onStartInput(EditorInfo e,boolean restarting){super.onStartInput(e,restarting);reset();privateField=sensitive(e);selectionStart=e==null?-1:e.initialSelStart;selectionEnd=e==null?-1:e.initialSelEnd;ready();}
    @Override public void onStartInputView(EditorInfo e,boolean restarting){super.onStartInputView(e,restarting);privateField=sensitive(e);ready();}
    @Override public void onFinishInputView(boolean finishingInput){reset();ready();super.onFinishInputView(finishingInput);}
    @Override public void onFinishInput(){reset();privateField=true;ready();super.onFinishInput();}
    @Override public void onDestroy(){reset();super.onDestroy();}
    @Override public void onUpdateSelection(int oldS,int oldE,int newS,int newE,int candidatesS,int candidatesE){super.onUpdateSelection(oldS,oldE,newS,newE,candidatesS,candidatesE);selectionStart=newS;selectionEnd=newE;if(target!=null&&(newS!=originalStart||newE!=originalEnd)){reset();ready();message("Cursor moved; dictation discarded.");}}
    private void voice(){if(privateField)return;if(listening){listening=false;working=true;speak.setEnabled(false);speak.setText("Processing");message("Finishing speech…");try{recognizer.stopListening();}catch(Exception e){fail("Could not stop speech");}return;}if(working)return;reset();ready();
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){message("Grant mic permission in the IndicFlow app.");return;}
        target=getCurrentInputConnection();if(target==null){message("No active text field.");return;}
        originalStart=selectionStart;originalEnd=selectionEnd;
        if(originalStart<0||originalEnd<0){reset();ready();message("Editor does not report its cursor; switch editors.");return;}
        try{CharSequence b=target.getTextBeforeCursor(32,0);before=b==null?"":b.toString();}catch(Exception e){before="";}
        captureMode=mode();roman=prefs.getBoolean("roman",true);smart=prefs.getBoolean("smart",true);vocab=prefs.getString("vocab",MainActivity.VOCAB);
        try{boolean allow=prefs.getBoolean("online",false);boolean local=!allow&&SpeechRecognizer.isOnDeviceRecognitionAvailable(this);if(local){recognizer=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);}else if(allow&&SpeechRecognizer.isRecognitionAvailable(this)){recognizer=SpeechRecognizer.createSpeechRecognizer(this);}else{fail("No on-device speech service. Install offline languages or opt in to system speech.");return;}
            final int token=generation;recognizer.setRecognitionListener(new RecognitionListener(){
                public void onReadyForSpeech(Bundle b){if(token==generation&&listening)message("Listening • tap Stop when done");}
                public void onBeginningOfSpeech(){}public void onRmsChanged(float r){}public void onBufferReceived(byte[] b){}
                public void onEndOfSpeech(){if(token==generation){listening=false;working=true;speak.setEnabled(false);speak.setText("Processing");message("Formatting…");}}
                public void onError(int e){if(token==generation)fail(error(e));}
                public void onResults(Bundle b){if(token!=generation)return;ArrayList<String> a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(a==null||a.isEmpty()){fail("No speech detected.");return;}String out=FlowText.format(a.get(0),captureMode,roman,smart,vocab,FlowText.sentenceStart(before));generation++;closeRecognizer();listening=false;working=false;pending=out;speak.setEnabled(true);speak.setText("Speak");insert.setEnabled(!out.isEmpty());preview.setText(out);preview.setVisibility(out.isEmpty()?View.GONE:View.VISIBLE);message(out.isEmpty()?"No text detected":"Preview • tap Insert to type");}
                public void onPartialResults(Bundle b){if(token==generation&&listening){ArrayList<String> a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(a!=null&&!a.isEmpty()){preview.setText(a.get(0));preview.setVisibility(View.VISIBLE);}}}
                public void onEvent(int e,Bundle b){}
            });Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,language);i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true);i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,local);i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1);listening=true;speak.setText("Stop");message(local?"Starting on-device speech…":"Starting system speech (provider may use internet)…");recognizer.startListening(i);timeout=()->{if(token==generation)fail("Speech timed out; try a shorter phrase.");};handler.postDelayed(timeout,90000);
        }catch(Exception e){fail("Speech service unavailable. Check language and permissions.");}}
    private String error(int e){switch(e){case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:return "Microphone permission missing.";case SpeechRecognizer.ERROR_NO_MATCH:case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:return "No speech detected.";case SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED:case SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE:return "Language unavailable offline. Check your phone's speech settings.";default:return "Speech recognition failed ("+e+"). Try again.";}}
    private void fail(String s){reset();ready();message(s);}
    private void commitPending(){if(pending.isEmpty()||privateField)return;InputConnection c=getCurrentInputConnection();if(c==null||c!=target||selectionStart!=originalStart||selectionEnd!=originalEnd){fail("Editor changed. Dictate again.");return;}try{CharSequence b=c.getTextBeforeCursor(32,0);String now=b==null?"":b.toString();if(!before.equals(now)){fail("Text changed. Dictate again.");return;}String text=captureMode==FlowText.Mode.RAW||captureMode==FlowText.Mode.CODE?pending:FlowText.insertion(before,pending);boolean ok=c.commitText(text,1);reset();ready();message(ok?"Inserted • not sent":"Editor rejected text.");}catch(Exception e){fail("Could not insert into this editor.");}}
}
