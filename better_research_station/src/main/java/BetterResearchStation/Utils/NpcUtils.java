package BetterResearchStation.Utils;

import BetterResearchStation.ResearcherNPC;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class NpcUtils {
    public static ExplosionDamageCalculator knockbackOnlyCalculator = new ExplosionDamageCalculator() {
        @Override
        public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
            return false;
        }

        @Override
        public float getKnockbackMultiplier(Entity entity) {
            return 2;
        }
    };

    public static TreeSet<BlockPos> sortBlockPosByDistanceToVec(Collection<BlockPos> list, Vec3 position) {
        TreeSet<BlockPos> sorted = new TreeSet<>((o1, o2) -> {
            double d1 = o1.getCenter().distanceTo(position);
            double d2 = o2.getCenter().distanceTo(position);
            if (d1 > d2) return 1;
            if (d1 < d2) return -1;
            else {
                if (o1.getY() != o2.getY()) return (int) Math.signum(o1.getY() - o2.getY());
                else if (o1.getX() != o2.getX()) return (int) Math.signum(o1.getX() - o2.getX());
                else if (o1.getZ() != o2.getZ()) return (int) Math.signum(o1.getZ() - o2.getZ());
            }
            return 0;
        });
        sorted.addAll(list);
        return sorted;
    }

    public static void spawnCraftingParticles(BlockPos p, ServerLevel level) {
        ArrayList<ParticleOptions> particleOptions = new ArrayList<>(List.of(ParticleTypes.FLAME, ParticleTypes.SMOKE, ParticleTypes.LARGE_SMOKE, ParticleTypes.DUST_PLUME));
        Vec3 center = p.getCenter();
        level.sendParticles(
                particleOptions.get(level.random.nextInt(particleOptions.size())),
                center.x,
                center.y + 0.5,
                center.z,
                5,
                0.0,
                0.1,
                0.0,
                0.05
        );
    }

    public static void useCraftingTableAnimationTick(ResearcherNPC npc, List<ItemStack> possibleInputs, BlockPos position) {
        if (Math.random() < 0.7) {
            npc.swing(InteractionHand.MAIN_HAND);
            if (Math.random() < 0.6)
                npc.playSound(SoundEvents.WOOD_HIT, 1F, npc.getVoicePitch());
            if (Math.random() < 0.7 && !possibleInputs.isEmpty()) {
                ItemStack target = possibleInputs.get(npc.level().random.nextInt(possibleInputs.size()));
                if (!target.getItem().equals(npc.getItemInHand(InteractionHand.OFF_HAND).getItem()))
                    npc.setItemInHand(InteractionHand.MAIN_HAND, target);
            } else if (Math.random() < 0.7) {
                npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
        } else {
            npc.swing(InteractionHand.OFF_HAND);
            if (Math.random() < 0.6)
                npc.playSound(SoundEvents.ANVIL_HIT, 1F, npc.getVoicePitch());
            if (Math.random() < 0.7 && !possibleInputs.isEmpty()) {
                ItemStack target = possibleInputs.get(npc.level().random.nextInt(possibleInputs.size()));
                if (!target.getItem().equals(npc.getItemInHand(InteractionHand.MAIN_HAND).getItem()))
                    npc.setItemInHand(InteractionHand.OFF_HAND, target);
            } else if (Math.random() < 0.7) {
                npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            }
        }
        if (Math.random() < 0.1) {
            NpcUtils.spawnCraftingParticles(position, (ServerLevel) npc.level());
        }
    }

    public static ResearcherNPC.Action pickWeightedAction(Map<ResearcherNPC.Action, Integer> action_weights, ResearcherNPC.Action exclude, ResearcherNPC npc) {
        int totalWeight = 0;
        for (Map.Entry<ResearcherNPC.Action, Integer> entry : action_weights.entrySet()) {
            if (entry.getKey() != exclude) {
                totalWeight += entry.getValue();
            }
        }
        int roll = npc.level().random.nextInt(totalWeight);
        for (Map.Entry<ResearcherNPC.Action, Integer> entry : action_weights.entrySet()) {
            if (entry.getKey() == exclude) continue;
            roll -= entry.getValue();
            if (roll < 0) {
                return entry.getKey();
            }
        }

        throw new IllegalStateException("Unreachable: weights exhausted");
    }
}
