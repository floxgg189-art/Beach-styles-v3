package de.beachstyles.mod.core;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * A tiny pixel-art preview of a texture, stored as horizontal color runs so the menu can draw it
 * with a few fill() calls (no GPU texture upload needed).
 */
public final class Thumb {
    public final int w, h;
    /** x, y, length, argb per run */
    public final int[] runs;

    private Thumb(int w, int h, int[] runs) {
        this.w = w;
        this.h = h;
        this.runs = runs;
    }

    /** @param maxG largest allowed edge in pixels (bigger textures are averaged down) */
    public static Thumb load(byte[] png, int maxG) {
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
            if (img == null) return null;
            int w = img.getWidth(), h = img.getHeight();
            if (h > w && h % w == 0) h = w; // animated strip: use the first frame
            int m = Math.max(w, h);
            int gw = m <= maxG ? w : Math.max(1, w * maxG / m);
            int gh = m <= maxG ? h : Math.max(1, h * maxG / m);

            int[][] px = new int[gh][gw];
            for (int y = 0; y < gh; y++) {
                int y0 = y * h / gh, y1 = Math.max(y0 + 1, (y + 1) * h / gh);
                for (int x = 0; x < gw; x++) {
                    int x0 = x * w / gw, x1 = Math.max(x0 + 1, (x + 1) * w / gw);
                    long a = 0, r = 0, g = 0, b = 0;
                    for (int sy = y0; sy < y1; sy++) {
                        for (int sx = x0; sx < x1; sx++) {
                            int p = img.getRGB(sx, sy);
                            int pa = p >>> 24;
                            a += pa;
                            r += (long) ((p >> 16) & 255) * pa;
                            g += (long) ((p >> 8) & 255) * pa;
                            b += (long) (p & 255) * pa;
                        }
                    }
                    int n = (y1 - y0) * (x1 - x0);
                    if (a == 0) {
                        px[y][x] = 0;
                    } else {
                        int oa = (int) (a / n);
                        px[y][x] = (oa << 24) | ((int) (r / a) << 16) | ((int) (g / a) << 8) | (int) (b / a);
                    }
                }
            }

            List<Integer> runs = new ArrayList<>();
            for (int y = 0; y < gh; y++) {
                int x = 0;
                while (x < gw) {
                    int c = px[y][x];
                    if ((c >>> 24) < 8) {
                        x++;
                        continue;
                    }
                    int e = x + 1;
                    while (e < gw && px[y][e] == c) e++;
                    runs.add(x);
                    runs.add(y);
                    runs.add(e - x);
                    runs.add(c);
                    x = e;
                }
            }
            int[] arr = new int[runs.size()];
            for (int i = 0; i < arr.length; i++) arr[i] = runs.get(i);
            return new Thumb(gw, gh, arr);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}
