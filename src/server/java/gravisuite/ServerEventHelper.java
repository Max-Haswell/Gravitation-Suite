package gravisuite;

import com.gamerforea.eventhelper.util.EventUtils;
import net.minecraft.entity.player.EntityPlayer;

/** Server-side adapters for optional protection events. */
public final class ServerEventHelper {
   private ServerEventHelper() {
   }

   public static boolean cantBreakBlock(EntityPlayer player, int x, int y, int z) {
      return EventUtils.cantBreak(player, x, y, z);
   }
}
