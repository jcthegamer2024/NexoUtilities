package org.sylvarion.nexoutilities.furniture;

import com.nexomc.nexo.mechanics.furniture.FurnitureMechanic;

import java.lang.reflect.Method;
import java.util.function.Predicate;

final class FurnitureOffsets {
    private static final Predicate<FurnitureMechanic> OFFSETS_AGAINST_BLOCKS = resolve();

    private FurnitureOffsets() {
    }

    static boolean offsetsAgainstBlocks(FurnitureMechanic mechanic) {
        return OFFSETS_AGAINST_BLOCKS.test(mechanic);
    }

    private static Predicate<FurnitureMechanic> resolve() {
        Method getOffset;
        try {
            getOffset = FurnitureMechanic.class.getMethod("getOffset");
        } catch (NoSuchMethodException exception) {
            return mechanic -> mechanic.getProperties().getOffsetAgainstBlocks();
        }

        try {
            Class<?> offsetType = getOffset.getReturnType();
            Method getAgainstBlocks = offsetType.getMethod("getAgainstBlocks");
            Method getWithBarrierHitboxes = offsetType.getMethod("getWithBarrierHitboxes");
            return mechanic -> {
                try {
                    Object offset = getOffset.invoke(mechanic);
                    return (boolean) getAgainstBlocks.invoke(offset)
                            && (mechanic.getHitbox().getBarriers().isEmpty()
                            || (boolean) getWithBarrierHitboxes.invoke(offset));
                } catch (ReflectiveOperationException exception) {
                    throw new IllegalStateException("Could not read Nexo furniture offset settings", exception);
                }
            };
        } catch (NoSuchMethodException exception) {
            throw new IllegalStateException("Unsupported Nexo furniture offset API", exception);
        }
    }
}
