package gravisuite;

import gravisuite.GraviSuite;
import gravisuite.IItemTickListener;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

public class ServerTickHandler {
   public static Map<EntityPlayer, Boolean> isFlyActiveByMod = new WeakHashMap<EntityPlayer, Boolean>();
   public static Map<EntityPlayer, Boolean> lastUndressed = new WeakHashMap<EntityPlayer, Boolean>();
   public static Map<EntityPlayer, Boolean> isLastCreativeState = new WeakHashMap<EntityPlayer, Boolean>();

   public static void ontickPlayer(EntityPlayer player) {

      for(int i = 0; i < player.inventory.mainInventory.length; ++i) {
         ItemStack mainItem = player.inventory.mainInventory[i];
         if(mainItem != null && mainItem.getItem() instanceof IItemTickListener) {
            ((IItemTickListener)mainItem.getItem()).onTick(player, mainItem);
         }
      }

      ItemStack itemstack = player.inventory.armorInventory[2];
      if(itemstack != null && itemstack.getItem() == GraviSuite.graviChestPlate) {
         if(player.posY > 262.0D && !player.capabilities.isCreativeMode) {
            player.setPosition(player.posX, 262.0D, player.posZ);
         }
      } else if(GraviSuite.proxy.checkFlyActiveByMod(player) && !GraviSuite.proxy.checkLastUndressed(player)) {
         if(!player.capabilities.isCreativeMode) {
            player.capabilities.allowFlying = false;
            player.capabilities.isFlying = false;
         }

         GraviSuite.proxy.SetFlyActiveByMod(player, Boolean.valueOf(false));
         GraviSuite.proxy.SetLastUndressed(player, Boolean.valueOf(true));
      }

   }

   public static boolean checkLastUndressed(EntityPlayer player) {
      return Boolean.TRUE.equals(lastUndressed.get(player));
   }

   public static boolean checkFlyActiveByMode(EntityPlayer player) {
      return Boolean.TRUE.equals(isFlyActiveByMod.get(player));
   }

   public static boolean checkLastCreativeState(EntityPlayer player) {
      return Boolean.TRUE.equals(isLastCreativeState.get(player));
   }

   public static void clearPlayerState(EntityPlayer player) {
      if(player != null) {
         isFlyActiveByMod.remove(player);
         lastUndressed.remove(player);
         isLastCreativeState.remove(player);
      }
   }
}
