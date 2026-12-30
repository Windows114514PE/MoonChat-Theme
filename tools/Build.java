import java.util.*;
import java.util.zip.*;
import java.io.*;
import java.nio.file.*;
import org.jf.dexlib2.*;
import org.jf.dexlib2.dexbacked.*;
import org.jf.dexlib2.iface.*;
import org.jf.dexlib2.iface.instruction.*;
import org.jf.dexlib2.iface.reference.*;
import org.jf.dexlib2.immutable.*;
import org.jf.dexlib2.immutable.reference.*;
import org.jf.dexlib2.builder.*;
import org.jf.dexlib2.builder.instruction.*;
import org.jf.dexlib2.writer.pool.DexPool;
import static org.jf.dexlib2.Opcode.*;
class Build {
 static String target="Lo61/u;->d(Ljava/lang/String;JLcom/tencent/mm/modelbase/p0;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V";
 static int[] types={1,3,34,43,47,49,62,42,48,66,11,21,31,36,13,23,33,39,1107296305,822083633,1090519089,16777265,268435505,285212721,1048625,805306417};
 static int changes=0;
 static String helper="Llocal/moon/ChatTheme;";
 static Method replace(Method m,MutableMethodImplementation body){
  return new ImmutableMethod(m.getDefiningClass(),m.getName(),m.getParameters(),m.getReturnType(),m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),body);
 }
 static Method update(Method m) {
  if(m.toString().equals("Lcom/tencent/mm/ui/LauncherUI;->onCreate(Landroid/os/Bundle;)V")){
   var b=new MutableMethodImplementation(m.getImplementation());
   var call=new ImmutableMethodReference(helper,"install",List.of("Landroid/app/Activity;"),"V");
   b.addInstruction(0,new BuilderInstruction3rc(INVOKE_STATIC_RANGE,b.getRegisterCount()-2,1,call));
   changes++;return replace(m,b);
  }
  if(m.toString().equals("Lcom/tencent/mm/ui/chatting/adapter/k;->E0(Lp16/s0;I)V")){
   var b=new MutableMethodImplementation(m.getImplementation());
   var call=new ImmutableMethodReference(helper,"bind",List.of("Landroid/view/View;","Ltm/d8;"),"V");
   int i=b.newLabelForAddress(197).getLocation().getIndex();
   b.addInstruction(i,new BuilderInstruction35c(INVOKE_STATIC,2,1,2,0,0,0,call));
   changes++;return replace(m,b);
  }
  if(m.toString().equals("Lcom/tencent/mm/plugin/setting/ui/setting_new/base/BaseSettingPrefUI;->onCreate(Landroid/os/Bundle;)V")){
   var b=new MutableMethodImplementation(m.getImplementation());
   var call=new ImmutableMethodReference(helper,"install",List.of("Landroid/app/Activity;"),"V");
   b.addInstruction(1,new BuilderInstruction35c(INVOKE_STATIC,1,7,0,0,0,0,call));
   changes++;return replace(m,b);
  }
  if(!m.toString().equals(target))return m;
  changes++;
  var body=new MutableMethodImplementation(m.getImplementation());
  if(body.getRegisterCount()!=26||body.getTryBlocks().size()!=0)throw new AssertionError();
  var normal=body.newLabelForAddress(480);
  int idx=normal.getLocation().getIndex();
  var ret=body.newLabelForAddress(935);
  if(body.getInstructions().get(ret.getLocation().getIndex()).getOpcode()!=RETURN_VOID)throw new AssertionError();
  if(!((ReferenceInstruction)body.getInstructions().get(idx-2)).getReference().toString().equals("Lcom/tencent/mm/storage/i9;->getType()I"))throw new AssertionError();
  if(((OneRegisterInstruction)body.getInstructions().get(idx-1)).getRegisterA()!=5)throw new AssertionError();
  var outgoing=new ImmutableMethodReference("Ltm/d8;","C0",List.of(),"I");
  var empty=new ImmutableMethodReference("Landroid/text/TextUtils;","isEmpty",List.of("Ljava/lang/CharSequence;"),"Z");
  List<BuilderInstruction> seq=new ArrayList<>();
  seq.add(new BuilderInstruction35c(INVOKE_VIRTUAL,1,7,0,0,0,0,outgoing));
  seq.add(new BuilderInstruction11x(MOVE_RESULT,6));
  seq.add(new BuilderInstruction21t(IF_NEZ,6,normal));
  // B7 passes the announcement id in v7, followed by the logger tag in v8.
  // The eight words of the instance call are placed at v18..v25 in d().
  seq.add(new BuilderInstruction3rc(INVOKE_STATIC_RANGE,24,1,empty));
  seq.add(new BuilderInstruction11x(MOVE_RESULT,6));
  seq.add(new BuilderInstruction21t(IF_EQZ,6,normal));
  var ctx=new ImmutableMethodReference("Lcom/tencent/mm/sdk/platformtools/y2;","c",List.of(),"Landroid/content/Context;");
  var save=new ImmutableMethodReference(helper,"keep",List.of("Landroid/content/Context;","Ltm/d8;"),"Z");
  body.addInstruction(idx,new BuilderInstruction10x(RETURN_VOID));
  body.addInstruction(idx,new BuilderInstruction21t(IF_EQZ,6,normal));
  body.addInstruction(idx,new BuilderInstruction11x(MOVE_RESULT,6));
  body.addInstruction(idx,new BuilderInstruction35c(INVOKE_STATIC,2,6,7,0,0,0,save));
  body.addInstruction(idx,new BuilderInstruction11x(MOVE_RESULT_OBJECT,6));
  body.addInstruction(idx,new BuilderInstruction35c(INVOKE_STATIC,0,0,0,0,0,0,ctx));
  var keep=body.newLabelForIndex(idx);
  for(int t:types){
   if(t<32768)seq.add(new BuilderInstruction21s(CONST_16,6,t));
   else seq.add(new BuilderInstruction31i(CONST,6,t));
   seq.add(new BuilderInstruction22t(IF_EQ,5,6,keep));
  }
  seq.add(new BuilderInstruction20t(GOTO_16,normal));
  for(var ins:seq)body.addInstruction(idx++,ins);
  return new ImmutableMethod(m.getDefiningClass(),m.getName(),m.getParameters(),m.getReturnType(),m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),body);
 }
 public static void main(String[] args)throws Exception{
  var zip=new ZipFile(args[0]);
  for(String name:new String[]{"classes10.dex","classes.dex"}){
  changes=0;
  var data=zip.getInputStream(zip.getEntry(name)).readAllBytes();
  var dex=new DexBackedDexFile(null,data);
  var classes=new ArrayList<ClassDef>();
  for(ClassDef c:dex.getClasses()){
   if(!Set.of("Lo61/u;","Lcom/tencent/mm/ui/LauncherUI;","Lcom/tencent/mm/ui/chatting/adapter/k;","Lcom/tencent/mm/plugin/setting/ui/setting_new/base/BaseSettingPrefUI;").contains(c.getType())){classes.add(c);continue;}
   var methods=new ArrayList<Method>();
   for(Method m:c.getMethods())methods.add(update(m));
   classes.add(new ImmutableClassDef(c.getType(),c.getAccessFlags(),c.getSuperclass(),c.getInterfaces(),c.getSourceFile(),c.getAnnotations(),c.getFields(),methods));
  }
  if(changes!=(name.equals("classes.dex")?1:3))throw new AssertionError();
  System.out.println("classes: "+classes.size()+", modified methods: "+changes);
  DexPool.writeTo(Path.of(args[1],name).toString(),new DexFile(){
   public Set<? extends ClassDef> getClasses(){return new LinkedHashSet<>(classes);}
   public Opcodes getOpcodes(){return dex.getOpcodes();}
  });
  }
 }
}
