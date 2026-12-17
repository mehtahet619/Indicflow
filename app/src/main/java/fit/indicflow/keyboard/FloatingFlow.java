package fit.indicflow.keyboard;

import android.Manifest;
import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.InputMethod;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.Objects;

/** Visible, opt-in voice control. No window retrieval, key capture, or background audio. */
public class FloatingFlow extends AccessibilityService {
    private static FloatingFlow instance;
    private InputMethod editor;private WindowManager wm;private LinearLayout bubble;private Button mic,insert,cancel;
    private WindowManager.LayoutParams lp;private final Handler handler=new Handler(Looper.getMainLooper());
    private EditorInfo active;private int selectionStart=-1,selectionEnd=-1;
    private long session=0,expires=0;private boolean dialogOpen=false;private String pending="",originPackage="";private int originField,originStart,originEnd;
    static boolean connected(){return instance!=null;}
    static boolean valid(long id){return instance!=null&&instance.dialogOpen&&instance.session==id;}
    static String contextPackage(long id){return valid(id)?instance.originPackage:"";}
    static boolean rawField(long id){return valid(id)&&instance.originRaw;}
    private boolean originRaw;
    static void result(long id,String value){if(valid(id)){instance.dialogOpen=false;instance.pending=value==null?"":value;instance.expires=SystemClock.elapsedRealtime()+60000;instance.refresh();instance.handler.postDelayed(()->{FloatingFlow f=instance;if(f!=null&&f.session==id&&!f.dialogOpen&&SystemClock.elapsedRealtime()>=f.expires){f.clear();f.refresh();}},60050);}}
    static void cancelled(long id){if(valid(id)){instance.clear();instance.refresh();}}
    @Override protected void onServiceConnected(){super.onServiceConnected();instance=this;wm=(WindowManager)getSystemService(WINDOW_SERVICE);refresh();}
    @Override public InputMethod onCreateInputMethod(){
        editor=new InputMethod(this){
            @Override public void onStartInput(EditorInfo info,boolean restarting){
                super.onStartInput(info,restarting);active=info;selectionStart=info.initialSelStart;selectionEnd=info.initialSelEnd;
                if(!dialogOpen&&!pending.isEmpty()&&(!matches()||!allowed(info)))clear();
                refresh();
            }
            @Override public void onFinishInput(){super.onFinishInput();active=null;selectionStart=selectionEnd=-1;hide();}
            @Override public void onUpdateSelection(int oldS,int oldE,int newS,int newE,int cs,int ce){
                super.onUpdateSelection(oldS,oldE,newS,newE,cs,ce);selectionStart=newS;selectionEnd=newE;
                if(!dialogOpen&&!pending.isEmpty()&&!matches()){clear();refresh();}
            }
        };return editor;
    }
    static boolean allowed(EditorInfo e){
        if(e==null||(e.inputType&InputType.TYPE_MASK_CLASS)!=InputType.TYPE_CLASS_TEXT)return false;
        int v=e.inputType&InputType.TYPE_MASK_VARIATION;
        return v!=InputType.TYPE_TEXT_VARIATION_PASSWORD&&v!=InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD&&v!=InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD&&(e.imeOptions&EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)==0;
    }
    private boolean raw(EditorInfo e){int v=e.inputType&InputType.TYPE_MASK_VARIATION;return v==InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS||v==InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS||v==InputType.TYPE_TEXT_VARIATION_URI||(e.imeOptions&EditorInfo.IME_MASK_ACTION)==EditorInfo.IME_ACTION_SEARCH;}
    private boolean matches(){return active!=null&&Objects.equals(originPackage,active.packageName)&&originField==active.fieldId&&originStart==selectionStart&&originEnd==selectionEnd;}
    private void clear(){dialogOpen=false;pending="";originPackage="";expires=0;session++;}
    private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private Button button(String label,int color,Runnable action){
        Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(color);b.setTextSize(15);b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(dp(12),0,dp(12),0);
        GradientDrawable shape=new GradientDrawable();shape.setColor(0xffa8c7fa);shape.setCornerRadius(dp(24));b.setBackground(shape);b.setOnClickListener(v->action.run());return b;
    }
    private void hide(){if(bubble!=null){try{wm.removeView(bubble);}catch(Exception ignored){}bubble=null;mic=null;insert=null;cancel=null;}}
    private void refresh(){
        if(wm==null||editor==null||!allowed(active)||dialogOpen){hide();return;}
        if(!pending.isEmpty()&&(!matches()||SystemClock.elapsedRealtime()>=expires))clear();
        if(bubble==null){
            bubble=new LinearLayout(this);bubble.setOrientation(LinearLayout.HORIZONTAL);bubble.setGravity(Gravity.CENTER_VERTICAL);bubble.setPadding(dp(3),dp(3),dp(3),dp(3));
            mic=button("🎙",0xff123154,this::begin);mic.setContentDescription("Start IndicFlow dictation");bubble.addView(mic,new LinearLayout.LayoutParams(dp(54),dp(48)));
            insert=button("Insert",0xff123154,this::insertText);bubble.addView(insert,new LinearLayout.LayoutParams(dp(86),dp(48)));
            cancel=button("×",0xff123154,()->{clear();refresh();});cancel.setContentDescription("Discard dictation");bubble.addView(cancel,new LinearLayout.LayoutParams(dp(42),dp(48)));
            if(lp==null){lp=new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);lp.gravity=Gravity.TOP|Gravity.RIGHT;lp.x=dp(8);lp.y=dp(180);}
            mic.setOnTouchListener(new View.OnTouchListener(){float x,y;int px,py;boolean moving;public boolean onTouch(View v,android.view.MotionEvent e){
                switch(e.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:x=e.getRawX();y=e.getRawY();px=lp.x;py=lp.y;moving=false;return true;
                    case MotionEvent.ACTION_MOVE:float dx=e.getRawX()-x,dy=e.getRawY()-y;if(Math.abs(dx)+Math.abs(dy)>dp(8))moving=true;if(moving){android.util.DisplayMetrics d=getResources().getDisplayMetrics();lp.x=Math.max(0,Math.min(d.widthPixels-dp(60),px-(int)dx));lp.y=Math.max(dp(30),Math.min(d.heightPixels-dp(120),py+(int)dy));try{wm.updateViewLayout(bubble,lp);}catch(Exception ignored){}}return true;
                    case MotionEvent.ACTION_UP:if(!moving)v.performClick();return true;
                    case MotionEvent.ACTION_CANCEL:return true;
                }return false;}});
            try{wm.addView(bubble,lp);}catch(Exception e){bubble=null;return;}
        }
        boolean has=!pending.isEmpty();mic.setVisibility(has?View.GONE:View.VISIBLE);insert.setVisibility(has?View.VISIBLE:View.GONE);cancel.setVisibility(has?View.VISIBLE:View.GONE);
    }
    private void begin(){
        if(!allowed(active)||editor==null||editor.getCurrentInputConnection()==null)return;
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){Toast.makeText(this,"Grant microphone permission in IndicFlow first.",Toast.LENGTH_LONG).show();return;}
        if(selectionStart<0||selectionEnd<0){Toast.makeText(this,"This editor does not report its cursor.",Toast.LENGTH_SHORT).show();return;}
        clear();dialogOpen=true;originPackage=active.packageName;originField=active.fieldId;originStart=selectionStart;originEnd=selectionEnd;originRaw=raw(active);
        long id=session;hide();
        try{Intent i=new Intent(this,VoiceActivity.class);i.putExtra("session",id);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);}catch(Exception e){clear();refresh();Toast.makeText(this,"Could not open voice panel.",Toast.LENGTH_SHORT).show();}
        handler.postDelayed(()->{if(dialogOpen&&session==id){clear();refresh();}},180000);
    }
    private void insertText(){
        if(pending.isEmpty()||!allowed(active)||!matches()||SystemClock.elapsedRealtime()>=expires){clear();refresh();return;}
        InputMethod.AccessibilityInputConnection connection=editor.getCurrentInputConnection();
        if(connection==null){clear();refresh();return;}
        String text=pending;clear();refresh();
        try{connection.commitText(text,1,null);}catch(Exception e){Toast.makeText(this,"This editor rejected dictation.",Toast.LENGTH_SHORT).show();}
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event){} // no event text inspected
    @Override public void onInterrupt(){clear();hide();}
    @Override public void onDestroy(){clear();hide();handler.removeCallbacksAndMessages(null);if(instance==this)instance=null;super.onDestroy();}
}
