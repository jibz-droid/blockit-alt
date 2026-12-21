package android.content;
import java.util.*;
public class SharedPreferences {
    private final Map<String,Object> map=new HashMap<>();
    public Map<String,?> getAll(){return map;}
    public boolean contains(String k){return map.containsKey(k);}
    public boolean getBoolean(String k,boolean v){return (boolean)map.getOrDefault(k,v);}
    public String getString(String k,String v){return (String)map.getOrDefault(k,v);}
    public long getLong(String k,long v){return (long)map.getOrDefault(k,v);}
    public int getInt(String k,int v){return (int)map.getOrDefault(k,v);}
    @SuppressWarnings("unchecked")
    public Set<String> getStringSet(String k,Set<String> v){return (Set<String>)map.getOrDefault(k,v);}
    public Editor edit(){return new Editor();}
    public class Editor{
        Map<String,Object> temp=new HashMap<>();
        public Editor putBoolean(String k,boolean v){temp.put(k,v);return this;}
        public Editor putInt(String k,int v){temp.put(k,v);return this;}
        public Editor putLong(String k,long v){temp.put(k,v);return this;}
        public Editor putStringSet(String k,Set<String> v){temp.put(k,v);return this;}
        public Editor putString(String k,String v){temp.put(k,v);return this;}
        public void apply(){map.putAll(temp);}
        public boolean commit(){apply();return true;}
    }
}
