package fit.indicflow.keyboard;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.speech.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Small foreground recording panel. Only starts after a user taps the floating microphone. */
public class VoiceActivity extends Activity {
    private long session;private SharedPreferences prefs;private SpeechRecognizer recognizer;
    private final Handler handler=new Handler(Looper.getMainLooper());private TextView status,preview;
    private Button mic,accept,system;private Spinner lang,mode;private String result="";private boolean recording,processing,finished,local;private int token;
    private final String[] codes={"en-IN","hi-IN","gu-IN"};
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private Button button(LinearLayout root,String title,Runnable action){Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setOnClickListener(v->action.run());root.addView(b);return b;}
    private Spinner spinner(LinearLayout root,String[] values){Spinner s=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,values);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);root.addView(s);return s;}
    private TextView label(LinearLayout root,String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(6),0,dp(6));root.addView(t);return t;}
    @Override public void onCreate(Bundle state){super.onCreate(state);session=getIntent().getLongExtra("session",-1);if(!FloatingFlow.valid(session)){finish();return;}prefs=getSharedPreferences(MainActivity.PREF,MODE_PRIVATE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED);
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(20),dp(16),dp(20),dp(16));GradientDrawable bg=new GradientDrawable();bg.setColor(0xff202124);bg.setCornerRadius(dp(24));panel.setBackground(bg);setContentView(panel);
        getWindow().setLayout(Math.min(getResources().getDisplayMetrics().widthPixels-dp(32),dp(380)),WindowManager.LayoutParams.WRAP_CONTENT);
        label(panel,"INDICFLOW  /  VOICE",14,0xffa8c7fa);status=label(panel,"Preparing microphone…",17,Color.WHITE);
        lang=spinner(panel,new String[]{"English","Hindi","Gujarati"});lang.setSelection(Math.max(0,Arrays.asList(codes).indexOf(prefs.getString("lang","en-IN"))));
        mode=spinner(panel,new String[]{"Auto","Chat","Email","Notes","Code","Raw"});
        preview=label(panel,"",18,0xffe8eaed);preview.setMaxLines(6);preview.setMovementMethod(new android.text.method.ScrollingMovementMethod());
        mic=button(panel,"Start listening",this::tapMic);accept=button(panel,"Use this text",()->{if(result.isEmpty())return;finished=true;FloatingFlow.result(session,result);finish();});accept.setEnabled(false);
        system=button(panel,"Use system speech (may use internet)",()->{close();prefs.edit().putBoolean("online",true).apply();system.setVisibility(View.GONE);status.setText("System speech enabled. Tap Start listening. Your provider may process audio online.");});
        system.setVisibility(prefs.getBoolean("online",false)?View.GONE:View.VISIBLE);
        button(panel,"Cancel",()->{finished=true;FloatingFlow.cancelled(session);finish();});
        // Wait for the panel to be visible before requesting microphone capture.
        panel.post(()->{if(!isFinishing()&&FloatingFlow.valid(session))startSpeech();});
    }
    private void tapMic(){if(recording){recording=false;processing=true;mic.setEnabled(false);status.setText("Formatting…");try{recognizer.stopListening();}catch(Exception e){fail("Could not stop recording.");}}else if(!processing)startSpeech();}
    private void startSpeech(){
        if(!FloatingFlow.valid(session)){finish();return;}close();result="";accept.setEnabled(false);preview.setText("");mic.setEnabled(true);
        final String language=codes[Math.max(0,lang.getSelectedItemPosition())];prefs.edit().putString("lang",language).apply();
        boolean online=prefs.getBoolean("online",false);local=!online;final int current=token;
        FlowText.Mode chosen=FlowText.Mode.values()[Math.max(0,mode.getSelectedItemPosition())];
        if(FloatingFlow.rawField(session))chosen=FlowText.Mode.RAW;
        else if(chosen==FlowText.Mode.AUTO)chosen=prefs.getBoolean("context",true)?FlowText.context(FloatingFlow.contextPackage(session),false,false):FlowText.Mode.CHAT;
        final FlowText.Mode formatMode=chosen;
        try{
            if(local&&!SpeechRecognizer.isOnDeviceRecognitionAvailable(this)){fail("Offline speech unavailable. Choose system speech if you want internet recognition.");return;}
            if(!local&&!SpeechRecognizer.isRecognitionAvailable(this)){fail("System speech service unavailable. Check your phone's speech provider.");return;}
            recognizer=local?SpeechRecognizer.createOnDeviceSpeechRecognizer(this):SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new RecognitionListener(){
                public void onReadyForSpeech(Bundle b){if(current==token)status.setText("Listening…");}
                public void onBeginningOfSpeech(){}public void onRmsChanged(float r){}public void onBufferReceived(byte[] b){}
                public void onEndOfSpeech(){if(current==token){recording=false;processing=true;mic.setEnabled(false);status.setText("Formatting…");}}
                public void onError(int e){if(current==token)fail(local&&(e==SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE||e==SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED)?"Offline language unavailable. Choose system speech, or another installed language.":"Speech error "+e+". Check microphone and speech provider; try again.");}
                public void onResults(Bundle b){if(current!=token)return;ArrayList<String> a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(a==null||a.isEmpty()){fail("No speech detected.");return;}String out=FlowText.format(a.get(0),formatMode,prefs.getBoolean("roman",true),prefs.getBoolean("smart",true),prefs.getString("vocab",MainActivity.VOCAB),true);close();result=out;preview.setText(out);accept.setEnabled(!out.isEmpty());status.setText(out.isEmpty()?"No text detected":"Review your dictation");}
                public void onPartialResults(Bundle b){if(current==token&&recording){ArrayList<String> a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(a!=null&&!a.isEmpty())preview.setText(a.get(0));}}
                public void onEvent(int e,Bundle b){}
            });
            Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,language);i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,local);i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true);i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1);
            recording=true;mic.setText("Stop");status.setText(local?"Starting offline speech…":"Starting system speech…");recognizer.startListening(i);
            handler.postDelayed(()->{if(current==token)fail("Recording timed out. Try again.");},90000);
        }catch(Exception e){fail("Could not start speech. Try system speech or check microphone permission.");}
    }
    private void close(){token++;handler.removeCallbacksAndMessages(null);SpeechRecognizer r=recognizer;recognizer=null;recording=false;processing=false;if(r!=null){try{r.cancel();r.destroy();}catch(Exception ignored){}}if(mic!=null){mic.setText("Start listening");mic.setEnabled(true);}}
    private void fail(String reason){close();result="";preview.setText("");accept.setEnabled(false);status.setText(reason);system.setVisibility(local?View.VISIBLE:View.GONE);}
    @Override protected void onStop(){super.onStop();close();if(!finished){finished=true;FloatingFlow.cancelled(session);finish();}}
    @Override protected void onDestroy(){close();if(!finished)FloatingFlow.cancelled(session);super.onDestroy();}
}
