package com.spendwise.gui;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;

/** Cool, opaque versions of the existing hand-painted icons for Looking Glass. */
final class CrystalIcons {
    private CrystalIcons() { }

    static BufferedImage tint(Image original, String path) {
        int w = original.getWidth(null), h = original.getHeight(null);
        BufferedImage source = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = source.createGraphics();
        g.drawImage(original, 0, 0, null);
        g.dispose();

        // These two crops contain a sliver of an adjacent illustration.
        if (!path.contains("/navigation/") && (path.endsWith("/Transactions.png") || path.endsWith("/Budgets.png"))) {
            source = source.getSubimage(54, 0, w - 54, h);
            w = source.getWidth();
        }

        boolean logo = path.endsWith("/spendwise-logo.png");
        boolean[] outside = logo ? null : outsidePixels(source);
        boolean key = path.endsWith("/Settings.png");
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int pixel = source.getRGB(x, y);
                int a = pixel >>> 24;
                if (a == 0) {
                    // Restore paper, house, and glass surfaces removed with the background.
                    if (!logo && !key && !outside[y * w + x]) {
                        result.setRGB(x, y, 0xFFF4F1FC);
                    }
                    continue;
                }

                int r = (pixel >> 16) & 255;
                int gr = (pixel >> 8) & 255;
                int b = pixel & 255;
                int light = (3 * r + 6 * gr + b) / 10;

                // Preserve the watercolour shading: dark lavender ink, blue midtones,
                // and pearl highlights. The original drawing remains recognisable.
                int[] ink = {62, 54, 91};
                int[] mid = b > r - 12 ? new int[]{127, 158, 193} : new int[]{160, 149, 192};
                int[] pearl = {250, 247, 255};
                int rr, gg, bb;
                if (light <= 155) {
                    rr = blend(ink[0], mid[0], light, 155);
                    gg = blend(ink[1], mid[1], light, 155);
                    bb = blend(ink[2], mid[2], light, 155);
                } else {
                    rr = blend(mid[0], pearl[0], light - 155, 100);
                    gg = blend(mid[1], pearl[1], light - 155, 100);
                    bb = blend(mid[2], pearl[2], light - 155, 100);
                }

                // Keep the logo text dark enough to read on the lavender sidebar.
                if (logo && x > w * .35 && light < 160) {
                    rr = blend(49, 104, light, 160);
                    gg = blend(43, 94, light, 160);
                    bb = blend(72, 134, light, 160);
                }
                result.setRGB(x, y, (a << 24) | (rr << 16) | (gg << 8) | bb);
            }
        }
        return result;
    }

    private static int blend(int from, int to, int n, int total) {
        return from + (to - from) * n / total;
    }

    // Mark transparent pixels connected to the outside; enclosed holes are different.
    private static boolean[] outsidePixels(BufferedImage image) {
        int w = image.getWidth(), h = image.getHeight();
        boolean[] seen = new boolean[w * h];
        int[] queue = new int[w * h];
        int tail = 0;
        for (int x = 0; x < w; x++) {
            tail = visit(image, x, 0, seen, queue, tail);
            tail = visit(image, x, h - 1, seen, queue, tail);
        }
        for (int y = 0; y < h; y++) {
            tail = visit(image, 0, y, seen, queue, tail);
            tail = visit(image, w - 1, y, seen, queue, tail);
        }
        for (int head = 0; head < tail; head++) {
            int x = queue[head] % w, y = queue[head] / w;
            if (x > 0) tail = visit(image, x - 1, y, seen, queue, tail);
            if (x < w - 1) tail = visit(image, x + 1, y, seen, queue, tail);
            if (y > 0) tail = visit(image, x, y - 1, seen, queue, tail);
            if (y < h - 1) tail = visit(image, x, y + 1, seen, queue, tail);
        }
        return seen;
    }

    private static int visit(BufferedImage image, int x, int y,
            boolean[] seen, int[] queue, int tail) {
        int index = y * image.getWidth() + x;
        if (!seen[index] && (image.getRGB(x, y) >>> 24) == 0) {
            seen[index] = true;
            queue[tail++] = index;
        }
        return tail;
    }
}
