package net.mrqx.slashblade.maidpower.util;

import com.github.tartaricacid.touhoulittlemaid.api.task.IAttackTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskFeedAnimal;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import mods.flammpfeil.slashblade.RegistryEvents;
import mods.flammpfeil.slashblade.SlashBladeConfig;
import mods.flammpfeil.slashblade.capability.concentrationrank.CapabilityConcentrationRank;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.entity.EntityJudgementCut;
import mods.flammpfeil.slashblade.util.TargetSelector;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public class MaidJudgementCut {
    public static final String AUTO_CUT = "true_power_of_maid:auto_judgement_cut";

    public static boolean canFight(EntityMaid maid) {
        // Feeding animals also uses IAttackTask, with a deliberately unrestricted canAttack.
        return maid.isAlive() && !maid.isNoAi() && !maid.guiOpening && !maid.isSleeping() && !maid.isMaidInSittingPose()
            && maid.getTask() instanceof IAttackTask task && !(task instanceof TaskFeedAnimal)
            && task.isWeapon(maid, maid.getMainHandItem()) && maid.getScheduleDetail() == Activity.WORK
            && (maid.getBrain().isActive(Activity.WORK) || maid.getBrain().isActive(InitEntities.RIDE_WORK.get()));
    }

    public static boolean canHit(EntityMaid maid, @Nullable Entity entity) {
        return entity instanceof LivingEntity target && target.isAlive() && target.level() == maid.level()
            && target != maid && maid.canAttackType(target.getType()) && !maid.isAlliedTo(target) && !target.isInvulnerable()
            && (!(target instanceof Player player) || (target == maid.getTarget() && SlashBladeConfig.PVP_ENABLE.get()
                && !player.getAbilities().invulnerable && !player.isCreative() && !player.isSpectator() && maid.getOwner() instanceof ServerPlayer owner
                && player != owner && owner.canHarmPlayer(player)))
            && maid.canAttack(target);
    }

    public static boolean cast(EntityMaid maid, ISlashBladeState state, AABB bounds, double reach) {
        var level = maid.level();
        var targets = TargetSelector.getTargettableEntitiesWithinAABB(level, maid, bounds, reach);
        // Core can append the blade lock or the maid's target even outside the query bounds.
        targets.removeIf(e -> !bounds.intersects(e.getBoundingBox())
            || TargetSelector.distanceSqrBetweenEntity(maid, e) >= reach * reach || !canHit(maid, e));
        if (!targets.contains(maid.getTarget())) {
            return false;
        }

        var rank = maid.getData(CapabilityConcentrationRank.RANK_POINT).getRankLevel(level.getGameTime());
        for (Entity target : targets) {
            ((LivingEntity) target).addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 10));
            EntityJudgementCut cut = new EntityJudgementCut(RegistryEvents.JudgementCut, level);
            cut.setPos(target.position());
            cut.setOwner(maid);
            cut.setColor(state.getColorCode());
            cut.setRank(rank);
            cut.getPersistentData().putBoolean(AUTO_CUT, true);
            level.addFreshEntity(cut);
        }
        level.playSound(maid, maid.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
        return true;
    }
}
