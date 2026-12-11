package gravisuite;

import buildcraft.api.tools.IToolWrench;
import com.eloraam.redpower.core.IRotatable;
import cpw.mods.fml.common.eventhandler.Event.Result;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gravisuite.GraviSuite;
import gravisuite.Helpers;
import gravisuite.ServerProxy;
import gravisuite.audio.AudioManagerClient;
import gravisuite.audio.PositionSpec;
import gravisuite.keyboard.Keyboard;
import gravisuite.keyboard.KeyboardClient;
import gravisuite.redpower.coreLib;
import ic2.api.item.ElectricItem;
import ic2.api.item.IC2Items;
import ic2.api.item.IElectricItem;
import ic2.api.tile.IWrenchable;
import ic2.core.block.machine.tileentity.TileEntityTerra;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockLever;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemTool;
import net.minecraft.item.Item.ToolMaterial;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.player.UseHoeEvent;

public class ItemGraviTool extends ItemTool implements IElectricItem, IToolWrench {
   private int maxCharge;
   private int tier;
   private float effPower;
   private boolean firstuse;
   private boolean lastUse;
   public Set mineableBlocks = new HashSet();
   public static int hoeTextureIndex = 0;
   public static int treeTapTextureIndex = 1;
   public static int wrenchTextureIndex = 2;
   public static int screwDriverTextureIndex = 3;
   private int energyPerHoe;
   private int energyPerTreeTap;
   private int energyPerSwitchSide;
   private int energyPerWrenchStandartOperation;
   private int energyPerWrenchFineOperation;
   private int privateToolMode;
   private int transferLimit;
   public static List<IIcon> itemsIconsList;
   public static List<String> textureList;
   public static IIcon[] iconsList = new IIcon[4];
   private final Set<Class<? extends Block>> shiftRotations = new HashSet();

   protected ItemGraviTool(ToolMaterial toolMaterial) {
      super(0.0F, toolMaterial, new HashSet());
      this.setMaxDamage(27);
      this.maxCharge = 300000;
      this.tier = 2;
      super.efficiencyOnProperMaterial = 16.0F;
      this.energyPerHoe = 50;
      this.energyPerTreeTap = 50;
      this.transferLimit = 10000;
      this.energyPerSwitchSide = 50;
      this.energyPerWrenchStandartOperation = 500;
      this.energyPerWrenchFineOperation = 10000;
      this.firstuse = true;
      this.setCreativeTab(GraviSuite.ic2Tab);
      itemsIconsList = new ArrayList();
      textureList = new ArrayList();
      this.addTexturesPath();
      this.shiftRotations.add(BlockLever.class);
      this.shiftRotations.add(BlockButton.class);
      this.shiftRotations.add(BlockChest.class);
   }

   public void addTexturesPath() {
      textureList.add("textures/items/itemGraviToolHoe.png");
      textureList.add("textures/items/itemGraviToolTreeTap.png");
      textureList.add("textures/items/itemGraviToolWrench.png");
      textureList.add("textures/items/itemGraviToolScrewdriver.png");
   }

   public boolean canDischarge(ItemStack var1, int var2) {
      return ElectricItem.manager.discharge(var1, (double)var2, Integer.MAX_VALUE, true, false, true) == (double)var2;
   }

   public void init() {
      this.mineableBlocks.add(Blocks.dirt);
      this.mineableBlocks.add(Blocks.grass);
      this.mineableBlocks.add(Blocks.mycelium);
   }

   public void dischargeItem(ItemStack itemstack, EntityPlayer player, int value) {
      ElectricItem.manager.use(itemstack, (double)value, player);
   }

   public static void setToolName(ItemStack itemStack) {
      Integer toolMode = readToolMode(itemStack);
      if(toolMode.intValue() == 1) {
         itemStack.setStackDisplayName(Helpers.formatMessage("item.graviTool.name") + " (" + Helpers.formatMessage("graviTool.snap.Hoe") + ")");
      }

      if(toolMode.intValue() == 2) {
         itemStack.setStackDisplayName(Helpers.formatMessage("item.graviTool.name") + " (" + Helpers.formatMessage("graviTool.snap.TreeTap") + ")");
      }

      if(toolMode.intValue() == 3) {
         itemStack.setStackDisplayName(Helpers.formatMessage("item.graviTool.name") + " (" + Helpers.formatMessage("graviTool.snap.Wrench") + ")");
      }

      if(toolMode.intValue() == 4) {
         itemStack.setStackDisplayName(Helpers.formatMessage("item.graviTool.name") + " (" + Helpers.formatMessage("graviTool.snap.Screwdriver") + ")");
      }

   }

   private boolean isShiftRotation(Class<? extends Block> cls) {
      for(Class<? extends Block> shift : this.shiftRotations) {
         if(shift.isAssignableFrom(cls)) {
            return true;
         }
      }

      return false;
   }

   public ItemStack onItemRightClick(ItemStack itemStack, World world, EntityPlayer player) {
      if(GraviSuite.isSimulating() && Keyboard.isModeKeyDown(player)) {
         Integer toolMode = readToolMode(itemStack);
         toolMode = Integer.valueOf(toolMode.intValue() + 1);
         if(toolMode.intValue() > 4) {
            toolMode = Integer.valueOf(1);
         }

         saveToolMode(itemStack, toolMode);
         setToolName(itemStack);
         if(toolMode.intValue() == 1) {
            ServerProxy.sendPlayerMessage(player, "§2" + Helpers.formatMessage("graviTool.snap.Hoe") + " " + "§a" + Helpers.formatMessage("message.text.activated"));
         } else if(toolMode.intValue() == 2) {
            ServerProxy.sendPlayerMessage(player, "§6" + Helpers.formatMessage("graviTool.snap.TreeTap") + " " + "§a" + Helpers.formatMessage("message.text.activated"));
         } else if(toolMode.intValue() == 3) {
            ServerProxy.sendPlayerMessage(player, "§b" + Helpers.formatMessage("graviTool.snap.Wrench") + " " + "§a" + Helpers.formatMessage("message.text.activated"));
         } else if(toolMode.intValue() == 4) {
            ServerProxy.sendPlayerMessage(player, "§d" + Helpers.formatMessage("graviTool.snap.Screwdriver") + " " + "§a" + Helpers.formatMessage("message.text.activated"));
         }
      }

      if(!GraviSuite.isSimulating() && KeyboardClient.isModeKeyPress(player)) {
         AudioManagerClient.playSound(player, PositionSpec.Hand, "toolChange");
      }

      return itemStack;
   }

   public boolean onItemUseFirst(ItemStack itemstack, EntityPlayer entityplayer, World world, int i, int j, int k, int side, float a, float b, float c) {
      setToolName(itemstack);
      Integer toolMode = readToolMode(itemstack);
      if(toolMode.intValue() == 3) {
         this.lastUse = this.onWrenchUse(itemstack, entityplayer, world, i, j, k, side, a, b, c);
         return this.lastUse;
      } else if(toolMode.intValue() == 4) {
         this.lastUse = this.onScrewdriverUse(itemstack, entityplayer, world, i, j, k, side, a, b, c);
         return this.lastUse;
      } else {
         return false;
      }
   }

   public boolean onItemUse(ItemStack itemstack, EntityPlayer entityplayer, World world, int i, int j, int k, int side, float a, float b, float c) {
      Integer toolMode = readToolMode(itemstack);
      if(toolMode.intValue() == 1) {
         return this.onHoeUse(itemstack, entityplayer, world, i, j, k, side, a, b, c);
      } else if(toolMode.intValue() == 2) {
         return this.onTreeTapUse(itemstack, entityplayer, world, i, j, k, side, a, b, c);
      } else {
         if(toolMode.intValue() == 3 && toolMode.intValue() == 4) {
            ;
         }

         return false;
      }
   }

   public boolean onHoeUse(ItemStack itemstack, EntityPlayer entityplayer, World world, int i, int j, int k, int side, float a, float b, float c) {
      if(!entityplayer.canPlayerEdit(i, j, k, side, itemstack)) {
         return false;
      } else if(!this.canDischarge(itemstack, this.energyPerHoe)) {
         ServerProxy.sendPlayerMessage(entityplayer, Helpers.formatMessage("message.text.noenergy"));
         return false;
      } else {
         UseHoeEvent event = new UseHoeEvent(entityplayer, itemstack, world, i, j, k);
         if(MinecraftForge.EVENT_BUS.post(event)) {
            return false;
         } else if(event.getResult() == Result.ALLOW) {
            this.dischargeItem(itemstack, entityplayer, this.energyPerHoe);
            return true;
         } else {
            Block block = world.getBlock(i, j, k);
            if(side != 0 && world.getBlock(i, j + 1, k).isAir(world, i, j + 1, k) && (block == Blocks.grass || block == Blocks.dirt)) {
               Block block1 = Blocks.farmland;
               world.playSoundEffect((double)((float)i + 0.5F), (double)((float)j + 0.5F), (double)((float)k + 0.5F), block1.stepSound.getStepResourcePath(), (block1.stepSound.getVolume() + 1.0F) / 2.0F, block1.stepSound.getPitch() * 0.8F);
               if(!GraviSuite.isSimulating()) {
                  return true;
               } else {
                  this.dischargeItem(itemstack, entityplayer, this.energyPerHoe);
                  world.setBlock(i, j, k, block1);
                  return true;
               }
            } else {
               return false;
            }
         }
      }
   }

   public boolean onTreeTapUse(ItemStack itemstack, EntityPlayer entityplayer, World world, int i, int j, int k, int side, float a, float b, float c) {
      Block block = world.getBlock(i, j, k);
      if(Helpers.equals(block, IC2Items.getItem("blockBarrel"))) {
         try {
            TileEntity barrel = world.getTileEntity(i, j, k);
            if(barrel == null) {
               return false;
            }
            Method barrelTreeTap = barrel.getClass().getMethod("useTreetapOn", new Class[]{EntityPlayer.class, Integer.TYPE});
            return ((Boolean)barrelTreeTap.invoke(barrel, new Object[]{entityplayer, Integer.valueOf(side)})).booleanValue();
         } catch (Exception exception) {
            Throwable cause = exception instanceof InvocationTargetException ? exception.getCause() : exception;
            GraviSuite.addLog("GraviTool IC2 barrel treetap call failed: " + cause);
            return false;
         }
      }

      if(Helpers.equals(block, IC2Items.getItem("rubberWood"))) {
         this.attemptExtract(itemstack, entityplayer, world, i, j, k, side, (List<ItemStack>)null);
         return true;
      } else {
         return false;
      }
   }

   public boolean onWrenchUse(ItemStack itemstack, EntityPlayer entityPlayer, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ) {
      if(!this.canDischarge(itemstack, this.energyPerSwitchSide)) {
         return false;
      } else {
         Block block = world.getBlock(x, y, z);
         int metaData = world.getBlockMetadata(x, y, z);
         TileEntity tileEntity = world.getTileEntity(x, y, z);

         if(tileEntity instanceof IWrenchable && tileEntity instanceof TileEntityTerra && ((TileEntityTerra)tileEntity).ejectBlueprint()) {
            if(GraviSuite.isSimulating()) {
               this.dischargeItem(itemstack, entityPlayer, this.energyPerSwitchSide);
            }

            if(!GraviSuite.isSimulating()) {
               AudioManagerClient.playSound(entityPlayer, PositionSpec.Hand, "wrench");
            }

            return GraviSuite.isSimulating();
         }

         if(tileEntity instanceof IWrenchable) {
            IWrenchable wrenchable = (IWrenchable)tileEntity;
            if(Keyboard.isAltKeyDown(entityPlayer)) {
               if(entityPlayer.isSneaking()) {
                  side = (wrenchable.getFacing() + 5) % 6;
               } else {
                  side = (wrenchable.getFacing() + 1) % 6;
               }
            } else if(entityPlayer.isSneaking()) {
               side += side % 2 * -2 + 1;
            }

            if(wrenchable.wrenchCanSetFacing(entityPlayer, side)) {
               if(GraviSuite.isSimulating()) {
                  wrenchable.setFacing((short)side);
                  this.dischargeItem(itemstack, entityPlayer, this.energyPerSwitchSide);
               }

               if(!GraviSuite.isSimulating()) {
                  AudioManagerClient.playSound(entityPlayer, PositionSpec.Hand, "wrench");
               }

               return GraviSuite.isSimulating();
            }

            if(this.canDischarge(itemstack, this.energyPerWrenchStandartOperation) && wrenchable.wrenchCanRemove(entityPlayer)) {
               if(GraviSuite.isSimulating()) {
                  if(GraviSuite.logWrench) {
                     String blockName = tileEntity.getClass().getName().replace("TileEntity", "");
                     MinecraftServer.getServer();
                  }

                  boolean dropOriginalBlock = false;
                  if(wrenchable.getWrenchDropRate() < 1.0F && this.overrideWrenchSuccessRate(itemstack)) {
                     if(!this.canDischarge(itemstack, this.energyPerWrenchFineOperation)) {
                        ServerProxy.sendPlayerMessage(entityPlayer, Helpers.formatMessage("message.text.noenergy"));
                        return true;
                     }

                     dropOriginalBlock = true;
                     this.dischargeItem(itemstack, entityPlayer, this.energyPerWrenchFineOperation);
                  } else {
                     dropOriginalBlock = world.rand.nextFloat() <= wrenchable.getWrenchDropRate();
                     this.dischargeItem(itemstack, entityPlayer, this.energyPerWrenchStandartOperation);
                  }

                  ArrayList<ItemStack> drops = block.getDrops(world, x, y, z, metaData, 0);
                  if(dropOriginalBlock) {
                     if(drops.isEmpty()) {
                        drops.add(wrenchable.getWrenchDrop(entityPlayer));
                     } else {
                        drops.set(0, wrenchable.getWrenchDrop(entityPlayer));
                     }
                  }

                  for(ItemStack itemStack : drops) {
                     dropAsEntity(world, x, y, z, itemStack);
                  }

                  world.setBlockToAir(x, y, z);
               }

               if(!GraviSuite.isSimulating()) {
                  AudioManagerClient.playSound(entityPlayer, PositionSpec.Hand, "wrench");
               }
            }
         }

         if(entityPlayer.isSneaking() != this.isShiftRotation(block.getClass())) {
            return false;
         } else {
            if(this.canDischarge(itemstack, this.energyPerWrenchStandartOperation)) {
               if(block.rotateBlock(world, x, y, z, ForgeDirection.getOrientation(side))) {
                  if(GraviSuite.isSimulating()) {
                     entityPlayer.swingItem();
                     this.dischargeItem(itemstack, entityPlayer, this.energyPerWrenchStandartOperation);
                  } else {
                     AudioManagerClient.playSound(entityPlayer, PositionSpec.Hand, "wrench");
                  }

                  return true;
               }
            } else {
               ServerProxy.sendPlayerMessage(entityPlayer, Helpers.formatMessage("message.text.noenergy"));
            }

            return false;
         }
      }
   }

   public boolean overrideWrenchSuccessRate(ItemStack var1) {
      return true;
   }

   public static void dropAsEntity(World var0, int var1, int var2, int var3, ItemStack var4) {
      if(var4 != null) {
         double var5 = 0.7D;
         double var7 = (double)var0.rand.nextFloat() * var5 + (1.0D - var5) * 0.5D;
         double var9 = (double)var0.rand.nextFloat() * var5 + (1.0D - var5) * 0.5D;
         double var11 = (double)var0.rand.nextFloat() * var5 + (1.0D - var5) * 0.5D;
         EntityItem var13 = new EntityItem(var0, (double)var1 + var7, (double)var2 + var9, (double)var3 + var11, var4.copy());
         var13.delayBeforeCanPickup = 10;
         var0.spawnEntityInWorld(var13);
      }

   }

   public void ejectHarz(World world, int x, int y, int z, int side, int quantity) {
      double ejectX = (double)x + 0.5D;
      double ejectY = (double)y + 0.5D;
      double ejectZ = (double)z + 0.5D;
      if(side == 2) {
         ejectZ -= 0.3D;
      } else if(side == 5) {
         ejectX += 0.3D;
      } else if(side == 3) {
         ejectZ += 0.3D;
      } else if(side == 4) {
         ejectX -= 0.3D;
      }

      for(int i = 0; i < quantity; ++i) {
         EntityItem entityitem = new EntityItem(world, ejectX, ejectY, ejectZ, IC2Items.getItem("resin").copy());
         entityitem.delayBeforeCanPickup = 10;
         world.spawnEntityInWorld(entityitem);
      }

   }

   public boolean attemptExtract(ItemStack treeTapItem, EntityPlayer entityplayer, World world, int x, int y, int z, int side, List<ItemStack> stacks) {
      int meta = world.getBlockMetadata(x, y, z);
      if(meta >= 2 && meta % 6 == side) {
         if(meta < 6) {
            if(!this.canDischarge(treeTapItem, this.energyPerTreeTap)) {
               ServerProxy.sendPlayerMessage(entityplayer, Helpers.formatMessage("message.text.noenergy"));
               return false;
            } else {
               if(GraviSuite.isSimulating()) {
                  world.setBlockMetadataWithNotify(x, y, z, meta + 6, 3);
                  if(stacks != null) {
                     stacks.add(copyWithSize(IC2Items.getItem("resin"), world.rand.nextInt(3) + 1));
                  } else {
                     this.ejectHarz(world, x, y, z, side, world.rand.nextInt(3) + 1);
                  }

                  Block woodBlock = getBlock(IC2Items.getItem("rubberWood"));
                  world.scheduleBlockUpdate(x, y, z, woodBlock, woodBlock.tickRate(world));
                  this.dischargeItem(treeTapItem, entityplayer, this.energyPerTreeTap);
               }

               if(!GraviSuite.isSimulating()) {
                  AudioManagerClient.playSound(entityplayer, PositionSpec.Hand, "Treetap");
               }

               return true;
            }
         } else {
            if(world.rand.nextInt(5) == 0 && GraviSuite.isSimulating()) {
               world.setBlockMetadataWithNotify(x, y, z, 1, 3);
            }

            if(world.rand.nextInt(5) == 0) {
               if(!this.canDischarge(treeTapItem, this.energyPerTreeTap)) {
                  ServerProxy.sendPlayerMessage(entityplayer, Helpers.formatMessage("message.text.noenergy"));
                  return false;
               } else {
                  if(GraviSuite.isSimulating()) {
                     if(stacks != null) {
                        stacks.add(copyWithSize(IC2Items.getItem("resin"), 1));
                     } else {
                        this.ejectHarz(world, x, y, z, side, 1);
                     }

                     this.dischargeItem(treeTapItem, entityplayer, this.energyPerTreeTap);
                  }

                  if(!GraviSuite.isSimulating()) {
                     ;
                  }

                  return true;
               }
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   public boolean onScrewdriverUse(ItemStack var1, EntityPlayer var2, World var3, int var4, int var5, int var6, int var7, float var8, float var9, float var10) {
      boolean var11 = false;
      if(var2 != null && var2.isSneaking()) {
         var11 = true;
      }

      Block block = var3.getBlock(var4, var5, var6);
      int var13 = var3.getBlockMetadata(var4, var5, var6);
      if(block != Blocks.unpowered_repeater && block != Blocks.powered_repeater) {
         if(block == Blocks.dispenser) {
            if(!this.canDischarge(var1, this.energyPerWrenchStandartOperation)) {
               if(GraviSuite.isSimulating()) {
                  ServerProxy.sendPlayerMessage(var2, Helpers.formatMessage("message.text.noenergy"));
               }

               return false;
            } else {
               var13 = var13 & 3 ^ var13 >> 2;
               var13 = var13 + 2;
               if(GraviSuite.isSimulating()) {
                  if(!var3.setBlockMetadataWithNotify(var4, var5, var6, var13, 7)) {
                     return false;
                  }
                  this.dischargeItem(var1, var2, this.energyPerWrenchStandartOperation);
               }

               return GraviSuite.isSimulating();
            }
         } else if(block != Blocks.piston && block != Blocks.sticky_piston) {
            TileEntity iRotatableTileEntity = var3.getTileEntity(var4, var5, var6);
            if(iRotatableTileEntity instanceof IRotatable) {
               if(!this.canDischarge(var1, this.energyPerWrenchStandartOperation)) {
                  if(GraviSuite.isSimulating()) {
                     ServerProxy.sendPlayerMessage(var2, Helpers.formatMessage("message.text.noenergy"));
                  }

                  return false;
               } else {
                  MovingObjectPosition var15 = coreLib.retraceBlock(var3, var2, var4, var5, var6);
                  if(var15 == null) {
                     return false;
                  } else {
                     int var16 = ((IRotatable)iRotatableTileEntity).getPartMaxRotation(var15.subHit, var11);
                     if(var16 == 0) {
                        return false;
                     } else {
                        int var17 = ((IRotatable)iRotatableTileEntity).getPartRotation(var15.subHit, var11);
                        ++var17;
                        if(var17 > var16) {
                           var17 = 0;
                        }

                        if(!GraviSuite.isSimulating()) {
                           AudioManagerClient.playSound(var2, PositionSpec.Hand, "wrench");
                        }

                        if(GraviSuite.isSimulating()) {
                           this.dischargeItem(var1, var2, this.energyPerWrenchStandartOperation);
                           ((IRotatable)iRotatableTileEntity).setPartRotation(var15.subHit, var11, var17);
                        }

                        return GraviSuite.isSimulating();
                     }
                  }
               }
            } else {
               return false;
            }
         } else {
            ++var13;
            if(!this.canDischarge(var1, this.energyPerWrenchStandartOperation)) {
               if(GraviSuite.isSimulating()) {
                  ServerProxy.sendPlayerMessage(var2, Helpers.formatMessage("message.text.noenergy"));
               }

               return false;
            } else {
               if(var13 > 5) {
                  var13 = 0;
               }

               if(!GraviSuite.isSimulating()) {
                  AudioManagerClient.playSound(var2, PositionSpec.Hand, "wrench");
               }

               if(GraviSuite.isSimulating()) {
                  if(!var3.setBlockMetadataWithNotify(var4, var5, var6, var13, 7)) {
                     return false;
                  }
                  this.dischargeItem(var1, var2, this.energyPerWrenchStandartOperation);
               }

               return GraviSuite.isSimulating();
            }
         }
      } else if(!this.canDischarge(var1, this.energyPerWrenchStandartOperation)) {
         if(GraviSuite.isSimulating()) {
            ServerProxy.sendPlayerMessage(var2, Helpers.formatMessage("message.text.noenergy"));
         }

         return false;
      } else {
         if(!GraviSuite.isSimulating()) {
            AudioManagerClient.playSound(var2, PositionSpec.Hand, "wrench");
         }

         if(GraviSuite.isSimulating()) {
            if(!var3.setBlockMetadataWithNotify(var4, var5, var6, var13 & 12 | var13 + 1 & 3, 7)) {
               return false;
            }
            this.dischargeItem(var1, var2, this.energyPerWrenchStandartOperation);
         }

         return GraviSuite.isSimulating();
      }
   }

   public static Block getBlock(ItemStack stack) {
      Item item = stack.getItem();
      return item instanceof ItemBlock?((ItemBlock)item).field_150939_a:null;
   }

   public static ItemStack copyWithSize(ItemStack itemStack, int newSize) {
      ItemStack ret = itemStack.copy();
      ret.stackSize = newSize;
      return ret;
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

   public boolean hitEntity(ItemStack itemstack, EntityLivingBase entityliving, EntityLivingBase attacker) {
      return false;
   }

   public boolean onBlockDestroyed(ItemStack itemstack, World world, Block block, int xPos, int yPos, int zPos, EntityLivingBase entityliving) {
      return true;
   }

   public void damage(ItemStack var1, int var2, EntityPlayer var3) {
      ElectricItem.manager.use(var1, (double)var2, var3);
   }

   public boolean isRepairable() {
      return false;
   }

   public int getItemEnchantability() {
      return 0;
   }

   @SideOnly(Side.CLIENT)
   public EnumRarity getRarity(ItemStack var1) {
      return EnumRarity.uncommon;
   }

   public static Integer readToolMode(ItemStack itemstack) {
      NBTTagCompound nbttagcompound = GraviSuite.getOrCreateNbtData(itemstack);
      Integer toolMode = Integer.valueOf(nbttagcompound.getInteger("toolMode"));
      if(toolMode.intValue() <= 0 || toolMode.intValue() > 4) {
         toolMode = Integer.valueOf(1);
      }

      return toolMode;
   }

   @SideOnly(Side.CLIENT)
   public static Integer readTextureIndex(ItemStack itemstack) {
      NBTTagCompound nbttagcompound = GraviSuite.getOrCreateNbtData(itemstack);
      Integer textureIndex = Integer.valueOf(nbttagcompound.getInteger("textureIndex"));
      if(textureIndex.intValue() < 0 || textureIndex.intValue() >= iconsList.length) {
         textureIndex = Integer.valueOf(hoeTextureIndex);
      }

      return textureIndex;
   }

   public static boolean saveToolMode(ItemStack itemstack, Integer toolMode) {
      NBTTagCompound nbttagcompound = GraviSuite.getOrCreateNbtData(itemstack);
      nbttagcompound.setInteger("toolMode", toolMode.intValue());
      if(toolMode.intValue() == 1) {
         nbttagcompound.setInteger("textureIndex", hoeTextureIndex);
      }

      if(toolMode.intValue() == 2) {
         nbttagcompound.setInteger("textureIndex", treeTapTextureIndex);
      }

      if(toolMode.intValue() == 3) {
         nbttagcompound.setInteger("textureIndex", wrenchTextureIndex);
      }

      if(toolMode.intValue() == 4) {
         nbttagcompound.setInteger("textureIndex", screwDriverTextureIndex);
      }

      return true;
   }

   @SideOnly(Side.CLIENT)
   public void getSubItems(Item item, CreativeTabs var2, List var3) {
      ItemStack var4 = new ItemStack(this, 1);
      ElectricItem.manager.charge(var4, 2.147483647E9D, Integer.MAX_VALUE, true, false);
      var3.add(var4);
      var3.add(new ItemStack(this, 1, this.getMaxDamage()));
   }

   public boolean canWrench(EntityPlayer player, int x, int y, int z) {
      ItemStack itemstack = player.inventory.getCurrentItem();
      Integer toolMode = readToolMode(itemstack);
      if(toolMode.intValue() == 3) {
         if(this.canDischarge(itemstack, this.energyPerWrenchStandartOperation)) {
            return true;
         } else {
            if(GraviSuite.isSimulating()) {
               ServerProxy.sendPlayerMessage(player, Helpers.formatMessage("message.text.noenergy"));
            }

            return false;
         }
      } else {
         return false;
      }
   }

   public void wrenchUsed(EntityPlayer player, int x, int y, int z) {
      if(GraviSuite.isSimulating()) {
         ItemStack itemstack = player.inventory.getCurrentItem();
         Integer toolMode = readToolMode(itemstack);
         this.dischargeItem(itemstack, player, this.energyPerWrenchStandartOperation);
      } else {
         AudioManagerClient.playSound(player, PositionSpec.Hand, "wrench");
      }

   }

   @SideOnly(Side.CLIENT)
   public void registerIcons(IIconRegister iconRegister) {
      iconsList[0] = iconRegister.registerIcon("gravisuite:itemGraviToolHoe");
      iconsList[1] = iconRegister.registerIcon("gravisuite:itemGraviToolTreeTap");
      iconsList[2] = iconRegister.registerIcon("gravisuite:itemGraviToolWrench");
      iconsList[3] = iconRegister.registerIcon("gravisuite:itemGraviToolScrewdriver");
      super.itemIcon = iconsList[0];
   }

   public boolean doesSneakBypassUse(World world, int x, int y, int z, EntityPlayer player) {
      return true;
   }

   @SideOnly(Side.CLIENT)
   public boolean requiresMultipleRenderPasses() {
      return true;
   }

   @SideOnly(Side.CLIENT)
   public IIcon getIcon(ItemStack itemStack, int pass) {
      Integer myIndex = readTextureIndex(itemStack);
      return iconsList[myIndex.intValue()];
   }

   public Item getChargedItem(ItemStack itemStack) {
      return this;
   }

   public Item getEmptyItem(ItemStack itemStack) {
      return this;
   }
}
