package de.beachstyles.mod.client;

import de.beachstyles.mod.core.*;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.*;

public class BeachStylesScreen extends Screen {

    private static final Identifier LOGO_TEXTURE = Identifier.of("beachstyles", "textures/gui/logo.png");
    private static final int SIDEBAR_WIDTH = 132;
    private static final int HEADER_HEIGHT = 44;
    private static final int FOOTER_HEIGHT = 36;

    private final Screen parent;
    private List<PackInfo> allPacks = new ArrayList<>();
    private List<PackInfo> filteredPacks = new ArrayList<>();
    private final Map<Category, PackInfo> selectedPacks = new EnumMap<>(Category.class);

    private Category activeCategory = Category.ALL;
    private TextFieldWidget searchBox;
    private int sidebarScroll = 0;
    private int gridScroll = 0;

    public BeachStylesScreen(Screen parent) {
        super(Text.literal("Beach Styles"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.allPacks = PackScanner.scanResourcePacks();

        this.searchBox = new TextFieldWidget(this.textRenderer, this.width - 184, 12, 170, 20, Text.literal("Suchen"));
        this.searchBox.setPlaceholder(Text.literal("Style suchen..."));
        this.searchBox.setChangedListener(s -> {
            this.gridScroll = 0;
            updateFilter();
        });
        this.addDrawableChild(this.searchBox);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Ordner neu laden"), btn -> {
            this.allPacks = PackScanner.scanResourcePacks();
            updateFilter();
        }).dimensions(12, this.height - 28, 108, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Auswahl leeren"), btn -> {
            this.selectedPacks.clear();
        }).dimensions(126, this.height - 28, 96, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("§bMix anwenden"), btn -> {
            PackMixer.applyMix(this.selectedPacks);
        }).dimensions(this.width - 196, this.height - 28, 104, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Schließen"), btn -> {
            if (this.client != null) this.client.setScreen(this.parent);
        }).dimensions(this.width - 86, this.height - 28, 74, 20).build());

        updateFilter();
    }

    private void updateFilter() {
        String query = this.searchBox != null ? this.searchBox.getText().toLowerCase().trim() : "";
        this.filteredPacks = this.allPacks.stream()
            .filter(p -> p.categories().contains(this.activeCategory))
            .filter(p -> query.isEmpty() || p.displayName().toLowerCase().contains(query))
            .toList();
    }

    private void drawBoxBorder(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y, x + 1, y + h, color);
        context.fill(x + w - 1, y, x + w, y + h, color);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0xE60B121C);
        context.fill(0, 0, this.width, HEADER_HEIGHT, 0xF2101B29);
        context.fill(0, HEADER_HEIGHT, SIDEBAR_WIDTH, this.height - FOOTER_HEIGHT, 0xEB0E1724);
        context.fill(0, this.height - FOOTER_HEIGHT, this.width, this.height, 0xF2101B29);

        context.fill(0, HEADER_HEIGHT - 1, this.width, HEADER_HEIGHT, 0xFF1F334D);
        context.fill(SIDEBAR_WIDTH - 1, HEADER_HEIGHT, SIDEBAR_WIDTH, this.height - FOOTER_HEIGHT, 0xFF1F334D);
        context.fill(0, this.height - FOOTER_HEIGHT, this.width, this.height - FOOTER_HEIGHT + 1, 0xFF1F334D);

        context.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO_TEXTURE, 12, 8, 0, 0, 28, 28, 28, 28);
        context.drawTextWithShadow(this.textRenderer, "§b§lBEACH STYLES", 46, 12, 0xFFFFFFFF);
        context.drawTextWithShadow(this.textRenderer, "§7" + selectedPacks.size() + " Kategorien gewählt", 46, 24, 0xFF94A3B8);

        Category[] cats = Category.values();
        int catItemH = 22;
        int sidebarTop = HEADER_HEIGHT + 6;
        int sidebarBottom = this.height - FOOTER_HEIGHT - 6;

        for (int i = sidebarScroll; i < cats.length; i++) {
            int y = sidebarTop + (i - sidebarScroll) * catItemH;
            if (y + catItemH > sidebarBottom) break;

            Category cat = cats[i];
            boolean isActive = cat == this.activeCategory;
            boolean hasSelection = this.selectedPacks.containsKey(cat);
            boolean hovered = mouseX >= 6 && mouseX <= SIDEBAR_WIDTH - 6 && mouseY >= y && mouseY <= y + catItemH - 2;

            int bg = isActive ? 0xFF1A4B6E : (hovered ? 0xAA182B42 : 0x00000000);
            if (bg != 0) {
                context.fill(6, y, SIDEBAR_WIDTH - 6, y + catItemH - 2, bg);
            }
            if (isActive) {
                context.fill(6, y, 9, y + catItemH - 2, 0xFF38BDF8);
            }

            String label = cat.getDisplayName();
            if (hasSelection) label = "§a• §f" + label;
            context.drawTextWithShadow(this.textRenderer, label, 14, y + 6, isActive ? 0xFFFFFFFF : 0xFFCBD5E1);
        }

        int gridLeft = SIDEBAR_WIDTH + 12;
        int gridRight = this.width - 12;
        int gridTop = HEADER_HEIGHT + 10;
        int gridBottom = this.height - FOOTER_HEIGHT - 10;
        int cardW = 118;
        int cardH = 104;
        int gap = 8;
        int cols = Math.max(1, (gridRight - gridLeft + gap) / (cardW + gap));

        for (int i = gridScroll * cols; i < filteredPacks.size(); i++) {
            int idx = i - (gridScroll * cols);
            int col = idx % cols;
            int row = idx / cols;
            int x = gridLeft + col * (cardW + gap);
            int y = gridTop + row * (cardH + gap);

            if (y + cardH > gridBottom) break;

            PackInfo pack = filteredPacks.get(i);
            boolean selected = pack.equals(selectedPacks.get(activeCategory));
            boolean hovered = mouseX >= x && mouseX <= x + cardW && mouseY >= y && mouseY <= y + cardH;

            int bg = selected ? 0xFF164363 : (hovered ? 0xCC18293E : 0xB0111D2C);
            int border = selected ? 0xFF38BDF8 : (hovered ? 0xFF33557A : 0xFF1E324A);

            context.fill(x, y, x + cardW, y + cardH, bg);
            drawBoxBorder(context, x, y, cardW, cardH, border);

            int iconSize = 54;
            int iconX = x + (cardW - iconSize) / 2;
            context.drawTexture(RenderPipelines.GUI_TEXTURED, pack.iconId(), iconX, y + 8, 0, 0, iconSize, iconSize, iconSize, iconSize);

            String title = this.textRenderer.trimToWidth(pack.displayName(), cardW - 12);
            context.drawCenteredTextWithShadow(this.textRenderer, title, x + cardW / 2, y + 68, 0xFFFFFFFF);
            context.drawCenteredTextWithShadow(this.textRenderer, selected ? "§b✔ Ausgewählt" : "§7Auswählen", x + cardW / 2, y + 83, 0xFF94A3B8);
        }

        if (filteredPacks.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer, "Keine Resourcepacks in dieser Kategorie gefunden.", (gridLeft + gridRight) / 2, (gridTop + gridBottom) / 2, 0xFF94A3B8);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();

        if (mouseX >= 6 && mouseX <= SIDEBAR_WIDTH - 6 && mouseY >= HEADER_HEIGHT + 6 && mouseY <= this.height - FOOTER_HEIGHT - 6) {
            Category[] cats = Category.values();
            int catItemH = 22;
            int index = sidebarScroll + (int) ((mouseY - (HEADER_HEIGHT + 6)) / catItemH);
            if (index >= 0 && index < cats.length) {
                this.activeCategory = cats[index];
                this.gridScroll = 0;
                updateFilter();
                return true;
            }
        }

        int gridLeft = SIDEBAR_WIDTH + 12;
        int gridRight = this.width - 12;
        int gridTop = HEADER_HEIGHT + 10;
        int gridBottom = this.height - FOOTER_HEIGHT - 10;
        int cardW = 118;
        int cardH = 104;
        int gap = 8;
        int cols = Math.max(1, (gridRight - gridLeft + gap) / (cardW + gap));

        for (int i = gridScroll * cols; i < filteredPacks.size(); i++) {
            int idx = i - (gridScroll * cols);
            int col = idx % cols;
            int row = idx / cols;
            int x = gridLeft + col * (cardW + gap);
            int y = gridTop + row * (cardH + gap);

            if (y + cardH > gridBottom) break;

            if (mouseX >= x && mouseX <= x + cardW && mouseY >= y && mouseY <= y + cardH) {
                PackInfo clicked = filteredPacks.get(i);
                if (clicked.equals(selectedPacks.get(activeCategory))) {
                    selectedPacks.remove(activeCategory);
                } else {
                    selectedPacks.put(activeCategory, clicked);
                }
                return true;
            }
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX < SIDEBAR_WIDTH) {
            int maxSidebarScroll = Math.max(0, Category.values().length - ((this.height - HEADER_HEIGHT - FOOTER_HEIGHT - 12) / 22));
            if (verticalAmount < 0 && sidebarScroll < maxSidebarScroll) sidebarScroll++;
            else if (verticalAmount > 0 && sidebarScroll > 0) sidebarScroll--;
            return true;
        } else {
            if (verticalAmount < 0) gridScroll++;
            else if (verticalAmount > 0 && gridScroll > 0) gridScroll--;
            return true;
        }
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent);
    }
}

