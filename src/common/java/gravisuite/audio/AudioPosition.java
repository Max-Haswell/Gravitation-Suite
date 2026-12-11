package gravisuite.audio;

import gravisuite.audio.PositionSpec;
import java.lang.ref.WeakReference;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

public class AudioPosition {
   private final WeakReference<World> worldRef;
   public final float x;
   public final float y;
   public final float z;

   public static AudioPosition getFrom(Object obj, PositionSpec positionSpec) {
      if(obj instanceof AudioPosition) {
         return (AudioPosition)obj;
      } else if(obj instanceof Entity) {
         Entity e = (Entity)obj;
         // Entity coordinates start at the feet; position each audio spec relative to the body.
         float x = (float)e.posX;
         float y = (float)e.posY + e.height * 0.5F;
         float z = (float)e.posZ;
         if(positionSpec == PositionSpec.Hand || positionSpec == PositionSpec.Backpack) {
            double yaw = Math.toRadians(e.rotationYaw);
            double sinYaw = Math.sin(yaw);
            double cosYaw = Math.cos(yaw);
            if(positionSpec == PositionSpec.Hand) {
               x += (float)(-sinYaw * 0.3D + cosYaw * 0.2D);
               y = (float)e.posY + e.height * 0.72F;
               z += (float)(cosYaw * 0.3D + sinYaw * 0.2D);
            } else {
               x += (float)(sinYaw * 0.25D);
               y = (float)e.posY + e.height * 0.75F;
               z -= (float)(cosYaw * 0.25D);
            }
         }
         return new AudioPosition(e.worldObj, x, y, z);
      } else if(obj instanceof TileEntity) {
         TileEntity te = (TileEntity)obj;
         return new AudioPosition(te.getWorldObj(), (float)te.xCoord + 0.5F, (float)te.yCoord + 0.5F, (float)te.zCoord + 0.5F);
      } else {
         return null;
      }
   }

   public AudioPosition(World world, float x1, float y1, float z1) {
      this.worldRef = new WeakReference(world);
      this.x = x1;
      this.y = y1;
      this.z = z1;
   }

   public World getWorld() {
      return (World)this.worldRef.get();
   }
}
