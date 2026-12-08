package net.mrqx.slashblade.maidpower.mixin;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import mods.flammpfeil.slashblade.entity.EntityJudgementCut;
import mods.flammpfeil.slashblade.util.TargetSelector;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.mrqx.slashblade.maidpower.util.MaidJudgementCut;
import org.spongepowered.asm.mixin.Mixin;

import java.util.List;

@Mixin(TargetSelector.class)
public abstract class MixinJudgementCutTargets {
    @WrapMethod(method = "getTargettableEntitiesWithinAABB(Lnet/minecraft/world/level/Level;DLnet/minecraft/world/entity/Entity;)Ljava/util/List;",
        remap = false, require = 1)
    private static List<Entity> filterAutoCutTargets(Level level, double reach, Entity source, Operation<List<Entity>> original) {
        // Core appends targets at RETURN. Let it finish before filtering both damage and the final potion burst.
        List<Entity> targets = original.call(level, reach, source);
        if (source instanceof EntityJudgementCut cut && cut.getPersistentData().getBoolean(MaidJudgementCut.AUTO_CUT)) {
            if (cut.getOwner() instanceof EntityMaid maid && MaidJudgementCut.canFight(maid)) {
                var bounds = cut.getBoundingBox().inflate(reach);
                targets.removeIf(e -> !bounds.intersects(e.getBoundingBox()) || !MaidJudgementCut.canHit(maid, e));
            } else {
                targets.clear();
            }
        }
        return targets;
    }
}
