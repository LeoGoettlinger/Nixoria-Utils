package net.nixoria.drills.client;

import java.lang.reflect.Field;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.item.ItemRenderState.LayerRenderState;
import net.minecraft.client.render.item.model.ItemModel;
import net.minecraft.client.render.model.json.Transformation;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.HeldItemContext;
import net.minecraft.util.hit.HitResult;
import net.nixoria.drills.DrillItem;
import org.joml.Vector3f;

public final class DrillClient implements ClientModInitializer {
    private static final DrillSpin LOCAL_SPIN = new DrillSpin();
    private static final long START = System.nanoTime();

    /** Check the actual block target, not entity attacks or swings into empty air. */
    public static boolean mining(MinecraftClient client) {
        return client.player != null && client.currentScreen == null
            && client.player.getMainHandStack().getItem() instanceof DrillItem
            && client.options.attackKey.isPressed()
            && client.crosshairTarget != null
            && client.crosshairTarget.getType() == HitResult.Type.BLOCK;
    }

    @Override public void onInitializeClient() {
        ModelLoadingPlugin.register(ctx -> ctx.modifyItemModelAfterBake().register((model, context) ->
            context.itemId().getNamespace().equals("nixoria_drills") &&
            context.itemId().getPath().matches("(jayjay|bob|sample)_drill_v[123]")
                ? new RotatingModel(model) : model));
    }

    // Private render-state fields are mapped by Fabric, both in development and production.
    private static Field mappedField(Class<?> owner, String intermediaryOwner,
                                     String intermediaryName, String descriptor) {
        try {
            var resolver = FabricLoader.getInstance().getMappingResolver();
            Field field = owner.getDeclaredField(resolver.mapFieldName(
                "intermediary", intermediaryOwner, intermediaryName, descriptor));
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Unsupported drill renderer for Minecraft 1.21.11", e);
        }
    }

    private static final class RotatingModel implements ItemModel {
        private static final Field COUNT = mappedField(ItemRenderState.class,
            "net.minecraft.class_10444", "field_55339", "I");
        private static final Field LAYERS = mappedField(ItemRenderState.class,
            "net.minecraft.class_10444", "field_55340", "[Lnet/minecraft/class_10444$class_10446;");
        private static final Field TRANSFORM = mappedField(LayerRenderState.class,
            "net.minecraft.class_10444$class_10446", "field_56967", "Lnet/minecraft/class_804;");
        private final ItemModel baked;
        RotatingModel(ItemModel baked) { this.baked = baked; }

        @Override public void update(ItemRenderState state, ItemStack stack, ItemModelManager manager,
                ItemDisplayContext display, ClientWorld world, HeldItemContext held, int seed) {
            baked.update(state, stack, manager, display, world, held, seed);
            // Inventory icon remains still. Held and placed models rotate.
            if (display == ItemDisplayContext.GUI || display == ItemDisplayContext.NONE) return;
            MinecraftClient client = MinecraftClient.getInstance();
            long now = System.nanoTime();
            boolean inHand = display.isFirstPerson()
                || display == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || display == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            boolean localEntity = client.player != null && held != null && held.getEntity() == client.player;
            boolean localMain = localEntity && inHand &&
                display.isLeftHand() == (client.player.getMainArm() == Arm.LEFT)
                && client.player.getMainHandStack().getItem() == stack.getItem();
            float angle = localMain ? LOCAL_SPIN.update(now, mining(client))
                : (float)(((now - START) / 1e9 * DrillSpin.IDLE_SPEED) % 360);
            try {
                int count = COUNT.getInt(state);
                if (count < 2) return; // Avoid affecting unrelated/fallback item models.
                LayerRenderState head = ((LayerRenderState[]) LAYERS.get(state))[count - 1];
                Transformation base = (Transformation) TRANSFORM.get(head);
                head.setTransform(new Transformation(new Vector3f(base.rotation()).add(0, 0, angle),
                    base.translation(), base.scale()));
                state.markAnimated();
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("Unable to animate drill head", e);
            }
        }
    }
}
