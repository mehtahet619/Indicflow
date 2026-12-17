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
    static final String PREF="flow", VOCAB="FACHS=FACHS\nhet mehta=Het Mehta\ngithub=GitHub\nindicflow=IndicFlow\ngeeks for geeks=GeeksforGeeks";
    private LinearLayout body; private SharedPreferences prefs; private TextView health;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int size,int color){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(7),0,dp(7));body.addView(t);return t;}
    private void button(String label,Runnable click){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setOnClickListener(v->click.run());body.addView(b);}
    private void toggle(String label,String key,boolean def){Switch s=new Switch(this);s.setText(label);s.setChecked(prefs.getBoolean(key,def));s.setPadding(0,dp(8),0,dp(8));s.setOnCheckedChangeListener((v,c)->prefs.edit().putBoolean(key,c).apply());body.addView(s);}
    @Override public void onCreate(Bundle state){super.onCreate(state);prefs=getSharedPreferences(PREF,MODE_PRIVATE);ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(24),dp(28),dp(24),dp(28));body.setBackgroundColor(Color.rgb(16,26,24));scroll.addView(body);setContentView(scroll);
        text("INDICFLOW  /  0.3",14,0xff8ce0b6);text("Speak. Not type.",32,Color.WHITE);text("Voice typing for English, Hinglish and Gujlish. Local formatting, no account required.",16,0xffb5c9c2);
        health=text("",14,0xff8ce0b6);
        button("1. Grant microphone permission",()->requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},41));
        button("2. Enable IndicFlow keyboard",()->startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        button("3. Choose IndicFlow",()->((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
        text("Preferences",22,Color.WHITE);
        toggle("Roman output (Hinglish / Gujlish)","roman",true);
        toggle("Smart cleanup and formatting","smart",true);
        toggle("Use app category to choose formatting","context",true);
        toggle("Use online-capable system speech (may send audio to provider)","online",false);
        text("Internet being on does not enable online speech automatically. Turn on system speech here or tap Offline on the keyboard and choose Use system speech. Your phone provider may process audio online; formatting stays local.",13,0xffb5c9c2);
        text("Personal vocabulary (one spoken=written pair per line)",15,Color.WHITE);
        EditText dictionary=new EditText(this);dictionary.setText(prefs.getString("vocab",VOCAB));dictionary.setMinLines(4);dictionary.setGravity(48);body.addView(dictionary);
        button("Save vocabulary",()->{String v=dictionary.getText().toString();prefs.edit().putString("vocab",v.substring(0,Math.min(v.length(),4000))).apply();Toast.makeText(this,"Vocabulary saved",Toast.LENGTH_SHORT).show();});
        text("Try it here",22,Color.WHITE);EditText trial=new EditText(this);trial.setHint("Select IndicFlow and tap Mic");trial.setMinLines(3);trial.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);body.addView(trial);
        text("IndicFlow has no network permission and stores no transcript history. The optional system speech provider may use its own network access. Voice is disabled in password and non-text fields.",13,0xffb5c9c2);
    }
    @Override protected void onResume(){super.onResume();updateHealth();}
    private void updateHealth(){if(health!=null)health.setText((checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED?"Mic granted":"Mic permission needed")+" • "+(SpeechRecognizer.isOnDeviceRecognitionAvailable(this)?"On-device speech service available":"No on-device speech service detected"));}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);updateHealth();}
}
