package gravisuite;

import cpw.mods.fml.common.FMLCommonHandler;
import gravisuite.GraviSuite;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;

public class ServerProxy {
   // The integrated server and client can access proxy state from different threads.
   private final Map<EntityPlayer, Boolean> isFlyActiveByMod = Collections.synchronizedMap(new WeakHashMap<EntityPlayer, Boolean>());
   private final Map<EntityPlayer, Boolean> lastUndressed = Collections.synchronizedMap(new WeakHashMap<EntityPlayer, Boolean>());
   private final Map<EntityPlayer, Boolean> isLastCreativeState = Collections.synchronizedMap(new WeakHashMap<EntityPlayer, Boolean>());

   public void initCore() {
   }

   public static void sendPlayerMessage(EntityPlayer player, String message) {
      if(GraviSuite.isSimulating()) {
         player.addChatMessage(new ChatComponentTranslation(message, new Object[0]));
      }

   }

   public void SetLastUndressed(EntityPlayer player, Boolean value) {
      this.lastUndressed.put(player, value);
   }

   public void SetFlyActiveByMod(EntityPlayer player, Boolean value) {
      this.isFlyActiveByMod.put(player, value);
   }

   public void SetLastCreativeState(EntityPlayer player, Boolean value) {
      this.isLastCreativeState.put(player, value);
   }

   public boolean checkLastUndressed(EntityPlayer player) {
      return Boolean.TRUE.equals(this.lastUndressed.get(player));
   }

   public boolean checkFlyActiveByMod(EntityPlayer player) {
      return Boolean.TRUE.equals(this.isFlyActiveByMod.get(player));
   }

   public boolean checkLastCreativeState(EntityPlayer player) {
      return Boolean.TRUE.equals(this.isLastCreativeState.get(player));
   }

   public void clearPlayerState(EntityPlayer player) {
      if(player == null) {
         this.isFlyActiveByMod.clear();
         this.lastUndressed.clear();
         this.isLastCreativeState.clear();
      } else {
         this.isFlyActiveByMod.remove(player);
         this.lastUndressed.remove(player);
         this.isLastCreativeState.remove(player);
      }
   }

   public static boolean isSimulating() {
      return !FMLCommonHandler.instance().getEffectiveSide().isClient();
   }

   public void onClientPlayerTick(EntityPlayer player) {
   }

   public void updateJetpackAudio(EntityPlayer player, boolean jetpackActive) {
   }

   public void stopJetpackAudio(EntityPlayer player) {
   }

   public void clearJetpackAudioSources() {
   }

   public void playSoundSp(String sound, float var2, float var3) {
   }

   public void registerSoundHandler() {
   }

   public void registerRenderers() {
   }

   public EntityPlayer getPlayerInstance() {
      return null;
   }

   public int addArmor(String armorName) {
      return 0;
   }
}
