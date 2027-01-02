/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.companion;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * The colours a companion takes from the skin it stands on: the clothes' main colour for its
 * coat, a second one that stands out for its belly, the liveliest of what remains for its
 * horns, wings or lights. The skin tone is left out: bare arms must not make a flesh-coloured
 * dragon. The website's {@code skinColors}, to the digit.
 */
public final class SkinColors {
    private static final int SIZE = 64;
    private static final int EYE = 0x1C1A22;

    /** The parts as the texture lays them out: the two origins, then width, height and depth. */
    private enum Part {
        HEAD(0, 0, 32, 0, 8, 8, 8),
        BODY(16, 16, 16, 32, 8, 12, 4),
        RIGHT_ARM(40, 16, 40, 32, 4, 12, 4),
        LEFT_ARM(32, 48, 48, 48, 4, 12, 4),
        RIGHT_LEG(0, 16, 0, 32, 4, 12, 4),
        LEFT_LEG(16, 48, 0, 48, 4, 12, 4);

        private final int[] base;
        private final int[] over;
        private final int width;
        private final int height;
        private final int depth;

        Part(int baseU, int baseV, int overU, int overV, int width, int height, int depth) {
            this.base = new int[] {baseU, baseV};
            this.over = new int[] {overU, overV};
            this.width = width;
            this.height = height;
            this.depth = depth;
        }
    }

    private record Family(int[] color, int count) {
    }

    private SkinColors() {
    }

    /**
     * @param rgba a whole 64 by 64 straight-alpha RGBA sheet
     * @return a colour for each of {@link Companion#KEYS}
     */
    public static Map<String, Integer> of(byte[] rgba, boolean slim) {
        List<int[]> cheeks = new ArrayList<>();
        for (int y = 12; y < 15; y++) {
            for (int x = 9; x < 15; x++) {
                int at = (y * SIZE + x) * 4;
                if ((rgba[at + 3] & 0xFF) > 127) {
                    cheeks.add(texel(rgba, at));
                }
            }
        }
        int[] flesh = cheeks.isEmpty() ? null : families(cheeks).get(0).color();
        // The same tint, from the shadow of a sleeve to the top of a hand.
        Predicate<int[]> notFlesh = color -> {
            if (flesh == null) {
                return true;
            }
            double ratio = luma(color) / Math.max(1, luma(flesh));
            return ratio < 0.55 || ratio > 1.25
                    || Math.abs(color[0] / ratio - flesh[0]) + Math.abs(color[1] / ratio - flesh[1])
                    + Math.abs(color[2] / ratio - flesh[2]) >= 44;
        };

        List<int[]> clothes = new ArrayList<>();
        for (Part part : List.of(Part.BODY, Part.RIGHT_ARM, Part.LEFT_ARM, Part.RIGHT_LEG, Part.LEFT_LEG)) {
            for (CompanionModels.Face face : List.of(CompanionModels.Face.FRONT, CompanionModels.Face.RIGHT,
                    CompanionModels.Face.LEFT, CompanionModels.Face.BACK)) {
                seen(rgba, part, face, 0, 12, slim).stream().filter(notFlesh).forEach(clothes::add);
            }
        }
        List<int[]> head = new ArrayList<>();
        seen(rgba, Part.HEAD, CompanionModels.Face.TOP, 0, 8, slim).stream().filter(notFlesh).forEach(head::add);
        seen(rgba, Part.HEAD, CompanionModels.Face.BACK, 0, 8, slim).stream().filter(notFlesh).forEach(head::add);
        seen(rgba, Part.HEAD, CompanionModels.Face.FRONT, 0, 4, slim).stream().filter(notFlesh).forEach(head::add);

        List<Family> worn = families(clothes);
        List<Family> hair = families(head);
        List<Family> all = new ArrayList<>(worn);
        all.addAll(hair);
        all.removeIf(family -> family.count() < 6);

        int[] main = worn.stream().filter(family -> family.count() >= 6).findFirst().map(Family::color)
                .orElse(!hair.isEmpty() ? hair.get(0).color() : flesh != null ? flesh : new int[] {140, 140, 150});
        if (luma(main) < 52) {
            main = shade(main, 0.22);
        }
        if (luma(main) > 236) {
            main = shade(main, -0.08);
        }

        int[] coat = main;
        boolean light = luma(coat) > 190;
        int[] belly = all.stream()
                .filter(family -> apart(family.color(), coat) >= 110 && luma(family.color()) > luma(coat) + 24)
                .findFirst().map(Family::color)
                .orElseGet(() -> light ? mix(coat, new int[] {150, 140, 150}, 0.4)
                        : mix(coat, new int[] {255, 250, 240}, 0.6));

        Family lively = all.stream()
                .filter(family -> apart(family.color(), coat) >= 90 && apart(family.color(), belly) >= 90
                        && luma(family.color()) >= 40)
                .min(Comparator.<Family>comparingInt(family -> -chroma(family.color()))
                        .thenComparingInt(family -> -family.count())
                        .thenComparingDouble(family -> -luma(family.color()))).orElse(null);
        // A skin without any: its eyes are often the only lively colour it has.
        List<int[]> face = seen(rgba, Part.HEAD, CompanionModels.Face.FRONT, 2, 7, slim).stream()
                .filter(notFlesh).toList();
        Family look = families(face).stream()
                .filter(family -> family.count() >= 2 && chroma(family.color()) >= 60)
                .min(Comparator.comparingInt(family -> -chroma(family.color()))).orElse(null);
        int[] accent;
        if (lively != null && chroma(lively.color()) >= 40) {
            accent = lively.color();
        } else if (chroma(coat) < 40 && look != null) {
            accent = look.color();
        } else if (chroma(coat) < 40 && chroma(belly) < 40) {
            accent = new int[] {232, 176, 64};
        } else {
            accent = shade(coat, luma(coat) > 110 ? -0.42 : 0.38);
        }

        Map<String, Integer> colors = new HashMap<>();
        colors.put("main", rgb(coat));
        colors.put("belly", rgb(belly));
        colors.put("accent", rgb(accent));
        colors.put("eye", EYE);
        return colors;
    }

    /** What a face shows: its outer layer where there is one, its base elsewhere. */
    private static List<int[]> seen(byte[] rgba, Part part, CompanionModels.Face face, int from, int to,
                                    boolean slim) {
        int[] base = rect(part, face, part.base, slim);
        int[] over = rect(part, face, part.over, slim);
        List<int[]> out = new ArrayList<>();
        for (int j = from; j < Math.min(to, base[3]); j++) {
            for (int i = 0; i < base[2]; i++) {
                int at = ((over[1] + j) * SIZE + over[0] + i) * 4;
                if ((rgba[at + 3] & 0xFF) <= 127) {
                    at = ((base[1] + j) * SIZE + base[0] + i) * 4;
                }
                if ((rgba[at + 3] & 0xFF) > 127) {
                    out.add(texel(rgba, at));
                }
            }
        }
        return out;
    }

    private static int[] rect(Part part, CompanionModels.Face face, int[] uv, boolean slim) {
        int width = slim && (part == Part.RIGHT_ARM || part == Part.LEFT_ARM) ? 3 : part.width;
        return CompanionPaint.rect(new CompanionModels.Box(null, new int[] {width, part.height, part.depth},
                0, uv, null, null, List.of()), face);
    }

    /** The colours of a set of texels, most widespread first: close ones are merged. */
    private static List<Family> families(List<int[]> texels) {
        Map<Integer, long[]> bins = new HashMap<>();
        for (int[] texel : texels) {
            long[] bin = bins.computeIfAbsent((texel[0] >> 4) * 256 + (texel[1] >> 4) * 16 + (texel[2] >> 4),
                    key -> new long[4]);
            for (int channel = 0; channel < 3; channel++) {
                bin[channel] += texel[channel];
            }
            bin[3]++;
        }
        List<Map.Entry<Integer, long[]>> order = new ArrayList<>(bins.entrySet());
        order.sort(Comparator.<Map.Entry<Integer, long[]>>comparingLong(entry -> -entry.getValue()[3])
                .thenComparingInt(Map.Entry::getKey));

        List<int[]> seeds = new ArrayList<>();
        List<long[]> sums = new ArrayList<>();
        for (Map.Entry<Integer, long[]> entry : order) {
            int[] mean = mean(entry.getValue());
            int home = 0;
            while (home < seeds.size() && apart(seeds.get(home), mean) >= 72) {
                home++;
            }
            if (home == seeds.size()) {
                seeds.add(mean);
                sums.add(entry.getValue().clone());
                continue;
            }
            for (int channel = 0; channel < 4; channel++) {
                sums.get(home)[channel] += entry.getValue()[channel];
            }
        }
        List<Family> out = new ArrayList<>();
        for (long[] sum : sums) {
            out.add(new Family(mean(sum), (int) sum[3]));
        }
        out.sort(Comparator.<Family>comparingInt(family -> -family.count())
                .thenComparingDouble(family -> -luma(family.color())));
        return out;
    }

    private static int[] mean(long[] sum) {
        return new int[] {(int) Math.round((double) sum[0] / sum[3]), (int) Math.round((double) sum[1] / sum[3]),
                (int) Math.round((double) sum[2] / sum[3])};
    }

    private static int[] texel(byte[] rgba, int at) {
        return new int[] {rgba[at] & 0xFF, rgba[at + 1] & 0xFF, rgba[at + 2] & 0xFF};
    }

    private static double luma(int[] color) {
        return (color[0] * 299 + color[1] * 587 + color[2] * 114) / 1000.0;
    }

    private static int apart(int[] one, int[] other) {
        return Math.abs(one[0] - other[0]) + Math.abs(one[1] - other[1]) + Math.abs(one[2] - other[2]);
    }

    private static int chroma(int[] color) {
        return Math.max(color[0], Math.max(color[1], color[2])) - Math.min(color[0], Math.min(color[1], color[2]));
    }

    private static int[] shade(int[] color, double tone) {
        return new int[] {CompanionPaint.shade(color[0], tone), CompanionPaint.shade(color[1], tone),
                CompanionPaint.shade(color[2], tone)};
    }

    private static int[] mix(int[] from, int[] to, double share) {
        int[] out = new int[3];
        for (int channel = 0; channel < 3; channel++) {
            out[channel] = (int) Math.round(from[channel] + (to[channel] - from[channel]) * share);
        }
        return out;
    }

    private static int rgb(int[] color) {
        return color[0] << 16 | color[1] << 8 | color[2];
    }
}
