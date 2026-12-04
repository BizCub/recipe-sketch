package io.github.bizcub.recipesketch.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.bizcub.recipesketch.RecipeChoices;
import io.github.bizcub.recipesketch.RecipeSketch;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;

@Mixin(CraftingScreen.class)
abstract class CraftingScreenMixin extends AbstractRecipeBookScreen<CraftingMenu> {
    @Unique private final RecipeSketch recipeSketch$sketch = new RecipeSketch();
    @Unique private boolean recipeSketch$drawing;
    @Unique private final RecipeChoices recipeSketch$choices = new RecipeChoices();
    @Unique private int recipeSketch$choiceButtons;
    @Unique private RecipeDisplayId recipeSketch$placement;
    @Unique private int recipeSketch$placementButton;
    @Unique private double recipeSketch$lastX;
    @Unique private double recipeSketch$lastY;

    protected CraftingScreenMixin(CraftingMenu menu, RecipeBookComponent<?> recipeBook, Inventory inventory, Component title) {
        super(menu, recipeBook, inventory, title);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (recipeSketch$choices.isOpen()) {
            recipeSketch$captureChoiceButton(event);
            if (recipeSketch$canDraw()) {
                RecipeDisplayId choice = recipeSketch$choices.click(event, doubleClick);
                if (choice != null) {
                    recipeSketch$place(choice);
                }
            }
            recipeSketch$choices.close();
            return true;
        }
        if (recipeSketch$canDraw() && event.modifiers() == 0) {
            int cell = recipeSketch$cellAt(event.x(), event.y());
            if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT && cell >= 0) {
                recipeSketch$sketch.clear();
                recipeSketch$sketch.mark(cell);
                recipeSketch$drawing = true;
                recipeSketch$lastX = event.x();
                recipeSketch$lastY = event.y();
                setFocused(null);
                ((RecipeBookScreenAccessor) this).recipeSketch$getRecipeBook().slotClicked(getHoveredSlot());
                return true;
            }
            if (recipeSketch$isOver(menu.getResultSlot(), event.x(), event.y()) && !recipeSketch$drawing
                    && !recipeSketch$sketch.isEmpty()) {
                recipeSketch$sketch.refresh(minecraft.player);
                RecipeSketch.Match match = recipeSketch$sketch.selected();
                boolean rightClick = event.button() == InputConstants.MOUSE_BUTTON_RIGHT;
                boolean directPlacement = event.button() == InputConstants.MOUSE_BUTTON_LEFT
                        || (rightClick && recipeSketch$sketch.matchCount() == 1);
                if (match != null && directPlacement) {
                    recipeSketch$placement = match.id();
                    recipeSketch$placementButton = event.button();
                    return true;
                }
                if (rightClick && recipeSketch$sketch.matchCount() > 1) {
                    Slot result = menu.getResultSlot();
                    recipeSketch$choices.open(minecraft.player, recipeSketch$sketch.matches(),
                            leftPos + result.x, topPos + result.y, width, height);
                    recipeSketch$captureChoiceButton(event);
                    setFocused(null);
                    return true;
                }
            }
        }
        recipeSketch$sketch.clear();
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if ((recipeSketch$choiceButtons & (1 << event.button())) != 0) {
            return true;
        }
        if (recipeSketch$drawing && event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            recipeSketch$traceTo(event.x(), event.y());
            return true;
        }
        return (recipeSketch$placement != null && event.button() == recipeSketch$placementButton)
                || super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        int button = 1 << event.button();
        if ((recipeSketch$choiceButtons & button) != 0) {
            recipeSketch$choiceButtons &= ~button;
            return true;
        }
        if (recipeSketch$drawing && event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            recipeSketch$traceTo(event.x(), event.y());
            recipeSketch$drawing = false;
            if (!recipeSketch$sketch.isEmpty()) {
                recipeSketch$sketch.refresh(minecraft.player);
            }
            return true;
        }
        if (recipeSketch$placement != null && event.button() == recipeSketch$placementButton) {
            if (recipeSketch$isOver(menu.getResultSlot(), event.x(), event.y())) {
                recipeSketch$place(recipeSketch$placement);
            }
            recipeSketch$placement = null;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (recipeSketch$choices.isOpen()) {
            if (scrollY != 0 && recipeSketch$canDraw()) {
                recipeSketch$choices.scroll(minecraft.player, scrollY < 0 ? 1 : -1);
            }
            return true;
        }
        if (scrollY != 0 && !recipeSketch$drawing && !recipeSketch$sketch.isEmpty() && recipeSketch$canDraw()
                && (recipeSketch$cellAt(mouseX, mouseY) >= 0 || recipeSketch$isOver(menu.getResultSlot(), mouseX, mouseY))) {
            recipeSketch$sketch.refresh(minecraft.player);
            if (recipeSketch$sketch.matchCount() > 1) {
                recipeSketch$sketch.cycle(scrollY < 0 ? 1 : -1);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE && recipeSketch$choices.isOpen()) {
            recipeSketch$choices.close();
            return true;
        }
        if (event.key() == InputConstants.KEY_ESCAPE && !recipeSketch$sketch.isEmpty() && !isInputCaptured()) {
            recipeSketch$sketch.clear();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (!recipeSketch$sketch.isEmpty()) {
            if (!recipeSketch$canDraw()) {
                recipeSketch$sketch.clear();
            } else if (!recipeSketch$drawing) {
                recipeSketch$sketch.refresh(minecraft.player);
            }
        }
        if (!recipeSketch$choices.isCurrent(recipeSketch$sketch.matches(), width, height)) {
            recipeSketch$choices.close();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        if (!recipeSketch$canDraw()) {
            return;
        }
        if (recipeSketch$choices.isOpen()) {
            graphics.nextStratum();
            recipeSketch$choices.render(graphics, font);
        } else if (!recipeSketch$drawing) {
            RecipeSketch.Match match = recipeSketch$sketch.selected();
            int mouseX = graphics.mouseX();
            int mouseY = graphics.mouseY();
            if (match != null && recipeSketch$isOver(menu.getResultSlot(), mouseX, mouseY)) {
                graphics.setTooltipForNextFrame(font, match.result(), mouseX, mouseY);
            }
        }
    }

    @Override
    protected void extractSlots(GuiGraphicsExtractor graphics) {
        super.extractSlots(graphics);
        if (recipeSketch$sketch.isEmpty() || !recipeSketch$canDraw()) {
            return;
        }

        List<Slot> slots = menu.getInputGridSlots();
        for (int index = 0; index < slots.size(); index++) {
            if (recipeSketch$sketch.hasCell(index)) {
                Slot slot = slots.get(index);
                int x = leftPos + slot.x;
                int y = topPos + slot.y;
                graphics.fill(x, y, x + 16, y + 16, 0x80329980);
                graphics.outline(x, y, 16, 16, 0xFF66EACA);
            }
        }
        if (recipeSketch$drawing) {
            return;
        }

        Slot result = menu.getResultSlot();
        int x = leftPos + result.x;
        int y = topPos + result.y;
        RecipeSketch.Match match = recipeSketch$sketch.selected();
        if (match == null) {
            Component noMatch = Component.translatable("recipe_sketch.no_match");
            graphics.text(font, noMatch, x + 8 - font.width(noMatch) / 2, y + 23, 0xFF474747, false);
            return;
        }

        graphics.outline(x - 2, y - 2, 20, 20, 0xFF329980);
        graphics.fakeItem(match.result(), x, y);
        graphics.itemDecorations(font, match.result(), x, y);
        if (recipeSketch$sketch.matchCount() > 1) {
            String count = recipeSketch$sketch.selectionNumber() + " / " + recipeSketch$sketch.matchCount();
            graphics.text(font, count, x + 8 - font.width(count) / 2, y + 23, 0xFF474747, false);
        }
    }

    @Unique
    private void recipeSketch$captureChoiceButton(MouseButtonEvent event) {
        recipeSketch$choiceButtons |= 1 << event.button();
    }

    @Unique
    private void recipeSketch$place(RecipeDisplayId id) {
        if (!recipeSketch$canDraw() || recipeSketch$sketch.isEmpty()) {
            return;
        }
        recipeSketch$sketch.refresh(minecraft.player);
        if (recipeSketch$sketch.matches().stream().anyMatch(match -> match.id().equals(id))) {
            minecraft.gameMode.handlePlaceRecipe(menu.containerId, id, false);
            recipeSketch$sketch.clear();
        }
    }

    @Unique
    private boolean recipeSketch$canDraw() {
        RecipeBookComponent<?> book = ((RecipeBookScreenAccessor) this).recipeSketch$getRecipeBook();
        return minecraft.player != null && minecraft.player.containerMenu == menu && minecraft.gameMode != null
                && !minecraft.gameMode.isSpectator()
                && !(book.isWidthTooNarrow() && book.isVisible())
                && menu.getCarried().isEmpty() && !menu.getResultSlot().hasItem()
                && menu.getInputGridSlots().stream().noneMatch(Slot::hasItem);
    }

    @Unique
    private void recipeSketch$traceTo(double x, double y) {
        if (recipeSketch$sketch.isEmpty() || !recipeSketch$canDraw()) {
            recipeSketch$sketch.clear();
            return;
        }

        double dx = x - recipeSketch$lastX;
        double dy = y - recipeSketch$lastY;
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / 2));
        for (int step = 1; step <= steps; step++) {
            int cell = recipeSketch$cellAt(recipeSketch$lastX + dx * step / steps, recipeSketch$lastY + dy * step / steps);
            if (cell >= 0) {
                recipeSketch$sketch.mark(cell);
            }
        }
        recipeSketch$lastX = x;
        recipeSketch$lastY = y;
    }

    @Unique
    private int recipeSketch$cellAt(double mouseX, double mouseY) {
        List<Slot> slots = menu.getInputGridSlots();
        for (int index = 0; index < slots.size(); index++) {
            if (recipeSketch$isOver(slots.get(index), mouseX, mouseY)) {
                return index;
            }
        }
        return -1;
    }

    @Unique
    private boolean recipeSketch$isOver(Slot slot, double mouseX, double mouseY) {
        return isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY);
    }
}
