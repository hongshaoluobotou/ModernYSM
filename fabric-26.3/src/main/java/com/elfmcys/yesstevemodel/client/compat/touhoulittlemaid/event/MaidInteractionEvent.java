package com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.event;

import com.elfmcys.yesstevemodel.YesSteveModel;
import com.elfmcys.yesstevemodel.capability.ModelInfoCapability;
import com.github.tartaricacid.touhoulittlemaid.blockentity.BlockEntityGarageKit;
import com.github.tartaricacid.touhoulittlemaid.blockentity.BlockEntityStatue;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import com.github.tartaricacid.touhoulittlemaid.item.ItemGohei;
import com.github.tartaricacid.touhoulittlemaid.util.migrate.EntityTypeUtil;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;

public class MaidInteractionEvent {

    public static void register() {
        UseBlockCallback.EVENT.register(new MaidInteractionEvent()::onUseBlock);
    }

    public InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hitResult) {
        if (!YesSteveModel.isAvailable()) {
            return InteractionResult.PASS;
        }
        if (!player.isCreative() || !(player.getMainHandItem().getItem() instanceof ItemGohei)) {
            return InteractionResult.PASS;
        }
        BlockEntity blockEntity = level.getBlockEntity(hitResult.getBlockPos());
        if (blockEntity instanceof BlockEntityGarageKit) {
            handleGarageKitInteraction((BlockEntityGarageKit) blockEntity, player);
        } else if (blockEntity instanceof BlockEntityStatue) {
            handleStatueInteraction((BlockEntityStatue) blockEntity, player);
        }
        return InteractionResult.PASS;
    }

    private void handleStatueInteraction(BlockEntityStatue blockEntityStatue, Player player) {
        CompoundTag extraMaidData;
        if (!blockEntityStatue.isCoreBlock() || (extraMaidData = blockEntityStatue.getExtraMaidData()) == null) {
            return;
        }
        EntityTypeUtil.byString(extraMaidData.getStringOr("id", "")).ifPresent(entityType -> {
            if (entityType.equals(InitEntities.MAID.get())) {
                applyModelToMaid(player, extraMaidData);
                blockEntityStatue.refresh();
            }
        });
    }

    private void handleGarageKitInteraction(BlockEntityGarageKit blockEntityGarageKit, Player player) {
        CompoundTag extraData = blockEntityGarageKit.getExtraData();
        EntityTypeUtil.byString(extraData.getStringOr("id", "")).ifPresent(entityType -> {
            if (entityType.equals(InitEntities.MAID.get())) {
                applyModelToMaid(player, extraData);
                blockEntityGarageKit.setExtraData(extraData);
            }
        });
    }

    private void applyModelToMaid(Player player, CompoundTag compoundTag) {
        ModelInfoCapability.get(player).ifPresent(cap -> {
            String modelId = cap.getModelId();
            String textureId = cap.getSelectTexture();
            compoundTag.putBoolean("IsYsmModel", true);
            compoundTag.putString("YsmModelId", modelId);
            compoundTag.putString("YsmModelTexture", textureId);
            compoundTag.putInt("YsmRoamingUpdateFlag", compoundTag.getIntOr("YsmRoamingUpdateFlag", 0) + 1);
            compoundTag.put("YsmRoamingVars", new CompoundTag());
        });
    }
}
