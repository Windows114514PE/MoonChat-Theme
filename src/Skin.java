package local.moon;

import android.app.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.lang.ref.WeakReference;

final class Skin implements Application.ActivityLifecycleCallbacks {
    static final Skin instance=new Skin();
    static final Map<Activity,Skin> windows=new WeakHashMap<>();
    static final Bitmap[] art=new Bitmap[4];
    static final String[] files={"0main","1main","2main","0main_2"};
    static boolean started,reading;
    static boolean active(){return ChatTheme.theme!=null&&ChatTheme.theme.global;}
    static void start(Activity a){
        if(!started){
            started=true;
            a.getApplication().registerActivityLifecycleCallbacks(instance);
        }
        ChatTheme.UI.post(()->instance.onActivityResumed(a));
    }
    static void loadArt(Application app){
        if(reading)return;
        reading=true;
        new Thread(()->{
            for(int i=0;i<files.length;i++){
                try(InputStream in=app.getAssets().open("moon/character_"+files[i]+".png")){
                    BitmapFactory.Options opts=new BitmapFactory.Options();
                    opts.inSampleSize=2;
                    Bitmap b=BitmapFactory.decodeStream(in,null,opts);
                    int slot=i;
                    ChatTheme.UI.post(()->{
                        art[slot]=b;
                        for(Skin s:windows.values())s.invalidate();
                    });
                }catch(IOException ignored){}
            }
        },"MoonArtwork").start();
    }
    static void refreshAll(){
        for(Skin s:new ArrayList<>(windows.values())){s.restore();s.invalidate();}
    }
    static boolean allowed(String n){
        String name=n.toLowerCase(Locale.ROOT);
        for(String word:new String[]{"wallet","pay","login","auth","webview","camera","video","image","scanner","qrcode","appbrand","finder","password","voip","gallery","security","fingerprint","snsupload","record","reader","preview","player"})
            if(name.contains(word))return false;
        return name.startsWith("com.tencent.mm.")&&(name.contains(".ui.")||name.endsWith("ui"));
    }
    public void onActivityResumed(Activity a){
        try{
            if(a.isDestroyed()||a.isFinishing()||!allowed(a.getClass().getName()))return;
            View v=a.findViewById(android.R.id.content);
            if(v==null)return;
            Skin s=windows.get(a);
            if(s==null||s.root.get()!=v){
                s=new Skin();
                s.root=new WeakReference<>(v);
                s.role=role(a.getClass().getName(),0);
                s.density=v.getResources().getDisplayMetrics().density;
                windows.put(a,s);
            }
            s.observe(v);
            s.invalidate();
        }catch(RuntimeException ignored){}
    }
    public void onActivityDestroyed(Activity a){Skin s=windows.remove(a);if(s!=null)s.stop();}
    public void onActivityPaused(Activity a){Skin s=windows.get(a);if(s!=null)s.stop();}
    public void onActivityCreated(Activity a,Bundle b){}
    public void onActivityStarted(Activity a){}
    public void onActivityStopped(Activity a){}
    public void onActivitySaveInstanceState(Activity a,Bundle b){}
    WeakReference<View> root;
    ViewTreeObserver observer;
    int role;
    boolean night;
    float density;
    final Map<View,Original> originals=new WeakHashMap<>();
    final ViewTreeObserver.OnPreDrawListener draw=()->{
        View r=root.get();
        if(r!=null&&active()&&r.getWidth()>0){
            try{
                loadArt((Application)r.getContext().getApplicationContext());
                boolean dark=(r.getResources().getConfiguration().uiMode&48)==32;
                if(dark!=night){restore();night=dark;}
                walk(r,role,0,false,false,false);
            }catch(RuntimeException ignored){}
        }
        return true;
    };
    void observe(View v){
        if(observer==v.getViewTreeObserver())return;
        stop();observer=v.getViewTreeObserver();observer.addOnPreDrawListener(draw);
    }
    void stop(){
        if(observer!=null&&observer.isAlive())observer.removeOnPreDrawListener(draw);
        observer=null;
    }
    void invalidate(){
        View r=root.get();if(r!=null)r.invalidate();
        for(Original o:originals.values())if(o.mine instanceof Scene)o.mine.invalidateSelf();
    }
    static class Original {
        Drawable prev,mine;
        int style=-1,iconColor;
        ColorStateList ink,paint;
        ColorFilter filter,applied;
    }
    Original save(View v){
        Original s=originals.get(v);
        if(s==null){s=new Original();originals.put(v,s);}
        return s;
    }
    void restore(){
        for(Map.Entry<View,Original> e:originals.entrySet()){
            View v=e.getKey();Original s=e.getValue();
            if(v==null)continue;
            if(s.mine!=null&&v.getBackground()==s.mine)replace(v,s.prev);
            if(s.paint!=null&&((TextView)v).getTextColors()==s.paint)((TextView)v).setTextColor(s.ink);
            if(s.applied!=null&&((ImageView)v).getColorFilter()==s.applied)((ImageView)v).setColorFilter(s.filter);
        }
        originals.clear();
    }
    static void replace(View v,Drawable d){
        int l=v.getPaddingLeft(),r=v.getPaddingRight(),t=v.getPaddingTop(),b=v.getPaddingBottom();
        v.setBackground(d);
        if(l!=v.getPaddingLeft()||t!=v.getPaddingTop()||r!=v.getPaddingRight()||b!=v.getPaddingBottom())v.setPadding(l,t,r,b);
    }
    static int role(String n,int prev){
        if(n.contains("Address")||n.contains("Contact")||n.contains("Friend"))return 1;
        if(n.contains("FindMore")||n.contains("Discover")||n.contains("SnsTimeLine"))return 2;
        if(n.contains("MoreTab")||n.contains("Setting")||n.contains("Profile"))return 3;
        if(n.contains("Conversation")||n.contains("Chatting"))return 0;
        return prev;
    }
    static boolean list(View v){
        if(v instanceof AbsListView||v instanceof ScrollView)return true;
        for(Class<?> k=v.getClass();k!=null&&k!=ViewGroup.class;k=k.getSuperclass())
            if(k.getName().endsWith("RecyclerView")||k.getName().endsWith("NestedScrollView"))return true;
        return false;
    }
    static boolean neutral(Drawable d){
        if(!(d instanceof ColorDrawable))return false;
        int c=((ColorDrawable)d).getColor();
        return Color.alpha(c)>170&&Math.abs(Color.red(c)-Color.green(c))+Math.abs(Color.green(c)-Color.blue(c))<38;
    }
    static final int WALL=10,CARD=20,BAR=30,CLEAR=40;
    void style(View v,int mode,int who){
        Original s=save(v);
        int id=mode+who;
        if(s.mine!=null&&v.getBackground()==s.mine&&s.style==id)return;
        if(s.mine==null||v.getBackground()!=s.mine)s.prev=v.getBackground();
        if(s.style!=id){
            s.style=id;
            if(mode==WALL)s.mine=new Scene(who,night,density);
            else if(mode==CLEAR)s.mine=new ColorDrawable(Color.TRANSPARENT);
            else{
                GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,mode==CARD?
                    (night?new int[]{0xdc25243e,0xaf322d4c}:new int[]{0xeaffffff,0x96fff6ff}):
                    (night?new int[]{0xff22233d,0xff433358}:new int[]{0xffdaf6fc,0xffeee3ff,0xffffe5ed}));
                g.setStroke(Math.max(1,(int)(density*.55f)),night?0x54b5a5ff:0xafffffff);
                if(mode==CARD){
                    g.setCornerRadius(14*density);
                    int x=(int)(5*density),y=(int)(1.5f*density);
                    s.mine=new RippleDrawable(ColorStateList.valueOf(0x305d4ebc),new InsetDrawable(g,x,y,x,y),null);
                }else s.mine=g;
            }
        }
        replace(v,s.mine);
    }
    void walk(View v,int who,int depth,boolean row,boolean inside,boolean bar){
        if(depth>42||v.getVisibility()!=View.VISIBLE||v.getHeight()==0||v.getWidth()==0)return;
        String n=v.getClass().getName();
        if(n.contains("WebView")||n.contains("VideoView")||n.contains("AppBrand")||n.contains("Finder")||n.contains("Wallet")||n.contains("Camera")||n.contains("ScanUI")||n.contains("Gallery")||n.contains("ImagePreview")||v instanceof SurfaceView||v instanceof TextureView)return;
        if(bar&&v instanceof ImageView&&v.getWidth()<=42*density&&v.getHeight()<=42*density&&v.getWidth()>=16*density){
            ImageView iv=(ImageView)v;Original s=save(v);
            boolean selected=v.isSelected()||v.isActivated()||(v.getParent() instanceof View&&((View)v.getParent()).isSelected());
            int color=selected?(night?0xffffb8d8:0xffb82978):(night?0xffdcc9ff:0xff7353a5);
            if(s.applied==null||iv.getColorFilter()!=s.applied||color!=s.iconColor){
                if(iv.getColorFilter()!=s.applied)s.filter=iv.getColorFilter();
                s.iconColor=color;
                s.applied=new PorterDuffColorFilter(color,PorterDuff.Mode.SRC_IN);
                iv.setColorFilter(s.applied);
            }
        }
        if(v instanceof TextView&&!(v instanceof EditText)&&!(v instanceof Button)&&(bar||inside)){
            TextView tv=(TextView)v;
            Original s=originals.get(v);
            if(s!=null&&tv.getTextColors()==s.paint)return;
            int c=tv.getCurrentTextColor();
            if(!tv.getTextColors().isStateful()&&Color.alpha(c)>200&&Math.abs(Color.red(c)-Color.blue(c))<30){
                s=save(v);s.ink=tv.getTextColors();
                boolean secondary=night?Color.red(c)<180:Color.red(c)>110;
                s.paint=ColorStateList.valueOf(night?(secondary?0xffcac2e7:0xfffaf4ff):(secondary?0xff706585:0xff352950));
                tv.setTextColor(s.paint);
            }
        }
        if(!(v instanceof ViewGroup))return;
        ViewGroup g=(ViewGroup)v;
        who=role(n,who);
        boolean isList=list(v);
        boolean wide=v.getWidth()>root.get().getWidth()*.74f;
        boolean large=wide&&v.getHeight()>150*density;
        boolean chrome=wide&&v.getHeight()<155*density&&(n.contains("ActionBar")||n.contains("Toolbar")||n.contains("BottomTab")||n.endsWith("ChatFooter")||n.contains("TitleBar"));
        Original o=originals.get(v);
        Drawable bg=o!=null&&v.getBackground()==o.mine?o.prev:v.getBackground();
        if(depth==0||(large&&isList&&!inside))style(v,WALL,who);
        else if(chrome)style(v,BAR,who);
        else if(row&&wide&&v.getHeight()>=36*density&&v.getHeight()<146*density&&!n.contains("Chatting")&&!ChatTheme.rows.containsKey(v)&&(bg==null||neutral(bg)||bg instanceof StateListDrawable||bg instanceof RippleDrawable))style(v,CARD,who);
        else if((wide||bar)&&neutral(bg)&&(inside||bar||large))style(v,CLEAR,who);
        else if(o!=null&&o.mine!=null&&v.getBackground()==o.mine){replace(v,o.prev);o.mine=null;o.style=-1;}
        if(ChatTheme.rows.containsKey(v)){ChatTheme.rows.get(v).decorate(v);return;}
        for(int i=0;i<g.getChildCount();i++){
            View child=g.getChildAt(i);
            int next=n.contains("ViewPager")&&child.getWidth()>0?Math.max(0,Math.min(3,Math.round((float)child.getLeft()/child.getWidth()))):who;
            walk(child,next,depth+1,isList,inside||isList,bar||chrome);
        }
    }
    static final class Scene extends Drawable {
        final int index;
        final boolean dark;
        final float unit;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        Shader gradient;
        final RectF dst=new RectF();
        Scene(int i,boolean night,float u){index=i;dark=night;unit=u;}
        protected void onBoundsChange(Rect b){
            if(b.isEmpty())return;
            Theme t=ChatTheme.theme;
            gradient=new LinearGradient(0,0,b.width()*.42f,b.height(),dark?new int[]{0xff211e3d,0xff39315a,0xff18394c}:new int[]{t==null?0xffcdf4ff:t.top,0xffeae0ff,t==null?0xffffe5eb:t.bottom},null,Shader.TileMode.CLAMP);
        }
        public void draw(Canvas c){
            Rect b=getBounds();if(b.isEmpty())return;
            p.setAlpha(255);p.setShader(gradient);c.drawRect(b,p);p.setShader(null);
            p.setColor(0x91fff4c5);c.drawCircle(b.width()*.76f,b.height()*.24f,b.width()*.21f,p);
            p.setColor(dark?0xff38315a:0xffe7e3ff);c.drawCircle(b.width()*.71f,b.height()*.21f,b.width()*.19f,p);
            Bitmap image=art[index];
            if(image!=null){
                float w=Math.min(b.width()*1.65f,b.height()*1.25f),h=w*image.getHeight()/image.getWidth();
                float x=b.width()*.55f-w/2,y=(b.height()-h)*.66f;
                dst.set(x,y,x+w,y+h);p.setAlpha(dark?108:190);c.drawBitmap(image,null,dst,p);
            }
            p.setColor(0xcaffffff);
            for(int i=1;i<=19;i++){
                float x=b.width()*((i*.618f)%1),y=b.height()*((i*.371f)%1),r=(1+i%3)*unit;
                c.drawOval(x-r,y-.35f*unit,x+r,y+.35f*unit,p);
                c.drawOval(x-.35f*unit,y-r,x+.35f*unit,y+r,p);
            }
        }
        public int getOpacity(){return PixelFormat.OPAQUE;}
        public void setAlpha(int a){}
        public void setColorFilter(ColorFilter f){}
    }
}
