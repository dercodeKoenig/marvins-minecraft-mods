package AgeOfSteam.Items;

import AgeOfSteam.Registry;
import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;

import java.util.List;


public class ItemHammer extends Item {
    /** Hammers mine a bit slower than pickaxes: 2/3 of the pickaxe speed of the same tier. */
    private static final float MINING_SPEED_FACTOR = 2.0F / 3.0F;
    /** Attack damage like a sword (3 + tier bonus), but a slightly slower swing than a sword's -2.4. */
    private static final float ATTACK_SPEED_MODIFIER = -2.8F;

    private final Tier tier;

    public ItemHammer(Tier tier) {
        super(new Properties()
                .stacksTo(1)
                .durability(tier.getUses())
                .attributes(SwordItem.createAttributes(tier, 3, ATTACK_SPEED_MODIFIER))
                .component(DataComponents.TOOL, new Tool(
                        List.of(Tool.Rule.minesAndDrops(Registry.TAG_HAMMER_CRUSH_TO_GRAVEL, tier.getSpeed() * MINING_SPEED_FACTOR)),
                        1.0F,
                        1)));
        this.tier = tier;
    }

    public Tier getTier() {
        return this.tier;
    }

    @Override
    public int getEnchantmentValue() {
        return this.tier.getEnchantmentValue();
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return this.tier.getRepairIngredient().test(repair) || super.isValidRepairItem(toRepair, repair);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockState blockState = context.getLevel().getBlockState(context.getClickedPos());
        if (blockState.getBlock() instanceof HammerInteractionBlock hammerInteractionBlock) {
            return hammerInteractionBlock.onHammer(context.getItemInHand(), context.getLevel(), context.getClickedPos(), blockState, context.getPlayer(), context.getHand());
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        return true;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
    }

    public interface HammerInteractionBlock {
        InteractionResult onHammer(ItemStack hammer, Level level, BlockPos pos, BlockState state, Player player, InteractionHand hand);
    }

    public static class HammerCrushModifier implements IGlobalLootModifier {
        public static final MapCodec<HammerCrushModifier> CODEC = MapCodec.unit(HammerCrushModifier::new);

        @Override
        public ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
            ItemStack tool = context.getParamOrNull(LootContextParams.TOOL);
            if (tool == null || tool.isEmpty() || !(tool.getItem() instanceof ItemHammer)) {
                return generatedLoot;
            }
            BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
            if (state == null || !state.is(Registry.TAG_HAMMER_CRUSH_TO_GRAVEL)) {
                return generatedLoot;
            }
            // the hammer crushes the stone into gravel
            ObjectArrayList<ItemStack> gravel = new ObjectArrayList<>(1);
            gravel.add(new ItemStack(Blocks.GRAVEL));
            return gravel;
        }

        @Override
        public MapCodec<? extends IGlobalLootModifier> codec() {
            return CODEC;
        }
    }

}