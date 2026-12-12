package gravisuite.client;

import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gravisuite.EntityPlasmaBall;
import gravisuite.GraviSuite;
import gravisuite.ServerProxy;
import gravisuite.TileEntityRelocatorPortal;
import gravisuite.client.BlockRelocatorPortalRenderer;
import gravisuite.client.RenderPlasmaBall;
import gravisuite.client.TileRelocatorPortalRenderer;
import gravisuite.keyboard.KeyHandler;
import gravisuite.keyboard.KeyboardClient;
import ic2.core.IC2;
import ic2.core.audio.AudioSource;
import ic2.core.audio.PositionSpec;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;

@SideOnly(Side.CLIENT)
public class ClientProxy extends ServerProxy {
   private static final Map<EntityPlayer, AudioSource> JETPACK_AUDIO_SOURCES = new WeakHashMap<EntityPlayer, AudioSource>();
   public static Minecraft mc = FMLClientHandler.instance().getClient();

   public void initCore() {
      FMLCommonHandler.instance().bus().register(new KeyHandler());
      KeyboardClient.registerKeys();
   }

   public EntityPlayer getPlayerInstance() {
      return Minecraft.getMinecraft().thePlayer;
   }

   public void registerSoundHandler() {
      if(GraviSuite.audioManager != null) {
         GraviSuite.audioManager.initialize();
      }
   }

   @Override
   public void onClientPlayerTick(EntityPlayer player) {
      if(player != null && player == this.getPlayerInstance()) {
         ClientTickHandler.onTickPlayer(player);
      }
   }

   @Override
   public void updateJetpackAudio(EntityPlayer player, boolean jetpackActive) {
      if(GraviSuite.isSimulating()) {
         return;
      }
      if(GraviSuite.disableSounds || !jetpackActive) {
         this.stopJetpackAudio(player);
         return;
      }

      AudioSource audioSource = JETPACK_AUDIO_SOURCES.get(player);
      if(audioSource == null) {
         audioSource = IC2.audioManager.createSource(player, PositionSpec.Backpack, "Tools/Jetpack/JetpackLoop.ogg", true, false, IC2.audioManager.getDefaultVolume());
         if(audioSource == null) {
            return;
         }
         JETPACK_AUDIO_SOURCES.put(player, audioSource);
         audioSource.play();
      }

      audioSource.updatePosition();
   }

   @Override
   public void stopJetpackAudio(EntityPlayer player) {
      if(GraviSuite.isSimulating()) {
         return;
      }
      if(player != null) {
         AudioSource audioSource = JETPACK_AUDIO_SOURCES.remove(player);
         if(audioSource != null) {
            audioSource.remove();
         }
      }
   }

   @Override
   public void clearJetpackAudioSources() {
      if(GraviSuite.isSimulating()) {
         return;
      }
      for(AudioSource audioSource : JETPACK_AUDIO_SOURCES.values()) {
         if(audioSource != null) {
            audioSource.remove();
         }
      }
      JETPACK_AUDIO_SOURCES.clear();
   }

   public void registerRenderers() {
      RenderingRegistry.registerEntityRenderingHandler(EntityPlasmaBall.class, new RenderPlasmaBall(1.0F));
      GraviSuite.blockRelocatorPortalRenderID = RenderingRegistry.getNextAvailableRenderId();
      RenderingRegistry.registerBlockHandler(new BlockRelocatorPortalRenderer());
      ClientRegistry.bindTileEntitySpecialRenderer(TileEntityRelocatorPortal.class, new TileRelocatorPortalRenderer());
   }

   public int addArmor(String armorName) {
      return RenderingRegistry.addNewArmourRendererPrefix(armorName);
   }

   public static void sendPlayerMessage(EntityPlayer player, String message) {
      if(!mc.theWorld.isRemote) {
         player.addChatMessage(new ChatComponentText(message));
      }

   }
}
