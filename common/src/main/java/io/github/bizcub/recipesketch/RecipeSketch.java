package io.github.bizcub.recipesketch;

import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class RecipeSketch {
    private static final int GRID_SIZE = 3;

    private int cells;
    private int selectedIndex;
    private List<Match> matches = List.of();
    private int inventoryRevision;
    private List<RecipeCollection> knownRecipes;

    public boolean isEmpty() {
        return cells == 0;
    }

    public boolean hasCell(int index) {
        return (cells & (1 << index)) != 0;
    }

    public void mark(int index) {
        cells |= 1 << index;
        knownRecipes = null;
    }

    public void clear() {
        cells = 0;
        selectedIndex = 0;
        matches = List.of();
        knownRecipes = null;
    }

    public void refresh(LocalPlayer player) {
        List<RecipeCollection> collections = player.getRecipeBook().getCollections();
        int revision = player.getInventory().getTimesChanged();
        if (collections == knownRecipes && revision == inventoryRevision) {
            return;
        }
        knownRecipes = collections;
        inventoryRevision = revision;

        Match previous = selected();
        int shape = normalize(cells);
        StackedItemContents contents = new StackedItemContents();
        player.getInventory().fillStackedContents(contents);
        ContextMap context = SlotDisplayContext.fromLevel(player.level());
        List<Match> found = new ArrayList<>();

        for (RecipeCollection collection : collections) {
            for (RecipeDisplayEntry entry : collection.getRecipes()) {
                if (entry.display() instanceof ShapedCraftingRecipeDisplay recipe
                        && matchesShape(recipe, shape) && entry.canCraft(contents)) {
                    ItemStack result = recipe.result().resolveForFirstStack(context);
                    if (!result.isEmpty()) {
                        found.add(new Match(entry, result));
                    }
                }
            }
        }

        found.sort(Comparator.comparingInt(match -> match.id().index()));
        matches = List.copyOf(found);
        selectedIndex = 0;
        if (previous != null) {
            for (int index = 0; index < matches.size(); index++) {
                if (matches.get(index).id().equals(previous.id())) {
                    selectedIndex = index;
                    break;
                }
            }
        }
    }

    public Match selected() {
        return matches.isEmpty() ? null : matches.get(selectedIndex);
    }

    public int selectionNumber() {
        return selectedIndex + 1;
    }

    public List<Match> matches() {
        return matches;
    }

    public int matchCount() {
        return matches.size();
    }

    public void cycle(int direction) {
        if (matches.size() > 1) {
            selectedIndex = Math.floorMod(selectedIndex + direction, matches.size());
        }
    }

    private static int normalize(int shape) {
        if (shape == 0) {
            return 0;
        }
        while ((shape & 0b111) == 0) {
            shape >>= GRID_SIZE;
        }
        while ((shape & 0b001001001) == 0) {
            shape >>= 1;
        }
        return shape;
    }

    private static boolean matchesShape(ShapedCraftingRecipeDisplay recipe, int shape) {
        int width = recipe.width();
        int height = recipe.height();
        List<SlotDisplay> ingredients = recipe.ingredients();
        if (width < 1 || height < 1 || width > GRID_SIZE || height > GRID_SIZE
                || ingredients.size() != width * height) {
            return false;
        }

        int original = 0;
        int mirrored = 0;
        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) {
                if (!(ingredients.get(row * width + column) instanceof SlotDisplay.Empty)) {
                    original |= 1 << (row * GRID_SIZE + column);
                    mirrored |= 1 << (row * GRID_SIZE + width - 1 - column);
                }
            }
        }
        return shape == normalize(original) || shape == normalize(mirrored);
    }

    public record Match(RecipeDisplayEntry entry, ItemStack result) {
        public RecipeDisplayId id() {
            return entry.id();
        }
    }
}
