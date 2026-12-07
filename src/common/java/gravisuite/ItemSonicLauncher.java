package gravisuite;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gravisuite.EntityPlasmaBall;
import gravisuite.Helpers;
import gravisuite.ItemRelocator;
import gravisuite.ServerProxy;
import java.util.HashSet;
import java.util.List;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemTool;
import net.minecraft.item.Item.ToolMaterial;
import net.minecraft.world.World;

public class ItemSonicLauncher extends ItemTool {
   protected ItemSonicLauncher(ToolMaterial toolMaterial) {
      super(0.0F, toolMaterial, new HashSet());
      this.setMaxDamage(27);
   }

   public ItemStack onItemRightClick(ItemStack itemStack, World world, EntityPlayer player) {
      ItemRelocator.TeleportPoint tpPoint = null;
      boolean relocatorFound = false;

      for(int i = 0; i < player.inventory.mainInventory.length; ++i) {
         ItemStack inventoryStack = player.inventory.mainInventory[i];
         if(inventoryStack != null && inventoryStack.getItem() instanceof ItemRelocator) {
            relocatorFound = true;
            tpPoint = ItemRelocator.getTeleportPointByName(inventoryStack, "Main");
            if(tpPoint == null) {
               tpPoint = ItemRelocator.getDefaultPoint(inventoryStack);
            }
            if(tpPoint != null) {
               break;
            }
         }
      }

      if(!relocatorFound) {
         ServerProxy.sendPlayerMessage(player, "message.sonicLauncher.text.noRelocator");
      } else if(tpPoint == null) {
         ServerProxy.sendPlayerMessage(player, "message.relocator.text.noPoint");
      } else {
         if(!world.isRemote) {
            EntityPlasmaBall plasmaBall = new EntityPlasmaBall(world, player, tpPoint, (byte)0);
            world.spawnEntityInWorld(plasmaBall);
         }

         player.swingItem();
      }

      return itemStack;
   }

   @SideOnly(Side.CLIENT)
   public void addInformation(ItemStack itemStack, EntityPlayer player, List tooltip, boolean advanced) {
      super.addInformation(itemStack, player, tooltip, advanced);
      tooltip.add(Helpers.formatMessage("item.sonicLauncher.tooltip"));
   }

   @SideOnly(Side.CLIENT)
   public void registerIcons(IIconRegister par1IconRegister) {
      super.itemIcon = par1IconRegister.registerIcon("gravisuite:plazma_launcher");
   }

   @SideOnly(Side.CLIENT)
   public EnumRarity getRarity(ItemStack var1) {
      return EnumRarity.epic;
   }
}
