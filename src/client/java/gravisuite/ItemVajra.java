package gravisuite;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gravisuite.GraviSuite;
import gravisuite.Helpers;
import gravisuite.ItemGraviTool;
import gravisuite.ServerProxy;
import gravisuite.keyboard.Keyboard;
import ic2.api.item.ElectricItem;
import ic2.api.item.IElectricItem;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemTool;
import net.minecraft.item.Item.ToolMaterial;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;

public class ItemVajra extends ItemTool implements IElectricItem {
   private int maxCharge;
   private int tier;
   private float effPower;
   private int energyPerOperation;
   private int transferLimit;
   private int toolMode;

   protected ItemVajra(ToolMaterial toolMaterial) {
      super(0.0F, toolMaterial, new HashSet());
      this.setMaxDamage(27);
      this.maxCharge = 3000000;
      this.tier = 2;
      this.transferLimit = '\uea60';
      this.effPower = 20000.0F;
      super.efficiencyOnProperMaterial = this.effPower;
      this.energyPerOperation = 3333;
      this.setCreativeTab(GraviSuite.ic2Tab);
      this.toolMode = 0;
   }

   public static Integer readToolMode(ItemStack itemstack) {
      NBTTagCompound nbttagcompound = GraviSuite.getOrCreateNbtData(itemstack);
      Integer toolMode = Integer.valueOf(nbttagcompound.getInteger("toolMode"));
      if(toolMode.intValue() < 0 || toolMode.intValue() > 1) {
         toolMode = Integer.valueOf(0);
      }

      return toolMode;
   }

   public void saveToolMode(ItemStack itemstack, Integer toolMode) {
      NBTTagCompound nbttagcompound = GraviSuite.getOrCreateNbtData(itemstack);
      nbttagcompound.setInteger("toolMode", toolMode.intValue());
   }

   public ItemStack onItemRightClick(ItemStack itemStack, World world, EntityPlayer player) {
      if(Keyboard.isModeKeyDown(player)) {
         if(!GraviSuite.disableVajraAccurate) {
            Integer toolMode = readToolMode(itemStack);
            toolMode = Integer.valueOf(toolMode.intValue() + 1);
            if(toolMode.intValue() > 1) {
               toolMode = Integer.valueOf(0);
            }

            this.saveToolMode(itemStack, toolMode);
            if(toolMode.intValue() == 0) {
               ServerProxy.sendPlayerMessage(player, EnumChatFormatting.GOLD + Helpers.formatMessage("message.vajra.silkTouchMode") + ": " + EnumChatFormatting.RED + Helpers.formatMessage("message.text.disabled"));
            }

            if(toolMode.intValue() == 1) {
               ServerProxy.sendPlayerMessage(player, EnumChatFormatting.GOLD + Helpers.formatMessage("message.vajra.silkTouchMode") + ": " + EnumChatFormatting.GREEN + Helpers.formatMessage("message.text.enabled"));
            }
         } else {
            ServerProxy.sendPlayerMessage(player, EnumChatFormatting.RED + Helpers.formatMessage("message.vajra.silkTouchDisabled"));
         }
      }

      return itemStack;
   }

   public boolean onItemUse(ItemStack itemstack, EntityPlayer entityplayer, World world, int i, int j, int k, int side, float a, float b, float c) {
      Integer toolMode = readToolMode(itemstack);
      if(!GraviSuite.disableVajraAccurate && toolMode.intValue() == 1) {
         try {
            int metaData = world.getBlockMetadata(i, j, k);
            Block block = world.getBlock(i, j, k);
            if(block != Blocks.bedrock && block != Blocks.mob_spawner && block.canHarvestBlock(entityplayer, metaData) && (entityplayer.capabilities.isCreativeMode || block.getItemDropped(metaData, world.rand, 1) != null)) {
               if(!entityplayer.capabilities.isCreativeMode && !ElectricItem.manager.canUse(itemstack, (double)this.energyPerOperation)) {
                  boolean var25 = false;
                  return var25;
               }

               if(GraviSuite.isSimulating()) {
                  Boolean dropFlag = Boolean.valueOf(false);
                  if(block.canSilkHarvest(world, entityplayer, i, j, k, metaData)) {
                     block.onBlockHarvested(world, i, j, k, metaData, entityplayer);
                     if(block.removedByPlayer(world, entityplayer, i, j, k, true)) {
                        block.onBlockDestroyedByPlayer(world, i, j, k, metaData);
                        ArrayList<ItemStack> items = new ArrayList();
                        ItemStack stack = this.createStackedBlock(block, metaData);
                        if(stack != null) {
                           items.add(stack);
                        }

                        ForgeEventFactory.fireBlockHarvesting(items, world, block, i, j, k, metaData, 0, 1.0F, true, entityplayer);

                        for(ItemStack is : items) {
                           ItemGraviTool.dropAsEntity(world, i, j, k, is);
                        }

                        dropFlag = Boolean.valueOf(true);
                     }
                  } else {
                     int count = block.quantityDropped(metaData, EnchantmentHelper.getEnchantmentLevel(Enchantment.fortune.effectId, itemstack), world.rand);
                     if(count > 0) {
                        int exp = block.getExpDrop(world, metaData, EnchantmentHelper.getEnchantmentLevel(Enchantment.fortune.effectId, itemstack));
                        float blockHardness = block.getBlockHardness(world, i, j, k);
                        block.onBlockHarvested(world, i, j, k, metaData, entityplayer);
                        if(block.removedByPlayer(world, entityplayer, i, j, k, true)) {
                           block.onBlockDestroyedByPlayer(world, i, j, k, metaData);
                           block.dropXpOnBlockBreak(world, i, j, k, exp);
                           block.harvestBlock(world, entityplayer, i, j, k, metaData);
                           if(blockHardness > 0.0F) {
                              this.onBlockDestroyed(itemstack, world, block, i, j, k, entityplayer);
                           }

                           dropFlag = Boolean.valueOf(true);
                        }
                     }
                  }

                  if(dropFlag.booleanValue()) {
                     world.func_147479_m(i, j, k);
                     world.playAuxSFX(2001, i, j, k, Block.getIdFromBlock(block) + (metaData << 12));
                     ElectricItem.manager.use(itemstack, (double)this.energyPerOperation, entityplayer);
                  }
               }

               boolean var24 = true;
               return var24;
            }
         } catch (Exception var22) {
            GraviSuite.addLog("Vajra: Error in destroy function (" + var22.getLocalizedMessage() + ")");
         } finally {
            ;
         }
      }

      return false;
   }

   protected ItemStack createStackedBlock(Block block, int meta) {
      int j = 0;
      Item item = Item.getItemFromBlock(block);
      if(item == null) {
         return null;
      }
      if(item.getHasSubtypes()) {
         j = meta;
      }

      return new ItemStack(item, 1, j);
   }

   public boolean canProvideEnergy(ItemStack itemStack) {
      return false;
   }

   public double getMaxCharge(ItemStack itemStack) {
      return (double)this.maxCharge;
   }

   public int getTier(ItemStack itemStack) {
      return this.tier;
   }

   public double getTransferLimit(ItemStack itemStack) {
      return (double)this.transferLimit;
   }

   public boolean canHarvestBlock(Block block, ItemStack stack) {
      return block != Blocks.bedrock;
   }

   public int getHarvestLevel(ItemStack stack, String toolClass) {
      return super.toolMaterial.getHarvestLevel();
   }

   public float getDigSpeed(ItemStack tool, Block block, int meta) {
      return !ElectricItem.manager.canUse(tool, (double)this.energyPerOperation)?1.0F:(this.canHarvestBlock(block, tool)?super.efficiencyOnProperMaterial:1.0F);
   }

   public boolean hitEntity(ItemStack itemstack, EntityLivingBase entityliving, EntityLivingBase attacker) {
      DamageSource damageSource = attacker instanceof EntityPlayer ? DamageSource.causePlayerDamage((EntityPlayer)attacker) : DamageSource.causeMobDamage(attacker);
      if(ElectricItem.manager.use(itemstack, (double)(this.energyPerOperation * 2), attacker)) {
         entityliving.attackEntityFrom(damageSource, 25.0F);
      } else {
         entityliving.attackEntityFrom(damageSource, 1.0F);
      }

      return false;
   }

   @SideOnly(Side.CLIENT)
   public void registerIcons(IIconRegister iconRegister) {
      super.itemIcon = iconRegister.registerIcon("gravisuite:itemVajra");
   }

   public float getStrVsBlock(ItemStack itemstack, Block par2Block) {
      return ElectricItem.manager.canUse(itemstack, (double)this.energyPerOperation)?this.effPower:0.5F;
   }

   public boolean onBlockDestroyed(ItemStack itemstack, World world, Block block, int xPos, int yPos, int zPos, EntityLivingBase entityliving) {
      if((double)block.getBlockHardness(world, xPos, yPos, zPos) != 0.0D) {
         if(entityliving != null) {
            ElectricItem.manager.use(itemstack, (double)this.energyPerOperation, entityliving);
         } else {
            ElectricItem.manager.discharge(itemstack, (double)this.energyPerOperation, this.tier, true, false, false);
         }
      }

      return true;
   }

   public boolean isRepairable() {
      return false;
   }

   public int getItemEnchantability() {
      return 0;
   }

   @SideOnly(Side.CLIENT)
   public EnumRarity getRarity(ItemStack var1) {
      return EnumRarity.epic;
   }

   @SideOnly(Side.CLIENT)
   public void addInformation(ItemStack par1ItemStack, EntityPlayer par2EntityPlayer, List par3List, boolean par4) {
      super.addInformation(par1ItemStack, par2EntityPlayer, par3List, par4);
      Integer toolMode = readToolMode(par1ItemStack);
      if(toolMode.intValue() == 0) {
         par3List.add(EnumChatFormatting.GOLD + Helpers.formatMessage("message.vajra.silkTouchMode") + ": " + EnumChatFormatting.RED + Helpers.formatMessage("message.text.disabled"));
      }

      if(toolMode.intValue() == 1) {
         par3List.add(EnumChatFormatting.GOLD + Helpers.formatMessage("message.vajra.silkTouchMode") + ": " + EnumChatFormatting.GREEN + Helpers.formatMessage("message.text.enabled"));
      }

   }

   @SideOnly(Side.CLIENT)
   public void getSubItems(Item item, CreativeTabs var2, List var3) {
      ItemStack var4 = new ItemStack(this, 1);
      ElectricItem.manager.charge(var4, 2.147483647E9D, Integer.MAX_VALUE, true, false);
      var3.add(var4);
      var3.add(new ItemStack(this, 1, this.getMaxDamage()));
   }

   public Item getChargedItem(ItemStack itemStack) {
      return this;
   }

   public Item getEmptyItem(ItemStack itemStack) {
      return this;
   }
}
