package local.moon;
import java.util.*;
import org.json.*;
public final class Theme {
    static final String KAGUYA="{\"version\":1,\"name\":\"超时空辉夜姬\",\"global\":true,\"top\":\"#CFF5FF\",\"bottom\":\"#FFE3EF\",\"sent\":\"#BAAAFF\",\"received\":\"#FFF8FF\",\"accent\":\"#714598\",\"effect\":\"none\",\"particle\":\"#FFFFFF\",\"count\":0}";
    final boolean global;
    static final String[] BUILT={
        "{\"version\":1,\"name\":\"紫藤初雪\",\"top\":\"#F5F1FC\",\"bottom\":\"#DAD9F2\",\"sent\":\"#C1A0F4\",\"received\":\"#F8F5FF\",\"accent\":\"#7350AC\",\"effect\":\"snow\",\"particle\":\"#FFFFFF\",\"count\":30}",
        "{\"version\":1,\"name\":\"春日来信\",\"top\":\"#FFF8F3\",\"bottom\":\"#FFDFE3\",\"sent\":\"#FFA5AF\",\"received\":\"#FFF7E1\",\"accent\":\"#A54765\",\"effect\":\"petals\",\"particle\":\"#F792AD\",\"count\":17}",
        "{\"version\":1,\"name\":\"月下流萤\",\"top\":\"#20223F\",\"bottom\":\"#17434D\",\"sent\":\"#88DFCA\",\"received\":\"#ACD9E7\",\"accent\":\"#24655F\",\"effect\":\"firefly\",\"particle\":\"#FFF2AC\",\"count\":24}"
    };
    final String name,effect,raw;
    final int top,bottom,sent,received,accent,particle,count;
    static int color(JSONObject o,String key)throws JSONException{
        String s=o.getString(key);
        if(!s.matches("#[0-9a-fA-F]{6}"))throw new IllegalArgumentException(key);
        return Integer.parseInt(s.substring(1),16)|0xff000000;
    }
    Theme(String data)throws JSONException{
        if(data.length()>16384)throw new IllegalArgumentException("length");
        JSONObject o=new JSONObject(data);
        global=o.optBoolean("global",false);
        if(o.getInt("version")!=1)throw new IllegalArgumentException("version");
        name=o.getString("name").trim();
        if(name.isEmpty()||name.length()>32||name.contains("\n"))throw new IllegalArgumentException("name");
        effect=o.getString("effect");
        if(!Arrays.asList("snow","petals","firefly","none").contains(effect))throw new IllegalArgumentException("effect");
        count=o.getInt("count");if(count<0||count>48)throw new IllegalArgumentException("count");
        top=color(o,"top");bottom=color(o,"bottom");sent=color(o,"sent");received=color(o,"received");accent=color(o,"accent");particle=color(o,"particle");
        raw=o.toString();
    }
}
