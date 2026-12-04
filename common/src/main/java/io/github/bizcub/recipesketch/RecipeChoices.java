package io.github.bizcub.recipesketch;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeButton;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.gui.screens.recipebook.SlotSelectTime;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

import java.util.List;

public final class RecipeChoices {
    private static final int COLUMNS = 4;
    private static final int TILE_STEP = 25;
    private static final int PAGE_SIZE = 16;

    private final SlotSelectTime slotSelectTime = () -> (int) (Util.getMillis() / 1500);
    private RecipeDisplayId clickedRecipe;
    private final RecipeBookComponent.RecipePlacer recipePlacer = (collection, id, craftAll) -> clickedRecipe = id;
    private final OverlayRecipeComponent overlay = new OverlayRecipeComponent(slotSelectTime, false, recipePlacer);
    private List<RecipeSketch.Match> matches = List.of();
    private List<RecipeSketch.Match> visibleMatches = List.of();
    private int anchorX;
    private int anchorY;
    private int screenWidth;
    private int screenHeight;
    private int page;
    private int x;
    private int y;
    private int panelWidth;
    private int panelHeight;

    public boolean isOpen() {
        return overlay.isVisible();
    }

    public boolean isCurrent(List<RecipeSketch.Match> matches, int width, int height) {
        return this.matches == matches && screenWidth == width && screenHeight == height;
    }

    public void open(LocalPlayer player, List<RecipeSketch.Match> matches, int x, int y, int width, int height) {
        this.matches = matches;
        anchorX = x;
        anchorY = y;
        screenWidth = width;
        screenHeight = height;
        page = 0;
        showPage(player);
    }

    public void close() {
        overlay.setVisible(false);
        matches = List.of();
        visibleMatches = List.of();
    }

    public RecipeDisplayId click(MouseButtonEvent event, boolean doubleClick) {
        clickedRecipe = null;
        overlay.mouseClicked(event, doubleClick);
        return clickedRecipe;
    }

    public void scroll(LocalPlayer player, int direction) {
        int next = Math.clamp(page + direction, 0, pageCount() - 1);
        if (next != page) {
            page = next;
            showPage(player);
        }
    }

    public void render(GuiGraphicsExtractor graphics, Font font) {
        overlay.extractRenderState(graphics);
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        if (pageCount() > 1) {
            String counter = (page + 1) + " / " + pageCount();
            int center = x + panelWidth / 2;
            graphics.fill(x + 3, y + panelHeight - 2, x + panelWidth - 3, y + panelHeight + 10, 0xFF383838);
            graphics.text(font, counter, center - font.width(counter) / 2, y + panelHeight, 0xFFFFFFFF, false);
        }
        for (int index = 0; index < visibleMatches.size(); index++) {
            int tileX = x + 4 + index % COLUMNS * TILE_STEP;
            int tileY = y + 4 + index / COLUMNS * TILE_STEP;
            if (mouseX >= tileX && mouseX < tileX + 24 && mouseY >= tileY && mouseY < tileY + 24) {
                graphics.setTooltipForNextFrame(font, visibleMatches.get(index).result(), mouseX, mouseY);
                break;
            }
        }
    }

    private void showPage(LocalPlayer player) {
        int first = page * PAGE_SIZE;
        List<RecipeSketch.Match> choices = matches.subList(first, Math.min(first + PAGE_SIZE, matches.size()));
        RecipeCollection collection = new RecipeCollection(choices.stream().map(RecipeSketch.Match::entry).toList());
        StackedItemContents contents = new StackedItemContents();
        player.getInventory().fillStackedContents(contents);
        collection.selectRecipes(contents, display -> true);
        visibleMatches = choices.stream().filter(match -> collection.isCraftable(match.id())).toList();
        if (visibleMatches.isEmpty()) {
            close();
            return;
        }

        panelWidth = Math.min(visibleMatches.size(), COLUMNS) * TILE_STEP + 8;
        panelHeight = Math.ceilDiv(visibleMatches.size(), COLUMNS) * TILE_STEP + 8;
        int footerHeight = pageCount() > 1 ? 10 : 0;
        x = Math.clamp(anchorX - 4, 0, Math.max(0, screenWidth - panelWidth));
        y = Math.clamp(anchorY - 4, 0, Math.max(0, screenHeight - panelHeight - footerHeight));
        RecipeButton opener = new RecipeButton(slotSelectTime, recipePlacer, button -> false) {
            @Override
            public RecipeCollection getCollection() {
                return collection;
            }
        };
        opener.setPosition(x, y);
        overlay.init(opener, SlotDisplayContext.fromLevel(player.level()), true, x + panelWidth, y + 50);
    }

    private int pageCount() {
        return Math.ceilDiv(matches.size(), PAGE_SIZE);
    }
}
