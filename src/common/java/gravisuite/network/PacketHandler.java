package gravisuite.network;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.FMLEventChannel;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.FMLNetworkEvent.ClientCustomPacketEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent.ServerCustomPacketEvent;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import cpw.mods.fml.common.gameevent.TickEvent;
import gravisuite.GraviSuite;
import gravisuite.network.PacketKeyPress;
import gravisuite.network.PacketKeyboardUpdate;
import gravisuite.network.PacketManagePoints;
import io.netty.buffer.ByteBufInputStream;
import io.netty.buffer.Unpooled;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;

public class PacketHandler {
   private static final int MAX_PACKET_BYTES = 64;
   private static final int MAX_PENDING_SERVER_PACKETS = 512;
   private static final int MAX_SERVER_PACKETS_PER_TICK = 128;
   public static String channelName = "GraviSuite";
   private static FMLEventChannel channel;
   private static long lastPacketErrorLogTime;
   private final Queue<Runnable> pendingServerTasks = new ConcurrentLinkedQueue<Runnable>();
   private final AtomicInteger pendingServerPacketCount = new AtomicInteger();

   public PacketHandler() {
      channel = NetworkRegistry.INSTANCE.newEventDrivenChannel(channelName);
      channel.register(this);
      FMLCommonHandler.instance().bus().register(this);
   }

   @SubscribeEvent
   public void onPacket(ServerCustomPacketEvent event) {
      if(!(event.handler instanceof NetHandlerPlayServer)) {
         return;
      }

      final io.netty.buffer.ByteBuf payloadBuffer = event.packet.payload();
      if(!hasValidPacketEnvelope(payloadBuffer)) {
         return;
      }
      final int payloadLength = payloadBuffer.readableBytes();

      final EntityPlayer player = ((NetHandlerPlayServer)event.handler).playerEntity;
      if(player == null) {
         return;
      }
      if(this.pendingServerPacketCount.incrementAndGet() > MAX_PENDING_SERVER_PACKETS) {
         this.pendingServerPacketCount.decrementAndGet();
         return;
      }

      boolean enqueued = false;
      try {
         final byte[] payload = new byte[payloadLength];
         payloadBuffer.getBytes(payloadBuffer.readerIndex(), payload);
         this.pendingServerTasks.add(new Runnable() {
            public void run() {
               PacketHandler.this.onPacketData(new ByteArrayInputStream(payload), player);
            }
         });
         enqueued = true;
      } finally {
         if(!enqueued) {
            this.pendingServerPacketCount.decrementAndGet();
         }
      }
   }

   @SubscribeEvent
   public void onServerTick(TickEvent.ServerTickEvent event) {
      if(event.phase != TickEvent.Phase.END) {
         return;
      }

      int processed = 0;
      Runnable task;
      while(processed < MAX_SERVER_PACKETS_PER_TICK && (task = this.pendingServerTasks.poll()) != null) {
         this.pendingServerPacketCount.decrementAndGet();
         ++processed;
         try {
            task.run();
         } catch (Exception exception) {
            GraviSuite.addLog("Unable to process queued network packet: " + exception.getMessage());
         }
      }
   }

   @SubscribeEvent
   public void onPacket(ClientCustomPacketEvent event) {
      io.netty.buffer.ByteBuf payload = event.packet.payload();
      if(!hasValidPacketEnvelope(payload)) {
         return;
      }
      this.onPacketData(new ByteBufInputStream(payload), (EntityPlayer)null);
   }

   public void onPacketData(InputStream is, EntityPlayer player) {
      DataInputStream data = new DataInputStream(is);

      try {
         int packetId = data.readUnsignedByte();
         switch(packetId) {
         case 0:
            PacketKeyboardUpdate packetKU = new PacketKeyboardUpdate();
            packetKU.readData(data);
            ensureNoTrailingPacketData(data);
            packetKU.execute(player);
            break;
         case 1:
            PacketKeyPress packetKP = new PacketKeyPress();
            packetKP.readData(data);
            ensureNoTrailingPacketData(data);
            packetKP.execute(player);
            break;
         case 2:
            PacketManagePoints packetMngPoint = new PacketManagePoints();
            packetMngPoint.readData(data);
            ensureNoTrailingPacketData(data);
            packetMngPoint.managePoint(player, packetMngPoint.pointName, packetMngPoint.action);
         }
      } catch (IOException exception) {
         // Malformed payloads are discarded; do not let an invalid-packet flood spam the log.
      } catch (RuntimeException exception) {
         logPacketProcessingError(exception);
      }

   }

   private static boolean hasValidPacketEnvelope(io.netty.buffer.ByteBuf payload) {
      int length = payload.readableBytes();
      if(length <= 0 || length > MAX_PACKET_BYTES) {
         return false;
      }

      int start = payload.readerIndex();
      int packetId = payload.getUnsignedByte(start);
      if(packetId == 0 || packetId == 1) {
         return length == 5;
      }
      if(packetId == 2 && length >= 4) {
         int action = payload.getUnsignedByte(start + 1);
         int nameLength = payload.getUnsignedShort(start + 2);
         return action <= PacketManagePoints.SELECT_DEFAULT
            && nameLength > 0
            && nameLength <= PacketManagePoints.MAX_POINT_NAME_BYTE_LENGTH
            && length == nameLength + 4;
      }
      return false;
   }

   private static void ensureNoTrailingPacketData(DataInputStream data) throws IOException {
      if(data.available() != 0) {
         throw new IOException("Unexpected trailing packet data");
      }
   }

   private static synchronized void logPacketProcessingError(RuntimeException exception) {
      long now = System.currentTimeMillis();
      if(now - lastPacketErrorLogTime >= 5000L) {
         lastPacketErrorLogTime = now;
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
