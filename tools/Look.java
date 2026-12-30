import java.util.*;
import java.util.zip.*;
import java.util.regex.*;
import org.jf.dexlib2.*;
import org.jf.dexlib2.dexbacked.*;
import org.jf.dexlib2.iface.*;
import org.jf.dexlib2.iface.instruction.*;
import org.jf.dexlib2.iface.reference.*;
public class Look {
 public static void main(String[] a)throws Exception{
  var z=new ZipFile(a[0]); Pattern p=Pattern.compile(a[2]); boolean dump=a.length>3;
  for(String i:a[1].split(",")){
   var dex=new DexBackedDexFile(null,z.getInputStream(z.getEntry("classes"+(i.equals("1")?"":i)+".dex")).readAllBytes());
   for(ClassDef c:dex.getClasses()){
    if(dump&&!p.matcher(c.getType()).find()) continue;
    for(Method m:c.getMethods()){
     var body=m.getImplementation(); if(body==null)continue;
     if(dump){ if(a.length>4&&!m.getName().matches(a[4]))continue;
      System.out.println(m+" registers "+body.getRegisterCount()+" tries "+body.getTryBlocks().size());}
     int pc=0;
     for(Instruction op:body.getInstructions()){
      String ref=op instanceof ReferenceInstruction r?r.getReference().toString():"";
      if(!dump){ if(!ref.isEmpty()&&p.matcher(ref).find())System.out.println(i+" "+m+" @"+pc+" "+ref); }
      else{
       String s=pc+" "+op.getOpcode().name+" ";
       if(op instanceof FiveRegisterInstruction r)s+=Arrays.toString(Arrays.copyOf(new int[]{r.getRegisterC(),r.getRegisterD(),r.getRegisterE(),r.getRegisterF(),r.getRegisterG()},r.getRegisterCount()));
       if(op instanceof RegisterRangeInstruction r)s+="["+r.getStartRegister()+"..+"+r.getRegisterCount()+"]";
       if(op instanceof OneRegisterInstruction r)s+=r.getRegisterA()+" ";
       if(op instanceof TwoRegisterInstruction r)s+=r.getRegisterB()+" ";
       if(op instanceof ThreeRegisterInstruction r)s+=r.getRegisterC()+" ";
       if(op instanceof OffsetInstruction r)s+="->"+(pc+r.getCodeOffset());
       if(op instanceof WideLiteralInstruction r)s+="#"+r.getWideLiteral();
       System.out.println(s+ref);
      }
      pc+=op.getCodeUnits();
     }
    }
   }
  }
 }
}
