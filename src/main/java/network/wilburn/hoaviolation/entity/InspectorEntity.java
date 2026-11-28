package network.wilburn.hoaviolation.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import network.wilburn.hoaviolation.HoaViolation;
import network.wilburn.hoaviolation.block.MailboxBlockEntity;

/**
 * The HOA inspector. Appears a short walk from a lot at dawn, walks to the door (or the mailbox),
 * sighs, writes, nails up the notice and walks off. Can't be hurt and never hurts anyone.
 */
public class InspectorEntity extends PathfinderMob {
    private static final int WALKING_IN = 0;
    private static final int WRITING = 1;
    private static final int WALKING_OFF = 2;

    private BlockPos mailbox;
    private BlockPos target;
    private BlockPos home;
    private CompoundTag notice = new CompoundTag();
    private int phase = WALKING_IN;
    private int phaseTicks;
    private boolean delivered;

    public InspectorEntity(EntityType<? extends InspectorEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0f));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    /**
     * Sends an inspector to deliver a notice. Returns false if there was nowhere sensible for one to appear,
     * in which case the caller delivers the notice itself.
     */
    public static boolean dispatch(ServerLevel level, BlockPos mailbox, BlockPos target, CompoundTag notice) {
        RandomSource random = level.random;
        // stand on the ground in front of a door rather than at head height
        BlockPos walkTo = level.getBlockState(target.below()).isAir() ? target.below() : target;
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            int distance = 9 + random.nextInt(6);
            int x = walkTo.getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = walkTo.getZ() + (int) Math.round(Math.sin(angle) * distance);
            if (!level.isLoaded(new BlockPos(x, walkTo.getY(), z))) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos spot = new BlockPos(x, y, z);
            if (Math.abs(y - walkTo.getY()) > 5 || !level.getFluidState(spot).isEmpty() || !level.getFluidState(spot.below()).isEmpty()
                    || !level.getBlockState(spot).getCollisionShape(level, spot).isEmpty()
                    || !level.getBlockState(spot.above()).getCollisionShape(level, spot.above()).isEmpty()) {
                continue;
            }
            if (!level.isPositionEntityTicking(spot)) {
                continue;   // at the edge of the loaded world she would just stand there
            }
            return spawnAt(level, mailbox, walkTo, spot, notice) != null;
        }
        return false;
    }

    /** Puts an inspector at an exact spot, on her way to the target. */
    public static InspectorEntity spawnAt(ServerLevel level, BlockPos mailbox, BlockPos target, BlockPos spot, CompoundTag notice) {
        InspectorEntity inspector = HoaViolation.INSPECTOR.get().create(level);
        if (inspector == null) {
            return null;
        }
        inspector.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, level.random.nextFloat() * 360.0f, 0.0f);
        inspector.mailbox = mailbox.immutable();
        inspector.target = target.immutable();
        inspector.home = spot.immutable();
        inspector.notice = notice.copy();
        inspector.setInvulnerable(true);
        inspector.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(HoaViolation.CLIPBOARD.get()));
        inspector.setDropChance(EquipmentSlot.MAINHAND, 0.0f);
        level.addFreshEntity(inspector);
        return inspector;
    }

    public boolean hasDelivered() {
        return this.delivered;
    }

    private void say(ServerLevel level, SoundEvent sound, float volume) {
        level.playSound(null, this.getX(), this.getY() + 1.4, this.getZ(), sound, SoundSource.NEUTRAL, volume, 1.0f);
    }

    private void deliver(ServerLevel level) {
        if (this.delivered) {
            return;
        }
        this.delivered = true;
        if (this.mailbox != null && level.getBlockEntity(this.mailbox) instanceof MailboxBlockEntity box) {
            box.deliver(level, this.notice);
        }
    }

    private void leave(ServerLevel level) {
        this.deliver(level);
        level.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.9, this.getZ(), 12, 0.25, 0.5, 0.25, 0.02);
        this.discard();
    }

    private void next(int phase) {
        this.phase = phase;
        this.phaseTicks = 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel level) {
            this.step(level);
        }
    }

    private void step(ServerLevel level) {
        if (this.target == null || this.home == null || this.tickCount > 2400) {
            this.leave(level);
            return;
        }
        this.phaseTicks++;
        switch (this.phase) {
            case WALKING_IN -> {
                Vec3 goal = Vec3.atBottomCenterOf(this.target);
                if (this.phaseTicks % 10 == 1) {
                    this.getNavigation().moveTo(goal.x, goal.y, goal.z, 1.0);
                }
                boolean close = this.distanceToSqr(goal) < 3.0 * 3.0;
                if (close || this.phaseTicks > 500) {
                    if (!close) {
                        // something was in the way; the HOA finds a way
                        this.teleportTo(goal.x, goal.y, goal.z);
                    }
                    this.next(WRITING);
                }
            }
            case WRITING -> {
                this.getNavigation().stop();
                this.getLookControl().setLookAt(Vec3.atCenterOf(this.target.above()));
                if (this.phaseTicks == 5) {
                    this.say(level, HoaViolation.INSPECTOR_SIGH.get(), 0.9f);
                } else if (this.phaseTicks == 30) {
                    this.say(level, HoaViolation.PEN_SCRATCH.get(), 0.7f);
                } else if (this.phaseTicks == 60) {
                    this.say(level, HoaViolation.HAMMER_TAP.get(), 1.0f);
                    this.deliver(level);
                } else if (this.phaseTicks >= 80) {
                    this.next(WALKING_OFF);
                }
            }
            default -> {
                Vec3 goal = Vec3.atBottomCenterOf(this.home);
                if (this.phaseTicks % 10 == 1) {
                    this.getNavigation().moveTo(goal.x, goal.y, goal.z, 1.0);
                }
                if (this.phaseTicks > 160 || this.distanceToSqr(goal) < 2.0 * 2.0) {
                    this.leave(level);
                }
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // only /kill and the void get rid of the inspector
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.mailbox != null) {
            tag.putLong("mailbox", this.mailbox.asLong());
        }
        if (this.target != null) {
            tag.putLong("target", this.target.asLong());
        }
        if (this.home != null) {
            tag.putLong("home", this.home.asLong());
        }
        tag.put("notice", this.notice.copy());
        tag.putInt("phase", this.phase);
        tag.putInt("phaseTicks", this.phaseTicks);
        tag.putBoolean("delivered", this.delivered);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.mailbox = tag.contains("mailbox") ? BlockPos.of(tag.getLong("mailbox")) : null;
        this.target = tag.contains("target") ? BlockPos.of(tag.getLong("target")) : null;
        this.home = tag.contains("home") ? BlockPos.of(tag.getLong("home")) : null;
        this.notice = tag.getCompound("notice").copy();
        this.phase = tag.getInt("phase");
        this.phaseTicks = tag.getInt("phaseTicks");
        this.delivered = tag.getBoolean("delivered");
    }
}
