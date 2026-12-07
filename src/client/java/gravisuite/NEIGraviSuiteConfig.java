package gravisuite;

import codechicken.nei.api.IConfigureNEI;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Optional;
import java.lang.reflect.Method;
import net.minecraft.item.ItemStack;

@Optional.Interface(iface = "codechicken.nei.api.IConfigureNEI", modid = "NotEnoughItems")
public final class NEIGraviSuiteConfig implements IConfigureNEI {
   @Override
   @Optional.Method(modid = "NotEnoughItems")
   public String getName() {
      Mod mod = GraviSuite.class.getAnnotation(Mod.class);
      return mod == null ? "Gravitation Suite" : mod.name();
   }

   @Override
   @Optional.Method(modid = "NotEnoughItems")
   public String getVersion() {
      Mod mod = GraviSuite.class.getAnnotation(Mod.class);
      return mod == null ? "" : mod.version();
   }

   @Override
   @Optional.Method(modid = "NotEnoughItems")
   public void loadConfig() {
      if (!Loader.isModLoaded("NotEnoughItems")) {
         return;
      }

      try {
         Class<?> neiApi = Class.forName("codechicken.nei.api.API", true, getClass().getClassLoader());
         Method hideItem = neiApi.getMethod("hideItem", ItemStack.class);
         if (GraviSuite.blockRelocatorPortal != null) {
            hideItem.invoke(null, new ItemStack(GraviSuite.blockRelocatorPortal));
         }
         if (GraviSuite.sonicLauncher != null) {
            hideItem.invoke(null, new ItemStack(GraviSuite.sonicLauncher));
         }
      } catch (Exception exception) {
         GraviSuite.addLog("Unable to hide internal GraviSuite items from NEI: " + exception);
      }
   }
}
