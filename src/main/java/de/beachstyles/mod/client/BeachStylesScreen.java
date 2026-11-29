package de.beachstyles.mod.client;

import de.beachstyles.mod.BeachConfig;
import de.beachstyles.mod.BeachStylesClient;
import de.beachstyles.mod.MixApplier;
import de.beachstyles.mod.PackLibrary;
import de.beachstyles.mod.core.Category;
import de.beachstyles.mod.core.PackImporter;
import de.beachstyles.mod.core.PackInfo;
import de.beachstyles.mod.core.Preview;
import de.beachstyles.mod.core.Thumb;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The Beach Styles menu: clean, white, translucent.
 * Left: categories (icon, active pack, number of packs). Middle: grid of style cards with previews.
 * Right: detail panel with a big preview and the Apply button.
 * All clicks go through invisible vanilla buttons (robust across versions); everything visible is drawn here.
 */
public class BeachStylesScreen extends Screen {
    private static final Identifier LOGO = Identifier.of(BeachStylesClient.MOD_ID, "textures/gui/logo.png");

    // palette (ARGB)
    private static final int INK = 0xFF111827;
    private static final int MUTED = 0xFF4B5563;
    private static final int ACCENT = 0xFF0EA5E9;
    private static final int SAND = 0xFFF5C451;
    private static final int OK = 0xFF059669;
    private static final int ERR = 0xFFDC2626;
    private static final int THUMB_BG = 0xFF1B2433;

    private static final Category[] CATS = Category.values();
    private static final int IMPORT_TAB = CATS.length;
    private static final int CARD_GAP = 6;
    private static final int CARD_H = 66;
    private static final int CARD_THUMB_H = 50;

    private final Screen parent;
    private int tab = 0;
    private int page = 0;
    private int pages = 1;
    private boolean busy = false;
    private Text status = Text.empty();
    private int statusColor = MUTED;
    private final List<Text> importLog = new ArrayList<>();

    // layout
    private int px, py, pw, ph, sideW, detailW, detailX, rowH, gridX, gridW, gridTop, top, bottom;
    private int cols, cardW, perPage;

    public BeachStylesScreen(Screen parent) {
        super(Text.translatable("beachstyles.title"));
        this.parent = parent;
    }

    // ------------------------------------------------------------------ layout & widgets

    @Override
    protected void init() {
        PackLibrary.refresh();
        Preview.clearCache();
        pw = Math.min(560, width - 16);
        ph = Math.min(320, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        sideW = 124;
        detailW = 124;
        detailX = px + pw - detailW - 8;
        rowH = Math.max(16, Math.min(30, (ph - 100) / (CATS.length + 1)));
        top = py + 46;
        bottom = py + ph - 38;
        gridX = px + sideW + 12;
        gridW = detailX - 10 - gridX;
        gridTop = top + 28;
        cols = Math.max(2, gridW / 82);
        cardW = (gridW - (cols - 1) * CARD_GAP) / cols;
        int rows = Math.max(1, (bottom - gridTop - 16) / (CARD_H + CARD_GAP));
        perPage = cols * rows;

        // sidebar
        for (int i = 0; i <= CATS.length; i++) {
            final int idx = i;
            hit(px + 8, sideY(i), sideW - 8, rowH - 2, () -> {
                tab = idx;
                page = 0;
                clearAndInit();
            });
        }

        // style cards
        if (tab < IMPORT_TAB) {
            Category cat = CATS[tab];
            List<PackInfo> list = PackLibrary.forCategory(cat);
            int total = list.size() + 1; // + default
            pages = Math.max(1, (total + perPage - 1) / perPage);
            page = Math.min(page, pages - 1);
            for (int s = 0; s < perPage; s++) {
                int item = page * perPage + s;
                if (item >= total) break;
                final String id = item == 0 ? null : list.get(item - 1).id;
                int[] r = cardRect(s);
                hit(r[0], r[1], cardW, CARD_H, () -> {
                    BeachConfig.set(cat, id);
                    setStatus(Text.translatable("beachstyles.status.saved"), MUTED);
                });
            }
            if (pages > 1) {
                hit(gridX + gridW - 44, bottom - 14, 20, 14, () -> {
                    page = Math.max(0, page - 1);
                    clearAndInit();
                });
                hit(gridX + gridW - 20, bottom - 14, 20, 14, () -> {
                    page = Math.min(pages - 1, page + 1);
                    clearAndInit();
                });
            }
        } else {
            pages = 1;
        }

        // detail panel: apply button
        hit(detailX + 8, bottom - 24, detailW - 16, 22, this::apply);

        // header: logo toggle
        hit(px + pw - 150, py + 24, 140, 12, () -> BeachConfig.setShowLogo(!BeachConfig.showLogo()));

        // footer (4 buttons)
        int fy = py + ph - 28;
        int bw = (pw - 16 - 6 * 3) / 4;
        for (int i = 0; i < 4; i++) {
            final int k = i;
            hit(px + 8 + i * (bw + 6), fy, bw, 20, () -> footer(k));
        }
    }

    private int[] cardRect(int slot) {
        int c = slot % cols, r = slot / cols;
        return new int[]{gridX + c * (cardW + CARD_GAP), gridTop + r * (CARD_H + CARD_GAP)};
    }

    private void footer(int k) {
        switch (k) {
            case 0 -> {
                BeachConfig.resetAll();
                setStatus(Text.translatable("beachstyles.status.reset"), MUTED);
            }
            case 1 -> Util.getOperatingSystem().open(BeachConfig.packsDir().toUri());
            case 2 -> {
                clearAndInit();
                setStatus(Text.translatable("beachstyles.status.rescanned", PackLibrary.packs().size()), MUTED);
            }
            default -> close();
        }
    }

    private int sideY(int i) {
        return py + 44 + i * rowH + (i == CATS.length ? 8 : 0);
    }

    private void hit(int x, int y, int w, int h, Runnable action) {
        ButtonWidget b = ButtonWidget.builder(Text.empty(), btn -> action.run()).dimensions(x, y, w, h).build();
        b.setAlpha(0f); // invisible: we draw everything ourselves
        addDrawableChild(b);
    }

    private void setStatus(Text t, int color) {
        status = t;
        statusColor = color;
    }

    // ------------------------------------------------------------------ actions

    private void apply() {
        if (busy) return;
        busy = true;
        setStatus(Text.translatable("beachstyles.status.building"), MUTED);
        MinecraftClient mc = MinecraftClient.getInstance();
        CompletableFuture.supplyAsync(() -> {
            try {
                return MixApplier.build();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }).whenComplete((n, err) -> mc.execute(() -> {
            busy = false;
            if (err != null) {
                setStatus(Text.translatable("beachstyles.status.error"), ERR);
                return;
            }
            if (MixApplier.enableAndReload(mc)) {
                setStatus(Text.translatable("beachstyles.status.applied", n), OK);
            } else {
                setStatus(Text.translatable("beachstyles.status.error"), ERR);
            }
        }));
    }

    /** Drag & drop of a pack onto the window. */
    public void onFilesDropped(List<Path> paths) {
        tab = IMPORT_TAB;
        page = 0;
        setStatus(Text.translatable("beachstyles.status.importing"), MUTED);
        MinecraftClient mc = MinecraftClient.getInstance();
        CompletableFuture.supplyAsync(() -> PackImporter.importAll(paths, BeachConfig.packsDir()))
                .whenComplete((res, err) -> mc.execute(() -> {
                    importLog.clear();
                    if (res != null) {
                        for (PackImporter.Entry e : res) {
                            if (e.ok()) {
                                StringBuilder sb = new StringBuilder();
                                for (Category c : e.categories()) {
                                    if (sb.length() > 0) sb.append(", ");
                                    sb.append(Text.translatable("beachstyles.category." + c.key).getString());
                                }
                                importLog.add(Text.literal("+ " + e.name() + "  ->  " + sb).formatted(Formatting.DARK_GREEN));
                            } else {
                                importLog.add(Text.literal("x " + e.name() + "  (" + e.error() + ")").formatted(Formatting.DARK_RED));
                            }
                        }
                    }
                    setStatus(Text.translatable("beachstyles.status.imported"), OK);
                    clearAndInit(); // re-scans packs
                }));
    }

    /** Mouse wheel flips pages. */
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (tab < IMPORT_TAB && pages > 1 && vertical != 0) {
            int np = Math.max(0, Math.min(pages - 1, page + (vertical < 0 ? 1 : -1)));
            if (np != page) {
                page = np;
                clearAndInit();
            }
            return true;
        }
        return false;
    }

    @Override
    public void close() {
        MinecraftClient.getInstance().setScreen(parent);
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta); // blurred background + invisible buttons

        // glass panel
        roundRect(ctx, px - 1, py - 1, px + pw + 1, py + ph + 1, 0x66FFFFFF);
        roundRect(ctx, px, py, px + pw, py + ph, 0xB8FFFFFF);
        roundRect(ctx, px + 6, py + 42, px + sideW + 2, py + ph - 38, 0x55FFFFFF);
        roundRect(ctx, detailX, py + 42, detailX + detailW, py + ph - 38, 0x55FFFFFF);

        drawHeader(ctx, mx, my);
        drawSidebar(ctx, mx, my);
        if (tab < IMPORT_TAB) drawCategory(ctx, mx, my);
        else drawImport(ctx, mx, my);
        drawFooter(ctx, mx, my);
    }

    private void drawHeader(DrawContext ctx, int mx, int my) {
        roundRect(ctx, px + 10, py + 8, px + 38, py + 36, ACCENT);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO, px + 14, py + 12, 0f, 0f, 20, 20, 128, 128, 128, 128);
        ctx.drawText(textRenderer, Text.literal("Beach Styles").formatted(Formatting.BOLD), px + 46, py + 11, INK, false);
        ctx.drawText(textRenderer, Text.translatable("beachstyles.subtitle"), px + 46, py + 23, MUTED, false);

        Text st = status;
        ctx.drawText(textRenderer, st, px + pw - 10 - textRenderer.getWidth(st), py + 11, statusColor, false);

        Text logoTxt = Text.translatable(BeachConfig.showLogo() ? "beachstyles.logo.on" : "beachstyles.logo.off");
        int lw = textRenderer.getWidth(logoTxt);
        boolean hover = in(mx, my, px + pw - 150, py + 24, 140, 12);
        ctx.drawText(textRenderer, logoTxt, px + pw - 10 - lw, py + 26, hover ? ACCENT : MUTED, false);
    }

    private void drawSidebar(DrawContext ctx, int mx, int my) {
        for (int i = 0; i <= CATS.length; i++) {
            int y = sideY(i);
            int h = rowH - 2;
            boolean sel = i == tab;
            boolean hover = in(mx, my, px + 8, y, sideW - 8, h);
            if (sel) roundRect(ctx, px + 8, y, px + sideW, y + h, ACCENT);
            else if (hover) roundRect(ctx, px + 8, y, px + sideW, y + h, 0x22000000);
            int fg = sel ? 0xFFFFFFFF : INK;
            int fg2 = sel ? 0xCCFFFFFF : MUTED;

            if (i == CATS.length) {
                ctx.drawText(textRenderer, Text.translatable("beachstyles.category.import").formatted(Formatting.BOLD),
                        px + 16, y + (h - 8) / 2, fg, false);
                continue;
            }
            Category cat = CATS[i];
            boolean twoLines = h >= 24;

            // icon: preview of the active pack (dark tile = vanilla)
            int ix = px + 12, iy = y + (h - 18) / 2;
            ctx.fill(ix, iy, ix + 18, iy + 18, sel ? 0x55000000 : THUMB_BG);
            PackInfo active = findPack(BeachConfig.get(cat));
            if (active != null) {
                Thumb t = Preview.get(active, cat, 16);
                if (t != null) drawThumb(ctx, t, ix + 1, iy + 1, 16, 16);
            }

            int tx = px + 34;
            Text name = Text.translatable("beachstyles.category." + cat.key);
            ctx.drawText(textRenderer, name.copy().formatted(Formatting.BOLD), tx, twoLines ? y + 4 : y + (h - 8) / 2, fg, false);
            if (twoLines) {
                String subText = active == null ? Text.translatable("beachstyles.vanilla").getString() : active.displayName;
                ctx.drawText(textRenderer, textRenderer.trimToWidth(subText, sideW - 34 - 24), tx, y + 14, fg2, false);
            }
            String cnt = Integer.toString(PackLibrary.forCategory(cat).size());
            ctx.drawText(textRenderer, cnt, px + sideW - 6 - textRenderer.getWidth(cnt), y + (h - 8) / 2, fg2, false);
        }
    }

    private void drawCategory(DrawContext ctx, int mx, int my) {
        Category cat = CATS[tab];
        List<PackInfo> list = PackLibrary.forCategory(cat);
        int total = list.size() + 1;
        String selected = BeachConfig.get(cat);

        ctx.drawText(textRenderer, Text.translatable("beachstyles.category." + cat.key).formatted(Formatting.BOLD),
                gridX, top, INK, false);
        ctx.drawText(textRenderer, Text.translatable("beachstyles.styles", list.size() + 1), gridX, top + 12, MUTED, false);

        int hoverItem = -1;
        for (int s = 0; s < perPage; s++) {
            int item = page * perPage + s;
            if (item >= total) break;
            int[] r = cardRect(s);
            PackInfo p = item == 0 ? null : list.get(item - 1);
            boolean isSel = p == null ? selected == null : p.id.equals(selected);
            boolean hover = in(mx, my, r[0], r[1], cardW, CARD_H);
            if (hover) hoverItem = item;

            roundRect(ctx, r[0], r[1], r[0] + cardW, r[1] + CARD_H, isSel ? 0xFFFFFFFF : hover ? 0xCCFFFFFF : 0x88FFFFFF);
            ctx.fill(r[0] + 2, r[1] + 2, r[0] + cardW - 2, r[1] + 2 + CARD_THUMB_H - 2, THUMB_BG);
            drawCardPreview(ctx, p, cat, r[0] + 2, r[1] + 2, cardW - 4, CARD_THUMB_H - 2, 24);
            if (isSel) {
                outline(ctx, r[0], r[1], r[0] + cardW, r[1] + CARD_H, ACCENT);
                ctx.fill(r[0] + 5, r[1] + 5, r[0] + 10, r[1] + 10, 0xFF34D399); // active marker
            }
            Text name = p == null ? Text.translatable("beachstyles.vanilla") : Text.literal(p.displayName);
            String nm = textRenderer.trimToWidth(name.getString(), cardW - 6);
            ctx.drawText(textRenderer, nm, r[0] + (cardW - textRenderer.getWidth(nm)) / 2, r[1] + CARD_THUMB_H + 3, INK, false);
        }

        if (list.isEmpty()) {
            ctx.drawText(textRenderer, Text.translatable("beachstyles.none"), gridX, gridTop + CARD_H + 12, MUTED, false);
        }
        if (pages > 1) {
            ctx.drawText(textRenderer, (page + 1) + " / " + pages, gridX, bottom - 11, MUTED, false);
            arrow(ctx, gridX + gridW - 44, bottom - 14, "<", in(mx, my, gridX + gridW - 44, bottom - 14, 20, 14));
            arrow(ctx, gridX + gridW - 20, bottom - 14, ">", in(mx, my, gridX + gridW - 20, bottom - 14, 20, 14));
        }

        // detail panel: hovered card, otherwise the active one
        int shown = hoverItem;
        if (shown < 0) {
            shown = 0;
            if (selected != null) for (int i = 0; i < list.size(); i++) if (list.get(i).id.equals(selected)) shown = i + 1;
        }
        PackInfo dp = shown == 0 ? null : list.get(shown - 1);
        drawDetail(ctx, mx, my, cat, dp, selected);
    }

    private void drawDetail(DrawContext ctx, int mx, int my, Category cat, PackInfo p, String selected) {
        int dx = detailX + 8, dw = detailW - 16;
        int box = Math.max(48, Math.min(Math.min(dw, 100), bottom - 24 - top - 58)); // shrinks on small windows
        int bx = dx + (dw - box) / 2;
        ctx.fill(bx, top, bx + box, top + box, THUMB_BG);
        drawCardPreview(ctx, p, cat, bx, top, box, box, 32);

        int y = top + box + 8;
        Text name = p == null ? Text.translatable("beachstyles.vanilla") : Text.literal(p.displayName);
        ctx.drawText(textRenderer, textRenderer.trimToWidth(name.getString(), dw), dx, y, INK, false);
        y += 12;
        if (p != null) {
            String src = p.id.startsWith("resourcepacks/")
                    ? Text.translatable("beachstyles.source.rp").getString()
                    : Text.translatable("beachstyles.source.packs").getString();
            ctx.drawText(textRenderer, textRenderer.trimToWidth(src, dw), dx, y, MUTED, false);
            y += 11;
            ctx.drawText(textRenderer, Text.translatable("beachstyles.files", p.count(cat)), dx, y, MUTED, false);
            y += 11;
        } else {
            ctx.drawText(textRenderer, textRenderer.trimToWidth(Text.translatable("beachstyles.default.sub").getString(), dw),
                    dx, y, MUTED, false);
            y += 11;
        }
        PackInfo now = findPack(selected);
        String nowName = now == null ? Text.translatable("beachstyles.vanilla").getString() : now.displayName;
        ctx.drawText(textRenderer, textRenderer.trimToWidth(Text.translatable("beachstyles.now", nowName).getString(), dw),
                dx, y, ACCENT, false);

        drawApply(ctx, mx, my);
    }

    private void drawApply(DrawContext ctx, int mx, int my) {
        int x = detailX + 8, y = bottom - 24, w = detailW - 16;
        boolean hover = in(mx, my, x, y, w, 22);
        roundRect(ctx, x, y, x + w, y + 22, busy ? 0xFF7DD3FC : hover ? 0xFF0284C7 : ACCENT);
        Text t = Text.translatable("beachstyles.btn.apply");
        ctx.drawText(textRenderer, t, x + (w - textRenderer.getWidth(t)) / 2, y + 7, 0xFFFFFFFF, false);
    }

    private void drawImport(DrawContext ctx, int mx, int my) {
        ctx.drawText(textRenderer, Text.translatable("beachstyles.category.import").formatted(Formatting.BOLD), gridX, top, INK, false);
        ctx.drawText(textRenderer, Text.translatable("beachstyles.import.sub"), gridX, top + 12, MUTED, false);

        int zy = gridTop;
        int zh = Math.min(86, Math.max(40, (bottom - zy) / 2));
        roundRect(ctx, gridX, zy, gridX + gridW, zy + zh, 0x55FFFFFF);
        dashed(ctx, gridX, zy, gridX + gridW, zy + zh, ACCENT);
        Text t1 = Text.translatable("beachstyles.drop");
        Text t2 = Text.translatable("beachstyles.drop.sub");
        ctx.drawText(textRenderer, t1, gridX + (gridW - textRenderer.getWidth(t1)) / 2, zy + zh / 2 - 10, INK, false);
        String s2 = textRenderer.trimToWidth(t2.getString(), gridW - 8);
        ctx.drawText(textRenderer, s2, gridX + (gridW - textRenderer.getWidth(s2)) / 2, zy + zh / 2 + 4, MUTED, false);

        int ly = zy + zh + 10;
        int maxLines = Math.max(1, (bottom - ly) / 11);
        for (int i = 0; i < Math.min(maxLines, importLog.size()); i++) {
            Text line = importLog.get(i);
            String s = textRenderer.trimToWidth(line.getString(), gridW);
            ctx.drawText(textRenderer, Text.literal(s).setStyle(line.getStyle()), gridX, ly + i * 11, 0xFFFFFFFF, false);
        }
        if (importLog.isEmpty()) {
            ctx.drawText(textRenderer, Text.translatable("beachstyles.import.count", PackLibrary.packs().size()),
                    gridX, ly, MUTED, false);
        }

        // detail panel: how it works
        List<OrderedText> lines = textRenderer.wrapLines(Text.translatable("beachstyles.import.help"), detailW - 16);
        int y = top;
        for (OrderedText l : lines) {
            if (y > bottom - 34) break;
            ctx.drawText(textRenderer, l, detailX + 8, y, MUTED, false);
            y += 11;
        }
        drawApply(ctx, mx, my);
    }

    private void drawFooter(DrawContext ctx, int mx, int my) {
        int fy = py + ph - 28;
        int bw = (pw - 16 - 6 * 3) / 4;
        String[] keys = {"reset", "folder", "rescan", "close"};
        for (int i = 0; i < 4; i++) {
            int x = px + 8 + i * (bw + 6);
            boolean hover = in(mx, my, x, fy, bw, 20);
            roundRect(ctx, x, fy, x + bw, fy + 20, hover ? 0xCCFFFFFF : 0x88FFFFFF);
            Text t = Text.translatable("beachstyles.btn." + keys[i]);
            ctx.drawText(textRenderer, t, x + (bw - textRenderer.getWidth(t)) / 2, fy + 6, INK, false);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static PackInfo findPack(String id) {
        if (id == null) return null;
        for (PackInfo p : PackLibrary.packs()) if (p.id.equals(id)) return p;
        return null;
    }

    /** Draws the preview of a pack for a category inside the given box (or "Vanilla" if p == null). */
    private void drawCardPreview(DrawContext ctx, PackInfo p, Category cat, int bx, int by, int bw, int bh, int maxG) {
        if (p == null) {
            Text v = Text.translatable("beachstyles.vanilla");
            ctx.drawText(textRenderer, v, bx + (bw - textRenderer.getWidth(v)) / 2, by + bh / 2 - 4, 0xFF9CA3AF, false);
            return;
        }
        Thumb t = Preview.get(p, cat, maxG);
        if (t != null) drawThumb(ctx, t, bx, by, bw, bh);
    }

    private void drawThumb(DrawContext ctx, Thumb t, int bx, int by, int bw, int bh) {
        int s = Math.max(1, Math.min(bw / t.w, bh / t.h));
        int ox = bx + (bw - t.w * s) / 2, oy = by + (bh - t.h * s) / 2;
        int[] r = t.runs;
        for (int i = 0; i < r.length; i += 4) {
            ctx.fill(ox + r[i] * s, oy + r[i + 1] * s, ox + (r[i] + r[i + 2]) * s, oy + (r[i + 1] + 1) * s, r[i + 3]);
        }
    }

    private void arrow(DrawContext ctx, int x, int y, String s, boolean hover) {
        roundRect(ctx, x, y, x + 20, y + 14, hover ? 0xCCFFFFFF : 0x88FFFFFF);
        ctx.drawText(textRenderer, s, x + 10 - textRenderer.getWidth(s) / 2, y + 3, INK, false);
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Rectangle with softly cut corners. */
    private static void roundRect(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
        ctx.fill(x1 + 2, y1, x2 - 2, y2, color);
        ctx.fill(x1, y1 + 2, x2, y2 - 2, color);
        ctx.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, color);
    }

    private static void outline(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
        ctx.fill(x1 + 2, y1, x2 - 2, y1 + 1, color);
        ctx.fill(x1 + 2, y2 - 1, x2 - 2, y2, color);
        ctx.fill(x1, y1 + 2, x1 + 1, y2 - 2, color);
        ctx.fill(x2 - 1, y1 + 2, x2, y2 - 2, color);
    }

    private static void dashed(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
        for (int x = x1 + 4; x < x2 - 6; x += 8) {
            ctx.fill(x, y1, x + 4, y1 + 1, color);
            ctx.fill(x, y2 - 1, x + 4, y2, color);
        }
        for (int y = y1 + 4; y < y2 - 6; y += 8) {
            ctx.fill(x1, y, x1 + 1, y + 4, color);
            ctx.fill(x2 - 1, y, x2, y + 4, color);
        }
    }
}
