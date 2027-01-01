package corundum.rubinated_nether.client.render;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.utils.StrongboxLock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import javax.annotation.Nullable;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public final class StrongboxAnvilClient {
    private static final ResourceLocation TEXT_FIELD_DISABLED = ResourceLocation.withDefaultNamespace("container/anvil/text_field_disabled");
    private static final int DISABLED_TEXT_COLOR = 0x707070;

    @Nullable
    private static AnvilScreen trackedScreen;
    private static StrongboxLock.AnvilState lastState = StrongboxLock.AnvilState.FREE;
    private static ItemStack lastLeft = ItemStack.EMPTY;

    private StrongboxAnvilClient() {}

    private static StrongboxLock.AnvilState stateOf(AnvilScreen screen) {
        ItemStack left = screen.getMenu().getSlot(0).getItem();
        ItemStack right = screen.getMenu().getSlot(1).getItem();
        return StrongboxLock.anvilState(left, right);
    }

    @SubscribeEvent
    public static void onRenderPre(ScreenEvent.Render.Pre event) {
        if (!(event.getScreen() instanceof AnvilScreen screen)) {
            return;
        }
        if (trackedScreen != screen) {
            trackedScreen = screen;
            lastState = StrongboxLock.AnvilState.FREE;
            lastLeft = ItemStack.EMPTY;
        }

        StrongboxLock.AnvilState state = stateOf(screen);
        EditBox box = screen.name;
        ItemStack left = screen.getMenu().getSlot(0).getItem();
        boolean leftChanged = !ItemStack.isSameItemSameComponents(lastLeft, left);

        switch (state) {
            case LOCKED -> {
                if (!box.getValue().isEmpty()) {
                    box.setValue("");
                }
                box.setEditable(false);
            }
            case NEEDS_KEY -> box.setEditable(false);
            case FREE -> {
                if (lastState != StrongboxLock.AnvilState.FREE) {
                    box.setValue(left.isEmpty() ? "" : StrongboxLock.editableName(left));
                    box.setEditable(!left.isEmpty());
                } else if (leftChanged && StrongboxLock.isStrongbox(left)) {
                    box.setValue(StrongboxLock.editableName(left));
                }
            }
        }
        box.setVisible(state == StrongboxLock.AnvilState.FREE);
        lastState = state;
        lastLeft = left.copy();
    }

    @SubscribeEvent
    public static void onRenderBackground(ContainerScreenEvent.Render.Background event) {
        if (!(event.getContainerScreen() instanceof AnvilScreen screen)) {
            return;
        }
        StrongboxLock.AnvilState state = stateOf(screen);
        if (state == StrongboxLock.AnvilState.FREE) {
            return;
        }

        ItemStack left = screen.getMenu().getSlot(0).getItem();
        Component text = state == StrongboxLock.AnvilState.LOCKED
                ? StrongboxPasswordText.obscuredName(left)
                : left.getHoverName();

        GuiGraphics graphics = event.getGuiGraphics();
        int x = screen.getGuiLeft();
        int y = screen.getGuiTop();
        graphics.blitSprite(TEXT_FIELD_DISABLED, x + 59, y + 20, 110, 16);
        graphics.enableScissor(x + 62, y + 20, x + 165, y + 36);
        graphics.drawString(Minecraft.getInstance().font, text, x + 62, y + 24, DISABLED_TEXT_COLOR);
        graphics.disableScissor();
    }
}
