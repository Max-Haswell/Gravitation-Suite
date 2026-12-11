package gravisuite.keyboard;

import gravisuite.GraviSuite;
import gravisuite.ItemAdvancedJetPack;
import gravisuite.ItemGraviChestPlate;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

public class Keyboard {
   private static final int BOOST_KEY = 1;
   private static final int ALT_KEY = 2;
   private static final int MODE_KEY = 4;
   private static final int FORWARD_KEY = 8;
   private static final int JUMP_KEY = 16;
   private static final int SNEAK_KEY = 32;
   private static final int KNOWN_KEY_MASK = BOOST_KEY | ALT_KEY | MODE_KEY | FORWARD_KEY | JUMP_KEY | SNEAK_KEY;
   private static final Map<EntityPlayer, Integer> keyStates = Collections.synchronizedMap(new WeakHashMap<EntityPlayer, Integer>());

   private static int getKeyState(EntityPlayer player) {
      Integer state = keyStates.get(player);
      return state == null ? 0 : state.intValue();
   }

   public static boolean isBoostKeyDown(EntityPlayer player) {
      return (getKeyState(player) & BOOST_KEY) != 0;
   }

   public static boolean isAltKeyDown(EntityPlayer player) {
      return (getKeyState(player) & ALT_KEY) != 0;
   }

   public static boolean isModeKeyDown(EntityPlayer player) {
      return (getKeyState(player) & MODE_KEY) != 0;
   }

   public static boolean isForwardKeyDown(EntityPlayer player) {
      return (getKeyState(player) & FORWARD_KEY) != 0;
   }

   public static boolean isJumpKeyDown(EntityPlayer player) {
      return (getKeyState(player) & JUMP_KEY) != 0;
   }

   public static boolean isSneakKeyDown(EntityPlayer player) {
      return (getKeyState(player) & SNEAK_KEY) != 0;
   }

   public void sendKeyUpdate(EntityPlayer player) {
   }

   public void processKeyPressed(EntityPlayer player, int keyPressed) {
      if(player == null) {
         return;
      }

      if(keyPressed == 1) {
         ItemStack itemstack = player.inventory.armorInventory[2];
         if(itemstack != null && itemstack.getItem() == GraviSuite.graviChestPlate) {
            ItemGraviChestPlate.switchFlyState(player, itemstack);
         }

         if(itemstack != null && (itemstack.getItem() == GraviSuite.advJetpack || itemstack.getItem() == GraviSuite.advNanoChestPlate)) {
            ItemAdvancedJetPack.switchFlyState(player, itemstack);
         }
      }

      if(keyPressed == 2) {
         ItemStack itemstack = player.inventory.armorInventory[2];
         if(itemstack != null && (itemstack.getItem() == GraviSuite.advJetpack || itemstack.getItem() == GraviSuite.advNanoChestPlate) && isJumpKeyDown(player)) {
            ItemAdvancedJetPack.switchWorkMode(player, itemstack);
         }

         if(itemstack != null && itemstack.getItem() == GraviSuite.graviChestPlate && isJumpKeyDown(player)) {
            ItemGraviChestPlate.switchWorkMode(player, itemstack);
         }
      }

      if(keyPressed == 3) {
         player.capabilities.allowFlying = false;
         player.capabilities.isFlying = false;
         GraviSuite.proxy.SetFlyActiveByMod(player, Boolean.valueOf(false));
         GraviSuite.proxy.SetLastUndressed(player, Boolean.valueOf(true));
      }
   }

   public void processKeyUpdate(EntityPlayer player, int keyState) {
      if(player != null) {
         keyStates.put(player, Integer.valueOf(keyState & KNOWN_KEY_MASK));
      }
   }

   public static void clearPlayerState(EntityPlayer player) {
      if(player != null) {
         keyStates.remove(player);
      }
   }
}
