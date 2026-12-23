package corundum.rubinated_nether.misc;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec2;
import snownee.jade.api.ui.Element;

public class RunestoneIconElement extends Element {
    private final ResourceLocation texture;
    private final int height;
    private final int sheetHeight;
    private final int firstFrame;

    private RunestoneIconElement(String name, int height, int sheetHeight, int firstFrame) {
        this.texture = RubinatedNether.id("textures/block/" + name + ".png");
        this.height = height;
        this.sheetHeight = sheetHeight;
        this.firstFrame = firstFrame;
    }

    public static RunestoneIconElement runestone() {
        return new RunestoneIconElement("runestone_essence", 32, 128, 0);
    }

    public static RunestoneIconElement waystoneAbsence() {
        return new RunestoneIconElement("waystone_absence", 16, 64, 1);
    }

    @Override
    public Vec2 getSize() {
        return new Vec2(18, height + 2);
    }

    @Override
    public void render(GuiGraphics guiGraphics, float x, float y, float maxX, float maxY) {
        long time = Minecraft.getInstance().level == null ? 0L : Minecraft.getInstance().level.getGameTime();
        int frame = firstFrame + (int) ((time / 10) % (sheetHeight / height - firstFrame));
        guiGraphics.blit(texture, (int) x + 1, (int) y + 1, 0.0F, frame * height, 16, height, 16, sheetHeight);
    }
}
