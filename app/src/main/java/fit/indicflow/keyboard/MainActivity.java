package fit.indicflow.keyboard;
import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.SpeechRecognizer;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import android.graphics.Color;

public class MainActivity extends Activity {
    static final String PREF="flow", VOCAB="FACHS=FACHS\nhet mehta=Het Mehta\ngithub=GitHub\nindicflow=IndicFlow";
    private LinearLayout body;private SharedPreferences prefs;private TextView health;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private void text(String v,int size,int color){TextView t=new TextView(this);t.setText(v);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(8),0,dp(8));body.addView(t);}
    private void button(String label,Runnable click){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setOnClickListener(v->click.run());body.addView(b);}
    private void toggle(String label,String key,boolean def){Switch s=new Switch(this);s.setText(label);s.setChecked(prefs.getBoolean(key,def));s.setPadding(0,dp(10),0,dp(10));s.setOnCheckedChangeListener((v,c)->prefs.edit().putBoolean(key,c).apply());body.addView(s);}
    @Override public void onCreate(Bundle state){super.onCreate(state);prefs=getSharedPreferences(PREF,MODE_PRIVATE);ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(24),dp(26),dp(24),dp(24));body.setBackgroundColor(0xff101a18);scroll.addView(body);setContentView(scroll);
        text("INDICFLOW / 0.4",14,0xff8ce0b6);text("Keep your keyboard.",29,Color.WHITE);text("A floating voice button works alongside Gboard. Tap to speak, review the words, then insert into your text field.",16,0xffb5c9c2);
        health=new TextView(this);health.setTextColor(0xff8ce0b6);body.addView(health);
        button("1. Grant microphone permission",()->requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},41));
        text("2. Enable floating voice typing in Accessibility. IndicFlow uses Android's editor connection only to insert text you approve. It does not inspect screen content, log keys or send messages. You can turn it off at any time.",15,Color.WHITE);
        button("Open Accessibility settings",()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        button("Choose Gboard or your usual keyboard",()->((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
        text("Voice preferences",22,Color.WHITE);
        toggle("Use system speech (audio may go to your speech provider)", "online",false);
        text("If offline language recognition fails, enable system speech. Internet being on does not activate this option automatically.",14,0xffb5c9c2);
        toggle("Roman output (Hinglish / Gujlish)","roman",true);
        toggle("Smart cleanup and formatting","smart",true);
        toggle("Context-aware formatting","context",true);
        text("Personal vocabulary (spoken=written)",15,Color.WHITE);
        EditText dictionary=new EditText(this);dictionary.setText(prefs.getString("vocab",VOCAB));dictionary.setMinLines(3);body.addView(dictionary);
        button("Save vocabulary",()->{String v=dictionary.getText().toString();prefs.edit().putString("vocab",v.substring(0,Math.min(v.length(),4000))).apply();Toast.makeText(this,"Saved",Toast.LENGTH_SHORT).show();});
        text("Try it in this field or in WhatsApp",19,Color.WHITE);EditText trial=new EditText(this);trial.setHint("Tap here, keep Gboard, then tap floating Mic");trial.setMinLines(2);trial.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);body.addView(trial);
    }
    @Override protected void onResume(){super.onResume();updateHealth();}
    private void updateHealth(){if(health!=null)health.setText((checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED?"Mic granted":"Mic permission needed")+" • "+(FloatingFlow.connected()?"Floating service active":"Floating service off")+" • "+(SpeechRecognizer.isOnDeviceRecognitionAvailable(this)?"Offline provider detected":"Offline provider unavailable"));}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);updateHealth();}
}
