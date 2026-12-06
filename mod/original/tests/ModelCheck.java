import java.nio.file.*;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.render.model.json.JsonUnbakedModel;
import net.minecraft.client.item.ItemAsset;
import net.minecraft.client.render.item.model.CompositeItemModel;
import net.minecraft.client.render.item.model.ItemModelTypes;
public class ModelCheck {
 public static void main(String[] args) throws Exception {
   int n=0;
   try(var paths=Files.list(Path.of(args[0],"models/item"))) {
     for(var f: paths.filter(p->p.toString().endsWith(".json")).toList()) {
       try(var r=Files.newBufferedReader(f)) {
         var model=JsonUnbakedModel.deserialize(r);
         if(model.geometry()==null) throw new AssertionError("Missing geometry: "+f);
         System.out.println("OK geometry "+f.getFileName()); n++;
       }
     }
   }
   if(n!=18) throw new AssertionError("Expected 18 body/head models");
   net.minecraft.SharedConstants.createGameVersion();
   net.minecraft.Bootstrap.initialize();
   ItemModelTypes.bootstrap();
   n=0;
   try(var paths=Files.list(Path.of(args[0],"items"))) {
     for(var f: paths.filter(p->p.toString().endsWith(".json")).toList()) {
       try(var r=Files.newBufferedReader(f)) {
         var model=ItemAsset.CODEC.parse(JsonOps.INSTANCE,JsonParser.parseReader(r)).getOrThrow();
         if(!(model.model() instanceof CompositeItemModel.Unbaked) || model.properties().handAnimationOnSwap()) throw new AssertionError("Invalid composite: "+f);
         System.out.println("OK composite "+f.getFileName()); n++;
       }
     }
   }
   if(n!=9) throw new AssertionError("Expected 9 composite item definitions");
 }
}
