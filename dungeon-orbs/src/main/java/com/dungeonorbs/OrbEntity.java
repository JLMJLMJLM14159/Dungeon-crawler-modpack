package com.dungeonorbs;

import com.dungeonorbs.OrbRules.Kind;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;

/** A glowing orb that floats to the nearest player (like an XP orb) and gives health, mana or a short buff. */
public class OrbEntity extends Entity {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(OrbEntity.class, EntityDataSerializers.INT);
    private int age;
    private Player following;

    public OrbEntity(EntityType<? extends OrbEntity> type, Level level) {
        super(type, level);
    }

    public OrbEntity(Level level, double x, double y, double z, Kind kind) {
        this(DungeonOrbs.ORB.get(), level);
        setPos(x, y, z);
        setYRot((float) (random.nextDouble() * 360.0));
        setDeltaMovement((random.nextDouble() - 0.5) * 0.2, random.nextDouble() * 0.2 + 0.1, (random.nextDouble() - 0.5) * 0.2);
        entityData.set(KIND, kind.ordinal());
    }

    public Kind kind() {
        Kind[] all = Kind.values();
        int i = entityData.get(KIND);
        return all[i >= 0 && i < all.length ? i : 0];
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, 0);
    }

    @Override
    public void tick() {
        super.tick();
        xo = getX();
        yo = getY();
        zo = getZ();
        if (!isNoGravity()) setDeltaMovement(getDeltaMovement().add(0, -0.03, 0));
        if (tickCount % 20 == 1 || following == null || following.isSpectator() || following.distanceToSqr(this) > 64)
            following = level().getNearestPlayer(this, 8.0);
        if (following != null && !following.isSpectator()) {
            Vec3 to = new Vec3(following.getX() - getX(), following.getY() + following.getEyeHeight() / 2.0 - getY(), following.getZ() - getZ());
            double d = to.lengthSqr();
            if (d < 64.0) {
                double pull = 1.0 - Math.sqrt(d) / 8.0;
                setDeltaMovement(getDeltaMovement().add(to.normalize().scale(pull * pull * 0.1)));
            }
        }
        move(MoverType.SELF, getDeltaMovement());
        float friction = onGround() ? level().getBlockState(getBlockPosBelowThatAffectsMyMovement()).getFriction(level(), getBlockPosBelowThatAffectsMyMovement(), this) * 0.98F : 0.98F;
        setDeltaMovement(getDeltaMovement().multiply(friction, 0.98, friction));
        if (onGround()) setDeltaMovement(getDeltaMovement().multiply(1.0, -0.9, 1.0));
        if (!level().isClientSide() && ++age >= Config.LIFETIME_SECONDS.get() * 20) discard();
    }

    @Override
    public void playerTouch(Player p) {
        if (level().isClientSide() || isRemoved() || p.isSpectator()) return;
        switch (kind()) {
            case HEALTH -> p.heal(Config.HEAL_AMOUNT.get().floatValue());
            case MANA -> { if (ModList.get().isLoaded("manabar")) ManaBridge.add(p, Config.MANA_AMOUNT.get()); }
            case BUFF -> p.addEffect(new MobEffectInstance(random.nextBoolean() ? MobEffects.DAMAGE_BOOST : MobEffects.MOVEMENT_SPEED,
                    Config.BUFF_SECONDS.get() * 20, 0));
        }
        level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS,
                0.3F, 1.5F + random.nextFloat() * 0.3F);
        discard();
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
        entityData.set(KIND, t.getInt("Kind"));
        age = t.getInt("Age");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
        t.putInt("Kind", entityData.get(KIND));
        t.putInt("Age", age);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
