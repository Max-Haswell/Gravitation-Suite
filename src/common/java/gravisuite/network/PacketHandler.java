package gravisuite.network;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.FMLEventChannel;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.FMLNetworkEvent.ClientCustomPacketEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent.ServerCustomPacketEvent;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import gravisuite.GraviSuite;
import gravisuite.network.PacketKeyPress;
import gravisuite.network.PacketKeyboardUpdate;
import gravisuite.network.PacketManagePoints;
import io.netty.buffer.ByteBufInputStream;
import io.netty.buffer.Unpooled;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.server.MinecraftServer;

public class PacketHandler {
   public static String channelName = "GraviSuite";
   private static FMLEventChannel channel;

   public PacketHandler() {
      channel = NetworkRegistry.INSTANCE.newEventDrivenChannel(channelName);
      channel.register(this);
   }

   @SubscribeEvent
   public void onPacket(ServerCustomPacketEvent event) {
      final io.netty.buffer.ByteBuf payloadBuffer = event.packet.payload();
      final byte[] payload = new byte[payloadBuffer.readableBytes()];
      payloadBuffer.getBytes(payloadBuffer.readerIndex(), payload);
      final EntityPlayer player = ((NetHandlerPlayServer)event.handler).playerEntity;
      final MinecraftServer server = MinecraftServer.getServer();
      if(server == null) {
         return;
      }

      server.func_152344_a(new Runnable() {
         public void run() {
            PacketHandler.this.onPacketData(new ByteArrayInputStream(payload), player);
         }
      });
   }

   @SubscribeEvent
   public void onPacket(ClientCustomPacketEvent event) {
      this.onPacketData(new ByteBufInputStream(event.packet.payload()), (EntityPlayer)null);
   }

   public void onPacketData(InputStream is, EntityPlayer player) {
      DataInputStream data = new DataInputStream(is);

      try {
         int packetId = data.readByte();
         switch(packetId) {
         case 0:
            PacketKeyboardUpdate packetKU = new PacketKeyboardUpdate();
            packetKU.readData(data);
            packetKU.execute(player);
            break;
         case 1:
            PacketKeyPress packetKP = new PacketKeyPress();
            packetKP.readData(data);
            packetKP.execute(player);
            break;
         case 2:
            PacketManagePoints packetMngPoint = new PacketManagePoints();
            packetMngPoint.readData(data);
            packetMngPoint.managePoint(player, packetMngPoint.pointName, packetMngPoint.action);
         }
      } catch (Exception exception) {
         GraviSuite.addLog("Unable to process network packet: " + exception.getMessage());
      }

   }

   private static FMLProxyPacket makePacket(byte[] data) {
      return new FMLProxyPacket(Unpooled.wrappedBuffer(data), channelName);
   }

   public static void sendPacket(byte[] data) {
      if(FMLCommonHandler.instance().getEffectiveSide().isClient()) {
         channel.sendToServer(makePacket(data));
      } else {
         channel.sendToAll(makePacket(data));
      }

   }

   public static void sendPacket(byte[] data, EntityPlayerMP player) {
      channel.sendTo(makePacket(data), player);
   }
}
