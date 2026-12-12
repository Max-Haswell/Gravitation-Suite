package gravisuite;

import net.minecraft.entity.player.EntityPlayer;

/** Client-side counterpart; protection checks are authoritative on the server. */
public final class ServerEventHelper {
   private ServerEventHelper() {
   }

   public static boolean cantBreakBlock(EntityPlayer player, int x, int y, int z) {
      return false;
   }
}
