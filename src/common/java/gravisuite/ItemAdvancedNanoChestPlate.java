package gravisuite;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gravisuite.GraviSuite;
import gravisuite.ItemAdvancedJetPack;
import gravisuite.audio.AudioSource;
import ic2.api.item.ElectricItem;
import ic2.api.item.IC2Items;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemArmor.ArmorMaterial;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraftforge.common.ISpecialArmor.ArmorProperties;

public class ItemAdvancedNanoChestPlate extends ItemAdvancedJetPack {
   public static int maxCharge;
   private int transferLimit;
   private int tier;
   public static int energyPerTick;
   public static int boostMultiplier;
   private static final int EXTINGUISH_CHECK_INTERVAL = 20;
   private static final int ENERGY_FOR_EXTINGUISH = 50000;
   @Deprecated
   @SideOnly(Side.CLIENT)
   public AudioSource audioSource;

   public ItemAdvancedNanoChestPlate(ArmorMaterial armorMaterial, int par3, int par4) {
      super(armorMaterial, par3, par4);
      this.setCreativeTab(GraviSuite.ic2Tab);
      this.setMaxDamage(27);
   }

   public ArmorProperties getProperties(EntityLivingBase player, ItemStack armor, DamageSource source, double damage, int slot) {
      double absorptionRatio = this.getBaseAbsorptionRatio() * this.getDamageAbsorptionRatio();
      int energyPerDamage = this.getEnergyPerDamage();
      int damageLimit = (int)(energyPerDamage > 0?25.0D * ElectricItem.manager.getCharge(armor) / (double)energyPerDamage:0.0D);
      return new ArmorProperties(0, absorptionRatio, damageLimit);
   }

   public int getArmorDisplay(EntityPlayer var1, ItemStack var2, int var3) {
      return ElectricItem.manager.discharge(var2, 2.147483647E9D, Integer.MAX_VALUE, true, false, true) >= (double)this.getEnergyPerDamage()?(int)Math.round(20.0D * this.getBaseAbsorptionRatio() * this.getDamageAbsorptionRatio()):0;
   }

   public void onArmorTick(World worldObj, EntityPlayer player, ItemStack itemStack) {
      super.onArmorTick(worldObj, player, itemStack);
      if(!worldObj.isRemote && worldObj.getTotalWorldTime() % (long)EXTINGUISH_CHECK_INTERVAL == 0L && player.isBurning() && ElectricItem.manager.canUse(itemStack, (double)ENERGY_FOR_EXTINGUISH)) {
         ItemStack waterCell = IC2Items.getItem("waterCell");
         ItemStack emptyCell = IC2Items.getItem("cell");
         if(waterCell == null || emptyCell == null) {
            return;
         }

         for(int i = 0; i < player.inventory.mainInventory.length; ++i) {
            ItemStack mainItem = player.inventory.mainInventory[i];
            if(mainItem != null && mainItem.isItemEqual(waterCell)) {
               if(mainItem.stackSize > 1) {
                  --mainItem.stackSize;
                  ItemStack emptyCellStack = emptyCell.copy();
                  if(!player.inventory.addItemStackToInventory(emptyCellStack)) {
                     player.dropPlayerItemWithRandomChoice(emptyCellStack, false);
                  }
               } else {
                  player.inventory.mainInventory[i] = emptyCell.copy();
               }

               use(itemStack, ENERGY_FOR_EXTINGUISH);
               player.extinguish();
               break;
            }
         }
      }

   }

   public int getEnergyPerDamage() {
      return 800;
   }

   public double getDamageAbsorptionRatio() {
      return 0.9D;
   }

   private double getBaseAbsorptionRatio() {
      return 0.4D;
   }

   @SideOnly(Side.CLIENT)
   public void registerIcons(IIconRegister par1IconRegister) {
      super.itemIcon = par1IconRegister.registerIcon("gravisuite:itemAdvancedNanoChestPlate");
   }

   @SideOnly(Side.CLIENT)
   public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
      return "gravisuite:textures/armor/armor_advNanoChestPlate.png";
   }
}
