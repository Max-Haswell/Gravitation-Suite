package gravisuite.network;

import gravisuite.GraviSuite;
import gravisuite.ItemRelocator;
import gravisuite.network.IPacket;
import gravisuite.network.PacketHandler;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

public class PacketManagePoints extends IPacket {
   private int x;
   private int y;
   private int z;
   private int dimID;
   private int eventID;
   public String pointName;
   public int packetID = 2;
   public byte action;
   public static final byte REMOVE_ACTION = 0;
   public static final byte ADD_ACTION = 1;
   public static final byte TELEPORT_ACTION = 2;
   public static final byte SELECT_DEFAULT = 3;
   public static final int MAX_POINT_NAME_LENGTH = 20;
   static final int MAX_POINT_NAME_BYTE_LENGTH = MAX_POINT_NAME_LENGTH * 3;

   public void readData(DataInputStream data) throws IOException {
      this.action = data.readByte();
      if(this.action < REMOVE_ACTION || this.action > SELECT_DEFAULT) {
         throw new IOException("Invalid relocator point action");
      }

      int encodedLength = data.readUnsignedShort();
      if(encodedLength > MAX_POINT_NAME_BYTE_LENGTH) {
         throw new IOException("Relocator point name is too long");
      }

      byte[] encodedName = new byte[encodedLength + 2];
      encodedName[0] = (byte)(encodedLength >>> 8);
      encodedName[1] = (byte)encodedLength;
      data.readFully(encodedName, 2, encodedLength);
      DataInputStream nameData = new DataInputStream(new ByteArrayInputStream(encodedName));
      this.pointName = nameData.readUTF();
      if(this.pointName.length() > MAX_POINT_NAME_LENGTH) {
         throw new IOException("Relocator point name is too long");
      }
   }

   public void writeData(DataOutputStream data) throws IOException {
   }

   public static void issue(EntityPlayer player, String ptName, byte action) {
      if(player == null || ptName == null || ptName.length() > MAX_POINT_NAME_LENGTH || ptName.trim().length() == 0 || action < REMOVE_ACTION || action > SELECT_DEFAULT) {
         return;
      }

      try {
         ByteArrayOutputStream buffer = new ByteArrayOutputStream();
         DataOutputStream os = new DataOutputStream(buffer);
         os.writeByte(2);
         os.writeByte(action);
         os.writeUTF(ptName);
         os.close();
         PacketHandler.sendPacket(buffer.toByteArray());
      } catch (IOException var5) {
         throw new RuntimeException(var5);
      }
   }

   public int getPacketID() {
      return this.packetID;
   }

   public void managePoint(EntityPlayer player, String ptName, byte action) {
      if(player == null || ptName == null || ptName.length() > MAX_POINT_NAME_LENGTH || ptName.trim().length() == 0) {
         return;
      }

      if(action < REMOVE_ACTION || action > SELECT_DEFAULT) {
         return;
      }

      ItemStack currentItem = player.getCurrentEquippedItem();
      if(currentItem == null || currentItem.getItem() != GraviSuite.relocator) {
         return;
      }

      ItemRelocator relocator = (ItemRelocator)currentItem.getItem();
      switch(action) {
      case ADD_ACTION:
         ItemRelocator.TeleportPoint newPoint = new ItemRelocator.TeleportPoint();
         newPoint.dimID = player.worldObj.provider.dimensionId;
         newPoint.pointName = ptName.trim();
         newPoint.x = player.posX;
         newPoint.y = player.posY;
         newPoint.z = player.posZ;
         newPoint.pitch = (double)player.rotationPitch;
         newPoint.yaw = (double)player.rotationYaw;
         ItemRelocator.addNewTeleportPoint(player, currentItem, newPoint);
         break;
      case REMOVE_ACTION:
         ItemRelocator.removeTeleportPoint(currentItem, ptName);
         break;
      case TELEPORT_ACTION:
         relocator.teleportPlayer(player, currentItem, ptName);
         break;
      case SELECT_DEFAULT:
         ItemRelocator.setDefaultPoint(player, currentItem, ptName);
         break;
      default:
         return;
      }
   }

   public void execute(EntityPlayer player) {
      if(player != null) {
         ;
      }

   }
}
