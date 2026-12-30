package local.moon;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import java.io.*;
import java.util.Collections;

final class Icons {
    static final String[] names={"Kaguya","Iroha","Yachiyo"};
    static void choose(Activity a){
        new AlertDialog.Builder(a).setTitle("桌面图标").setItems(new String[]{
            "辉夜  ·  默认","酒寄彩叶","月见八千代","从相册创建桌面快捷方式…"},(d,i)->{
            if(i==3){ChatTheme.pick(a,true);return;}
            try{
                PackageManager pm=a.getPackageManager();
                String pkg=a.getPackageName();
                ComponentName target=new ComponentName(pkg,pkg+"."+names[i]);
                pm.setComponentEnabledSetting(target,1,PackageManager.DONT_KILL_APP);
                for(int j=0;j<names.length;j++)if(j!=i)
                    pm.setComponentEnabledSetting(new ComponentName(pkg,pkg+"."+names[j]),2,PackageManager.DONT_KILL_APP);
                ChatTheme.note(a,"图标已切换，桌面刷新可能需要一点时间");
            }catch(RuntimeException ex){ChatTheme.note(a,"桌面图标切换未完成，请重新选择");}
        }).setNegativeButton("取消",null).show();
    }
    static void pin(Activity a,Uri uri){
        if(Build.VERSION.SDK_INT<26){ChatTheme.note(a,"自选快捷方式需要 Android 8 以上");return;}
        new Thread(()->{
            try{
                BitmapFactory.Options opt=new BitmapFactory.Options();
                opt.inJustDecodeBounds=true;
                try(InputStream in=a.getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opt);}
                if(opt.outWidth<=0||opt.outHeight<=0)throw new IOException();
                opt.inJustDecodeBounds=false;opt.inSampleSize=1;
                while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>768)opt.inSampleSize*=2;
                Bitmap b;
                try(InputStream in=a.getContentResolver().openInputStream(uri)){b=BitmapFactory.decodeStream(in,null,opt);}
                if(b==null)throw new IOException();
                int w=b.getWidth(),h=b.getHeight(),e=Math.min(w,h);
                Bitmap icon=Bitmap.createScaledBitmap(Bitmap.createBitmap(b,(w-e)/2,(h-e)/2,e,e),192,192,true);
                ChatTheme.UI.post(()->{
                    if(a.isDestroyed()||a.isFinishing())return;
                    try{
                        ShortcutManager manager=a.getSystemService(ShortcutManager.class);
                        Intent open=new Intent(Intent.ACTION_MAIN).setClassName(a.getPackageName(),"com.tencent.mm.ui.LauncherUI")
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                        ShortcutInfo item=new ShortcutInfo.Builder(a,"moon.custom").setShortLabel("微信·本地版")
                            .setIcon(Icon.createWithBitmap(icon)).setIntent(open).build();
                        for(ShortcutInfo s:manager.getPinnedShortcuts())if(s.getId().equals(item.getId())){
                            ChatTheme.note(a,manager.updateShortcuts(Collections.singletonList(item))?"快捷方式已更新":"暂时无法更新，请稍后重试");return;
                        }
                        if(!manager.isRequestPinShortcutSupported()||!manager.requestPinShortcut(item,null))
                            ChatTheme.note(a,"桌面未接受快捷方式，请使用内置图标");
                    }catch(RuntimeException ex){ChatTheme.note(a,"桌面不支持自选快捷方式");}
                });
            }catch(Exception e){ChatTheme.UI.post(()->ChatTheme.note(a,"图片读取失败"));}
        },"MoonShortcut").start();
    }
}
