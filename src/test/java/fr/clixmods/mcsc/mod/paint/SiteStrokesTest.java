/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.paint;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.clixmods.mcsc.mod.catalog.Rgb;
import fr.clixmods.mcsc.mod.project.History;
import fr.clixmods.mcsc.mod.project.LayerLabel;
import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.skin.Composite;
import fr.clixmods.mcsc.mod.skin.SkinModel;

/**
 * The same gestures as the site's own editor, byte for byte.
 *
 * <p>{@code paint/site-strokes.txt} was written by the site's {@code engine/editor.ts},
 * run under Node: sixty drawings of six random strokes each - every tool, size and mirror,
 * either shell protected, both models - over a patchwork of opaque, translucent and empty
 * texels, on a layer at 70 %. Each keeps a hash of the drawing and of the composed sheet.
 */
class SiteStrokesTest {
    private int seed;

    /** The generator the file was written with. */
    private int random(int bound) {
        this.seed = this.seed * 1103515245 + 12345 & 0x7FFFFFFF;
        return (this.seed >> 8) % bound;
    }

    private byte[] patchwork(int from) {
        this.seed = from;
        byte[] pixels = new byte[PaintLayer.BYTES];
        for (int block = 0; block < 256; block++) {
            int kind = random(6);
            byte[] color = {(byte) random(256), (byte) random(256), (byte) random(256),
                (byte) (kind == 0 ? 0 : kind == 1 ? 128 : 255)};
            for (int texel = 0; texel < 16 && kind != 0; texel++) {
                int x = block % 16 * 4 + texel % 4;
                int y = block / 16 * 4 + texel / 4;
                System.arraycopy(color, 0, pixels, (y * 64 + x) * 4, 4);
            }
        }
        return pixels;
    }

    private static int hash(byte[] pixels) {
        int hash = 0;
        for (byte value : pixels) {
            hash = hash * 31 + (value & 0xFF);
        }
        return hash;
    }

    @Test
    void everyStrokeLeavesWhatTheSiteLeaves() throws IOException {
        List<String> lines;
        try (InputStream stream = getClass().getResourceAsStream("/paint/site-strokes.txt")) {
            lines = new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        }
        int drawings = 0;
        for (int at = 0; at < lines.size(); at += 7) {
            String[] head = lines.get(at).split(" ");
            SkinProject project = new SkinProject();
            project.startFrom(PaintLayer.imported(patchwork(Integer.parseInt(head[3]))),
                    "1".equals(head[2]) ? SkinModel.SLIM : SkinModel.WIDE);
            PaintLayer drawing = PaintLayer.empty(new LayerLabel("Drawing", "", 0, 0));
            drawing.setOpacity(70);
            project.addOnTop(drawing);
            Stroke stroke = new Stroke(project, new History(project), (category, index) -> null,
                    () -> Composite.of(project, (category, index) -> null));

            for (String line : lines.subList(at + 1, at + 7)) {
                play(stroke, project, line.split(" "));
            }

            assertEquals(Integer.parseInt(head[4]), hash(drawing.pixels()), "the drawing of " + lines.get(at));
            assertEquals(Integer.parseInt(head[5]), hash(Composite.of(project, (category, index) -> null)),
                    "the sheet of " + lines.get(at));
            drawings++;
        }
        assertEquals(60, drawings);
    }

    private static void play(Stroke stroke, SkinProject project, String[] line) {
        Brush brush = new Brush();
        brush.take(switch (line[0]) {
            case "rect" -> PaintTool.RECTANGLE;
            default -> PaintTool.valueOf(line[0].toUpperCase(java.util.Locale.ROOT));
        });
        brush.setColor(Rgb.parse(line[1]).getAsInt());
        brush.setSize(Integer.parseInt(line[2]));
        brush.setMirror("1".equals(line[3]));
        if (!"-".equals(line[5])) {
            brush.toggleOnly("over".equals(line[5]) ? SkinShell.OUTER : SkinShell.INNER);
        }
        String[] points = line[6].split(",");
        int x = Integer.parseInt(points[0]);
        int y = Integer.parseInt(points[1]);
        if (!brush.mayPaint(x, y, project.isSlim())) {
            return;
        }
        stroke.begin(brush, "1".equals(line[4]), x, y);
        for (int next = 2; next < points.length; next += 2) {
            stroke.moveTo(Integer.parseInt(points[next]), Integer.parseInt(points[next + 1]));
        }
        stroke.end();
    }
}
