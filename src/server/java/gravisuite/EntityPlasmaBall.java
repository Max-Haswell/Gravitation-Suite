package gravisuite;

import com.gamerforea.eventhelper.fake.FakePlayerContainer;
import com.gamerforea.eventhelper.fake.FakePlayerContainerEntity;
import com.gamerforea.eventhelper.util.EventUtils;
import com.gamerforea.eventhelper.util.FastUtils;
import com.gamerforea.gravisuite.EventConfig;
import com.gamerforea.gravisuite.ModUtils;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.api.item.ElectricItem;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public class EntityPlasmaBall extends EntityThrowable
{
	private String ownerName = "";
	private double startX;
	private double startY;
	private double startZ;
	private double maxRange;
	private double speedPerTick;
	private double dischargeArmorValue;
	private byte actionType;
	private ItemRelocator.TeleportPoint targetTpPoint;
	public static final byte RELOCATOR_TELEPORT = 0;
	public static final byte RELOCATOR_PORTAL = 1;

	// TODO gamerforEA code start
	public final FakePlayerContainer fake = new FakePlayerContainerEntity(ModUtils.profile, this);
	// TODO gamerforEA code end

	public EntityPlasmaBall(World world, EntityLivingBase entityLiving, ItemRelocator.TeleportPoint tpPoint, byte entityType)
	{
		super(world, entityLiving);
		this.ownerName = entityLiving.getCommandSenderName();
		this.startX = this.posX;
		this.startY = this.posY;
		this.startZ = this.posZ;
		this.maxRange = 32.0D;
		this.speedPerTick = 1.33D;
		this.targetTpPoint = tpPoint;
		this.actionType = entityType;
		this.dischargeArmorValue = 500000.0D;
		this.dataWatcher.updateObject(30, Byte.valueOf(this.actionType));

		// TODO gamerforEA code start
		if (entityLiving instanceof EntityPlayer)
			this.fake.setRealPlayer((EntityPlayer) entityLiving);
		// TODO gamerforEA code end
	}

	public EntityPlasmaBall(World world)
	{
		super(world);
		this.maxRange = 32.0D;
		this.speedPerTick = 1.33D;
		this.dischargeArmorValue = 500000.0D;
	}

	@Override
	protected void entityInit()
	{
		super.entityInit();
		this.dataWatcher.addObject(30, Byte.valueOf(this.actionType));
		this.dataWatcher.setObjectWatched(30);
	}

	@Override
	protected float getGravityVelocity()
	{
		return 0.0F;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public float getShadowSize()
	{
		return 0.0F;
	}

	@Override
	public void onUpdate()
	{
		if (!this.worldObj.isRemote && this.targetTpPoint == null)
		{
			this.setDead();
			return;
		}
		super.onUpdate();
		if (this.worldObj.isRemote)
			;

		if (!this.worldObj.isRemote)
		{
			double distance = this.getDistance(this.startX, this.startY, this.startZ);
			if (distance >= this.maxRange || this.ticksExisted > this.maxRange / this.speedPerTick)
				this.setDead();
		}
	}

	@Override
	public void writeToNBT(NBTTagCompound nbt)
	{
		super.writeToNBT(nbt);
		nbt.setByte("actionType", this.actionType);
		nbt.setString("gsOwnerName", this.ownerName == null ? "" : this.ownerName);
		nbt.setDouble("gsStartX", this.startX);
		nbt.setDouble("gsStartY", this.startY);
		nbt.setDouble("gsStartZ", this.startZ);
		nbt.setDouble("gsMaxRange", this.maxRange);
		nbt.setDouble("gsSpeedPerTick", this.speedPerTick);
		nbt.setDouble("gsDischargeArmorValue", this.dischargeArmorValue);
		nbt.setInteger("gsTicksExisted", this.ticksExisted);
		if (this.targetTpPoint != null)
		{
			NBTTagCompound target = new NBTTagCompound();
			target.setInteger("dimension", this.targetTpPoint.dimID);
			target.setDouble("x", this.targetTpPoint.x);
			target.setDouble("y", this.targetTpPoint.y);
			target.setDouble("z", this.targetTpPoint.z);
			target.setDouble("yaw", this.targetTpPoint.yaw);
			target.setDouble("pitch", this.targetTpPoint.pitch);
			target.setString("pointName", this.targetTpPoint.pointName == null ? "" : this.targetTpPoint.pointName);
			target.setBoolean("defaultPoint", this.targetTpPoint.defPoint);
			nbt.setTag("gsTargetTpPoint", target);
		}
		else
			nbt.removeTag("gsTargetTpPoint");

		// TODO gamerforEA code start
		this.fake.writeToNBT(nbt);
		// TODO gamerforEA code end
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		this.actionType = nbt.getByte("actionType");
		this.dataWatcher.updateObject(30, Byte.valueOf(this.actionType));
		this.ownerName = nbt.getString("gsOwnerName");
		this.startX = nbt.hasKey("gsStartX") ? nbt.getDouble("gsStartX") : this.posX;
		this.startY = nbt.hasKey("gsStartY") ? nbt.getDouble("gsStartY") : this.posY;
		this.startZ = nbt.hasKey("gsStartZ") ? nbt.getDouble("gsStartZ") : this.posZ;
		this.maxRange = nbt.hasKey("gsMaxRange") ? nbt.getDouble("gsMaxRange") : 32.0D;
		this.speedPerTick = nbt.hasKey("gsSpeedPerTick") ? nbt.getDouble("gsSpeedPerTick") : 1.33D;
		this.dischargeArmorValue = nbt.hasKey("gsDischargeArmorValue") ? nbt.getDouble("gsDischargeArmorValue") : 500000.0D;
		this.ticksExisted = nbt.hasKey("gsTicksExisted") ? nbt.getInteger("gsTicksExisted") : 0;
		if (nbt.hasKey("gsTargetTpPoint", 10))
		{
			NBTTagCompound target = nbt.getCompoundTag("gsTargetTpPoint");
			this.targetTpPoint = new ItemRelocator.TeleportPoint();
			this.targetTpPoint.dimID = target.getInteger("dimension");
			this.targetTpPoint.x = target.getDouble("x");
			this.targetTpPoint.y = target.getDouble("y");
			this.targetTpPoint.z = target.getDouble("z");
			this.targetTpPoint.yaw = target.getDouble("yaw");
			this.targetTpPoint.pitch = target.getDouble("pitch");
			this.targetTpPoint.pointName = target.getString("pointName");
			this.targetTpPoint.defPoint = target.getBoolean("defaultPoint");
		}
		else
		{
			this.targetTpPoint = null;
			this.setDead();
		}

		// TODO gamerforEA code start
		this.fake.readFromNBT(nbt);
		// TODO gamerforEA code end
	}

	public byte getActionType()
	{
		return this.dataWatcher.getWatchableObjectByte(30);
	}

	@Override
	protected void onImpact(MovingObjectPosition mop)
	{
		if (mop.entityHit != null)
		{
			if (this.actionType == 0)
			{
				// TODO gamerforEA code start
				if (this.fake.cantDamage(mop.entityHit))
				{
					this.setDead();
					return;
				}
				// TODO gamerforEA code end

				if (mop.entityHit instanceof EntityPlayer)
				{
					EntityPlayer player = (EntityPlayer) mop.entityHit;
					ItemStack itemstack = player.inventory.armorInventory[2];
					if (itemstack != null && itemstack.getItem() == GraviSuite.graviChestPlate)
					{
						if (ElectricItem.manager.getCharge(itemstack) < this.dischargeArmorValue)
							Helpers.teleportEntity(mop.entityHit, this.targetTpPoint);
						else if (GraviSuite.isSimulating())
						{
							// TODO gamerforEA code clear: EntityClientPlayerMP senderPlayer = (EntityClientPlayerMP) this.ownerEntity;

							ServerProxy.sendPlayerMessage(player, this.ownerName + " " + Helpers.formatMessage("message.relocator.text.messageToTarget"));
							ElectricItem.manager.discharge(itemstack, this.dischargeArmorValue, Integer.MAX_VALUE, true, false, false);
						}
					}
					else
						Helpers.teleportEntity(mop.entityHit, this.targetTpPoint);
				}
				else
					Helpers.teleportEntity(mop.entityHit, this.targetTpPoint);
			}
		}
		else if (this.actionType == 1)
		{
			int curPosX = mop.blockX;
			int curPosY = mop.blockY;
			int curPosZ = mop.blockZ;
			switch (mop.sideHit)
			{
				case 0:
					--curPosY;
					break;
				case 1:
					++curPosY;
					break;
				case 2:
					--curPosZ;
					break;
				case 3:
					++curPosZ;
					break;
				case 4:
					--curPosX;
					break;
				case 5:
					++curPosX;
			}

			if (GraviSuite.isSimulating())
				try
				{
					// TODO gamerforEA code start
					if (EventConfig.relocatorFromEvent && this.fake.cantBreak(curPosX, curPosY, curPosZ))
					{
						this.setDead();
						return;
					}
					// TODO gamerforEA code end

					MinecraftServer minecraftserver = MinecraftServer.getServer();
					WorldServer targetServer = minecraftserver == null || this.targetTpPoint == null ? null : minecraftserver.worldServerForDimension(this.targetTpPoint.dimID);
					if (targetServer == null)
					{
						GraviSuite.addLog("Unable to create relocator portal: target dimension is unavailable.");
						this.setDead();
						return;
					}

					targetServer.theChunkProviderServer.loadChunk(MathHelper.floor_double(this.targetTpPoint.x) >> 4, MathHelper.floor_double(this.targetTpPoint.z) >> 4);

					Block sourceBlock = this.worldObj.getBlock(curPosX, curPosY, curPosZ);
					int targetX = MathHelper.floor_double(this.targetTpPoint.x);
					int targetY = MathHelper.floor_double(this.targetTpPoint.y);
					int targetZ = MathHelper.floor_double(this.targetTpPoint.z);
					Block targetBlock = targetServer.getBlock(targetX, targetY, targetZ);
					if (!sourceBlock.isAir(this.worldObj, curPosX, curPosY, curPosZ) || (!(targetBlock instanceof BlockRelocatorPortal) && !targetBlock.isAir(targetServer, targetX, targetY, targetZ)))
					{
						GraviSuite.addLog("Unable to create relocator portal: source or target position is obstructed.");
						this.setDead();
						return;
					}

					// TODO gamerforEA code start
					if (EventConfig.relocatorToEvent && EventUtils.cantBreak(FastUtils.getFake(targetServer, this.fake.getPlayer()), MathHelper.floor_double(this.targetTpPoint.x), MathHelper.floor_double(this.targetTpPoint.y), MathHelper.floor_double(this.targetTpPoint.z)))
					{
						this.setDead();
						return;
					}
					// TODO gamerforEA code end

					this.worldObj.setBlockToAir(curPosX, curPosY, curPosZ);
					this.worldObj.setBlock(curPosX, curPosY, curPosZ, GraviSuite.blockRelocatorPortal);
					this.worldObj.markBlockForUpdate(curPosX, curPosY, curPosZ);
					Block block = targetServer.getBlock(MathHelper.floor_double(this.targetTpPoint.x), MathHelper.floor_double(this.targetTpPoint.y), MathHelper.floor_double(this.targetTpPoint.z));
					if (!(block instanceof BlockRelocatorPortal))
					{
						targetServer.setBlock(MathHelper.floor_double(this.targetTpPoint.x), MathHelper.floor_double(this.targetTpPoint.y), MathHelper.floor_double(this.targetTpPoint.z), GraviSuite.blockRelocatorPortal);
						targetServer.markBlockForUpdate(MathHelper.floor_double(this.targetTpPoint.x), MathHelper.floor_double(this.targetTpPoint.y), MathHelper.floor_double(this.targetTpPoint.z));
					}

					TileEntity tileEntity = targetServer.getTileEntity(MathHelper.floor_double(this.targetTpPoint.x), MathHelper.floor_double(this.targetTpPoint.y), MathHelper.floor_double(this.targetTpPoint.z));
					if (tileEntity instanceof TileEntityRelocatorPortal)
					{
						ItemRelocator.TeleportPoint tmpPoint = new ItemRelocator.TeleportPoint();
						tmpPoint.dimID = this.worldObj.provider.dimensionId;
						tmpPoint.x = curPosX;
						tmpPoint.y = curPosY;
						tmpPoint.z = curPosZ;
						((TileEntityRelocatorPortal) tileEntity).setParentPortal(tmpPoint);
					}

						TileEntity currentTileEntity = this.worldObj.getTileEntity(curPosX, curPosY, curPosZ);
						if (currentTileEntity instanceof TileEntityRelocatorPortal)
							((TileEntityRelocatorPortal) currentTileEntity).setParentPortal(this.targetTpPoint);
					}
					catch (Exception exception)
					{
						GraviSuite.addLog("Unable to link relocator portals: " + exception);
					}
		}

		if (!this.worldObj.isRemote)
			this.setDead();

	}
}
