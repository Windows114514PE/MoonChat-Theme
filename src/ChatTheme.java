package local.moon;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.net.Uri;
import java.io.*;
import java.util.*;
import java.lang.ref.WeakReference;

public final class ChatTheme {
    static final Handler UI=new Handler(Looper.getMainLooper());
    static final WeakHashMap<View,Row> rows=new WeakHashMap<>();
    static final WeakHashMap<View,WeakReference<Drawable>> walls=new WeakHashMap<>();
    static final String PREF="moon_local_v1", PICK="moon.config.pick";
    static Theme theme;
    static boolean loaded,still;
    static int generation;
    static SharedPreferences prefs(Context c){return c.getApplicationContext().getSharedPreferences(PREF,0);}
    static int dp(Context c,int n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
    static void load(Context c){
        if(loaded)return;
        SharedPreferences p=prefs(c);still=p.getBoolean("still",false);
        if(!p.contains("kaguya_v1"))p.edit().putString("previous",p.getString("theme",""))
            .putString("theme",Theme.KAGUYA).putBoolean("kaguya_v1",true).apply();
        try{theme=new Theme(p.getString("theme",Theme.KAGUYA));}catch(Exception ignored){theme=null;}
        loaded=true;
    }
    static void note(Context c,String text){Toast.makeText(c,text,Toast.LENGTH_SHORT).show();}
    static String key(tm.d8 m){return "r."+m.G0()+"."+m.getMsgId()+"."+m.getCreateTime();}
    static final String ENABLE="keep_received", LAST="last_kept";
    public static boolean keep(Context c,tm.d8 m){
        try{
            if(c==null||m==null)return false;
            SharedPreferences p=prefs(c);
            if(!p.getBoolean(ENABLE,true))return false;
            String k=key(m);
            p.edit().putBoolean(k,true).putLong(LAST,System.currentTimeMillis()).apply();
            UI.post(()->{
                for(Map.Entry<View,Row> e:new ArrayList<>(rows.entrySet())){
                    View v=e.getKey(); Row r=e.getValue();
                    if(v!=null&&r!=null&&k.equals(r.key)){r.marked=true;r.show(v);}
                }
            });
            return true;
        }catch(RuntimeException ignored){return false;}
    }
    public static void bind(View v,tm.d8 m){
        try{
            if(v==null||m==null)return;
            load(v.getContext());
            Row old=rows.remove(v);
            if(old!=null)old.detach(v);
            Row r=new Row();r.key=key(m);r.sent=m.C0()!=0;r.type=m.getType();
            r.marked=!r.sent&&prefs(v.getContext()).getBoolean(r.key,false);
            rows.put(v,r);
            r.show(v);
            if(Skin.active())r.decorate(v);
            else if(theme!=null||!walls.isEmpty())v.post(()->{
                if(rows.get(v)==r)r.decorate(v);
            });
        }catch(RuntimeException ignored){}
    }
    static class Row {
        String key;int type;boolean sent,marked;
        Badge badge;
        WeakReference<Drawable> tinted;
        void detach(View v){
            if(badge!=null)v.getOverlay().remove(badge);
            Drawable d=tinted==null?null:tinted.get();
            if(d!=null)d.clearColorFilter();
            tinted=null;
        }
        void show(View v){
            if(marked&&badge==null){
                badge=new Badge(v);
                v.getOverlay().add(badge);
                v.invalidate();
            }
        }
        void decorate(View v){
            try{
                if(!Skin.active()&&v.getParent() instanceof View){
                    View parent=(View)v.getParent();
                    if(parent instanceof ViewGroup&&parent.getHeight()>dp(v.getContext(),96))wall(parent);
                }
                if(theme==null)return;
                if(type==1||type==11||type==21||type==31||type==36||type==1107296305){
                    View t=text(v,0);
                    for(int n=0;t!=null&&t!=v&&n<3;n++){
                        Drawable bg=t.getBackground();
                        if(bg!=null&&t.getWidth()>0&&t.getWidth()<v.getWidth()*0.93f){
                            if(tinted!=null&&tinted.get()==bg)return;
                            bg=bg.mutate();
                            int ink=sent?theme.sent:theme.received;
                            if(theme.global&&(v.getResources().getConfiguration().uiMode&48)==32)ink=sent?0xff7963b0:0xff373449;
                            bg.setColorFilter((ink&0xffffff)|0xce000000,PorterDuff.Mode.SRC_ATOP);
                            tinted=new WeakReference<>(bg);break;
                        }
                        t=t.getParent() instanceof View?(View)t.getParent():null;
                    }
                }
            }catch(RuntimeException ignored){}
        }
    }
    static View text(View v,int depth){
        if(depth>12||v.getVisibility()!=View.VISIBLE)return null;
        String name=v.getClass().getName();
        if(name.endsWith("MMNeat7extView")||name.endsWith("NeatTextView"))return v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){
                View found=text(g.getChildAt(i),depth+1);
                if(found!=null)return found;
            }
        }
        return null;
    }
    static final class Badge extends Drawable {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final WeakReference<View> view;final float u;
        Badge(View v){view=new WeakReference<>(v);u=v.getResources().getDisplayMetrics().density;
            setBounds(0,0,v.getResources().getDisplayMetrics().widthPixels*2,Math.max(2048,v.getResources().getDisplayMetrics().heightPixels));}
        public void draw(Canvas canvas){
            View v=view.get();if(v==null||v.getWidth()<80*u||v.getHeight()<16*u)return;
            String s="已撤回";
            paint.setTextSize(10*u);paint.setFakeBoldText(true);
            float w=paint.measureText(s)+10*u, x=v.getWidth()-w-4*u, y=Math.max(0,(v.getHeight()-16*u)*0.5f);
            paint.setColor(theme==null?0xff825074:theme.accent);
            canvas.drawRoundRect(x,y,x+w,y+16*u,7*u,7*u,paint);
            paint.setColor(contrast(paint.getColor()));
            canvas.drawText(s,x+5*u,y+8*u-(paint.ascent()+paint.descent())/2,paint);
        }
        public void setAlpha(int a){}public void setColorFilter(ColorFilter f){}public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    static int contrast(int c){return Color.luminance(c)>0.18?0xff151421:Color.WHITE;}
    static void wall(View v){
        Drawable b=v.getBackground();
        if(theme==null||Skin.active()){
            if(b instanceof Sky){
                WeakReference<Drawable> ref=walls.remove(v);
                v.setBackground(ref==null?null:ref.get());
            }
            return;
        }
        if(b instanceof Sky && ((Sky)b).version==generation)return;
        if(!(b instanceof Sky))walls.put(v,new WeakReference<>(b));
        v.setBackground(new Sky(theme,v.getResources().getDisplayMetrics().density));
    }
    static final class Sky extends Drawable implements Runnable {
        final Theme t;
        final int version=generation;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final float u;
        final Path leaf=new Path();
        Shader gradient;
        Sky(Theme config,float d){
            t=config;u=d;
            leaf.moveTo(-4*u,0);leaf.cubicTo(-2*u,-5*u,3*u,-3*u,5*u,0);leaf.cubicTo(2*u,4*u,-3*u,4*u,-4*u,0);
        }
        protected void onBoundsChange(Rect b){
            if(b.height()>0)gradient=new LinearGradient(0,b.top,0,b.bottom,t.top,t.bottom,Shader.TileMode.CLAMP);
        }
        public void draw(Canvas c){
            Rect b=getBounds();if(b.isEmpty())return;
            paint.setShader(gradient);paint.setColor(t.top);paint.setAlpha(255);c.drawRect(b,paint);paint.setShader(null);
            if(still||t.effect.equals("none")||t.count==0)return;
            double now=SystemClock.uptimeMillis()*0.001;
            for(int i=0;i<t.count;i++){
                double a=i*2.39996;
                double f=(i*.618034+now*(.018+.004*(i%6)))%1;
                float x=(float)(b.left+((i*.38213+.12)%1)*b.width()+u*13*Math.sin(now*.71+a));
                float y=(float)(b.top+f*b.height());
                paint.setColor(t.particle);
                if(t.effect.equals("firefly")){
                    y=b.bottom-(y-b.top);
                    int alpha=(int)(130+110*Math.sin(a+now*1.3));
                    paint.setAlpha(alpha/6);c.drawCircle(x,y,6*u,paint);
                    paint.setAlpha(alpha);c.drawCircle(x,y,1.8f*u,paint);
                }else if(t.effect.equals("petals")){
                    c.save();c.translate(x,y);c.rotate((float)(now*36+57*i));c.scale(1,(float)Math.cos(now+a));
                    paint.setAlpha(150);c.drawPath(leaf,paint);c.restore();
                }else{
                    paint.setAlpha(170);c.drawCircle(x,y,(1+i%3*.65f)*u,paint);
                }
            }
            if(isVisible()){unscheduleSelf(this);scheduleSelf(this,SystemClock.uptimeMillis()+50);}
        }
        public void run(){invalidateSelf();}
        public void setAlpha(int a){}public void setColorFilter(ColorFilter f){}public int getOpacity(){return PixelFormat.OPAQUE;}
    }
    static void refresh(){
        generation++;
        Skin.refreshAll();
        for(View v:new ArrayList<>(walls.keySet()))if(v!=null)wall(v);
        for(Map.Entry<View,Row> e:new ArrayList<>(rows.entrySet())){
            View v=e.getKey();Row r=e.getValue();if(v==null||r==null)continue;
            r.detach(v);r.badge=null;r.show(v);r.decorate(v);
        }
    }
    static void apply(Activity a,Theme t){
        prefs(a).edit().putString("theme",t==null?"":t.raw).apply();theme=t;refresh();
        note(a,t==null?"已恢复微信默认外观":"已应用「"+t.name+"」，重新打开聊天查看");
    }
    public static void install(Activity a){
        if(a==null)return;
        try{
            String name=a.getClass().getName();
            if(!name.endsWith(".MainSettingsUI")&&!name.endsWith(".LauncherUI"))return;
            load(a);Skin.start(a);
            if(!name.endsWith(".MainSettingsUI"))return;
        }catch(RuntimeException ignored){return;}
        UI.post(()->{
            try{
                if(a.isFinishing()||a.isDestroyed())return;
                load(a);
                TextView v=new TextView(a);v.setText("主题与防撤回");v.setTextSize(14);
                v.setGravity(Gravity.CENTER); v.setTextColor(Color.WHITE);
                GradientDrawable bg=new GradientDrawable();bg.setColor(0xff624899);bg.setCornerRadius(dp(a,24));
                v.setBackground(bg);v.setElevation(dp(a,4));v.setOnClickListener(x->panel(a));
                FrameLayout.LayoutParams params=new FrameLayout.LayoutParams(dp(a,122),dp(a,46),Gravity.END|Gravity.BOTTOM);
                params.setMargins(0,0,dp(a,18),dp(a,64));a.addContentView(v,params);
            }catch(RuntimeException ignored){}
        });
    }
    static void panel(Activity a){
        try{
            SharedPreferences settings=prefs(a);
            LinearLayout head=new LinearLayout(a);head.setOrientation(LinearLayout.VERTICAL);
            head.setPadding(dp(a,22),dp(a,12),dp(a,22),dp(a,4));
            Switch enabled=new Switch(a);enabled.setText("防撤回");enabled.setTextSize(17);
            enabled.setMinHeight(dp(a,48));enabled.setChecked(settings.getBoolean(ENABLE,true));
            head.addView(enabled,new LinearLayout.LayoutParams(-1,-2));
            long last=settings.getLong(LAST,0);
            TextView detail=new TextView(a);detail.setTextSize(13);
            String recent=last<=0?"暂无保留记录":"最近一次保留  "+new java.text.SimpleDateFormat("MM-dd HH:mm:ss",Locale.CHINA).format(new Date(last));
            detail.setText("仅保留对方撤回前已收到的普通消息。关闭后，之前保留的消息仍在。\n"+recent);
            head.addView(detail);
            enabled.setOnCheckedChangeListener((v,on)->{
                settings.edit().putBoolean(ENABLE,on).apply();
                note(a,on?"防撤回已开启":"防撤回已关闭");
            });
            Theme[] ts={new Theme(Theme.BUILT[0]),new Theme(Theme.BUILT[1]),new Theme(Theme.BUILT[2])};
            Theme moon=new Theme(Theme.KAGUYA);
            String[] items={"超时空辉夜姬   ·   全局"+(Skin.active()?"   ✓":""),"桌面图标与自选图片…",
                    ts[0].name+"   ·   飘雪",ts[1].name+"   ·   落花",ts[2].name+"   ·   流萤",
                    "导入主题文件…","粘贴或编辑主题配置",still?"开启聊天粒子动画":"关闭聊天粒子动画","恢复默认外观","恢复升级前的主题"};
            new AlertDialog.Builder(a).setCustomTitle(head)
                .setItems(items,(dialog,i)->{
                    if(i==0)apply(a,moon);
                    else if(i==1)Icons.choose(a);
                    else if(i<5)apply(a,ts[i-2]);
                    else if(i==5)pick(a,false);
                    else if(i==6)edit(a);
                    else if(i==7){still=!still;prefs(a).edit().putBoolean("still",still).apply();refresh();note(a,still?"动画已关闭":"动画已开启");}
                    else if(i==9){try{apply(a,new Theme(settings.getString("previous","")));}catch(Exception e){apply(a,null);}}
                    else apply(a,null);
                }).setNegativeButton("关闭",null).show();
        }catch(Exception e){note(a,"无法打开主题选项");}
    }
    static void edit(Activity a){
        EditText code=new EditText(a);code.setTextSize(13);code.setMaxLines(12);
        code.setTypeface(Typeface.MONOSPACE);
        try{code.setText(new org.json.JSONObject(theme==null?Theme.BUILT[0]:theme.raw).toString(2));}catch(Exception ignored){}
        AlertDialog d=new AlertDialog.Builder(a).setTitle("编辑主题 JSON").setView(code).setPositiveButton("应用",null).setNegativeButton("取消",null).show();
        d.getButton(-1).setOnClickListener(v->{try{apply(a,new Theme(code.getText().toString()));d.dismiss();}catch(Exception e){code.setError("请检查主题字段、颜色和数量");}});
    }
    static void pick(Activity a,boolean icon){
        try{
            FragmentManager fm=a.getFragmentManager();
            Picker p=(Picker)fm.findFragmentByTag(PICK);
            if(p==null){p=new Picker();fm.beginTransaction().add(p,PICK).commitNow();}
            p.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType(icon?"image/*":"*/*").addCategory(Intent.CATEGORY_OPENABLE),icon?818:817);
        }catch(Exception e){note(a,"文件选择器不可用，请改用粘贴配置");}
    }
    public static final class Picker extends Fragment {
        public Picker(){}
        public void onActivityResult(int request,int result,Intent data){
            Activity a=getActivity();
            if(a==null||(request!=817&&request!=818)||result!=Activity.RESULT_OK||data==null)return;
            Uri uri=data.getData();if(uri==null||!"content".equals(uri.getScheme()))return;
            if(request==818){Icons.pin(a,uri);return;}
            new Thread(()->{
                try(InputStream in=a.getContentResolver().openInputStream(uri)){
                    ByteArrayOutputStream buf=new ByteArrayOutputStream();byte[] bytes=new byte[2048];
                    for(int n;(n=in.read(bytes))!=-1;){if(buf.size()+n>16384)throw new IOException();buf.write(bytes,0,n);}
                    Theme t=new Theme(buf.toString("UTF-8").replace("\uFEFF",""));
                    UI.post(()->{if(!a.isDestroyed()&&!a.isFinishing())new AlertDialog.Builder(a).setTitle(t.name)
                        .setMessage("将更换聊天背景、文字气泡配色和动态效果。").setPositiveButton("应用",(d,w)->apply(a,t)).setNegativeButton("取消",null).show();});
                }catch(Exception e){UI.post(()->note(a,"请选 16 KiB 以内的有效主题 JSON 文件"));}
            },"LocalThemeImport").start();
        }
    }
}
