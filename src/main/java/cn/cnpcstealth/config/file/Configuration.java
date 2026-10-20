package cn.cnpcstealth.config.file;
import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import java.io.File;
import java.util.*;
/** Small TOML-backed configuration adapter; all global perception options live in one file. */
public final class Configuration {
 private final CommentedConfig config;
 private boolean changed;
 public Configuration(){config=CommentedConfig.inMemory();}
 public Configuration(File file){config=CommentedFileConfig.builder(file).sync().preserveInsertionOrder().build();}
 public void load(){if(config instanceof CommentedFileConfig f)f.load();}
 public void save(){if(config instanceof CommentedFileConfig f)f.save();changed=false;}
 public boolean contains(String c,String k){return config.contains(List.of(c,k));}
 public Property get(String c,String k,Object v){return get(c,k,v,"");}
 public boolean hasChanged(){return changed;}
 public Property get(String category,String key,Object fallback,String comment){
  List<String> path=List.of(category,key);
  if(!config.contains(path)){config.set(path,fallback instanceof String[] a?Arrays.asList(a):fallback);changed=true;}
  config.setComment(path,comment);return new Property(path);
 }
 public Property get(String c,String k,double v,String comment,double min,double max){return get(c,k,v,comment);}
 public float getFloat(String k,String c,float v,float min,float max,String comment){return (float)Math.max(min,Math.min(max,get(c,k,v,comment).getDouble()));}
 public int getInt(String k,String c,int v,int min,int max,String comment){return (int)Math.max(min,Math.min(max,get(c,k,v,comment).getDouble()));}
 public String[] getStringList(String k,String c,String[] v,String comment){return get(c,k,v,comment).getStringList();}
 public final class Property {
  private final List<String> path;
  Property(List<String> p){path=p;}
  public Property setRequiresMcRestart(boolean value){return this;}
  public boolean getBoolean(){Object v=config.get(path);return v instanceof Boolean b?b:Double.parseDouble(v.toString())!=0;}
  public double getDouble(){Object v=config.get(path);return v instanceof Number n?n.doubleValue():Double.parseDouble(v.toString());}
  public String[] getStringList(){List<?> v=config.get(path);return v.stream().map(Object::toString).toArray(String[]::new);}
  public void set(Object value){config.set(path,value instanceof String[] a?Arrays.asList(a):value);changed=true;}
 }
}
