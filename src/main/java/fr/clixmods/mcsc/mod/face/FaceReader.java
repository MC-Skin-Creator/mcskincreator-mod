/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.face;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.IntPredicate;

/**
 * Finds the eyes and the mouth in a layer's pixels: the pupil, the white it moves in, the
 * lashes above, the lips.
 *
 * <p>From the element's colour map when it names them, from the pixels otherwise, and from the
 * player's own choice when there is one. A port, line for line, of the site's
 * {@code engine/face.ts}, where the reasons are: a change there comes here, and
 * {@code FaceVectorsTest} says when it has not. Buffers are 64x64 RGBA, one int per channel; a
 * texel is {@code y * 64 + x}.
 */
public final class FaceReader {
    static final int NONE = 0;
    static final int PUPIL = 1;
    static final int WHITE = 2;
    static final int LASH = 3;
    /** In the Mouth category, and not a mouth: a moustache, a snout, a piercing, stitches. */
    static final int OUT = 4;

    private static final int TEXELS = 4096;
    /** The head is the sheet's first sixteen rows. */
    private static final int HEAD = 1024;

    private static final Map<String, Integer> KIND_OF_KEY = Map.ofEntries(
            Map.entry("iris", PUPIL), Map.entry("iris2", PUPIL), Map.entry("pupil", PUPIL),
            Map.entry("shine", PUPIL), Map.entry("light", PUPIL),
            Map.entry("white", WHITE), Map.entry("white2", WHITE),
            Map.entry("lash", LASH), Map.entry("lash2", LASH), Map.entry("brow", LASH),
            Map.entry("hair", OUT), Map.entry("nose", OUT), Map.entry("stud", OUT), Map.entry("thread", OUT));

    private FaceReader() {
    }

    /** A row or a column of an eye, where the block of pupil {@code [start, start + length)} slides. */
    record Slide(int[] cells, int start, int length) {
    }

    /**
     * An eye as its lid sees it.
     *
     * @param rows from top to bottom
     * @param edge false for a bit of outer layer over an eye of the base one, which just goes away
     */
    record Lid(List<int[]> rows, int[] lash, boolean edge) {
    }

    /**
     * @param whole the texels of eyes with no pupil to slide, which move all together; or empty
     * @param all   every texel the animation owns
     * @param full  whether the layer is a whole face rather than eyes alone
     */
    record Eyes(List<Slide> rows, List<Slide> columns, int[] whole, List<Lid> lids,
                int[] pupil, int[] white, Set<Integer> all, boolean full) {
    }

    /** @param smile pairs: the texel copied, then where its copy goes */
    record Mouth(Set<Integer> all, List<List<int[]>> parts, int[] inside, List<int[]> smile) {
    }

    private record Guess(int[] pupil, int[] white, int[] mouth) {
    }

    // ------------------------------------------------------------------ geometry and colour

    static int x(int texel) {
        return texel & 63;
    }

    static int y(int texel) {
        return texel >> 6;
    }

    /** The front of the head, on either layer: eight by eight from (8, 8) and (40, 8). */
    static boolean inFront(int texel) {
        int column = x(texel) & 31;
        return y(texel) >= 8 && y(texel) < 16 && column >= 8 && column < 16;
    }

    private static int half(int texel) {
        return (x(texel) >> 5) * 2 + ((x(texel) & 31) < 12 ? 0 : 1);
    }

    /** Away from the nose. */
    static int outward(int texel) {
        return (half(texel) & 1) != 0 ? 1 : -1;
    }

    static boolean solid(int[] rgba, int texel) {
        return rgba[texel * 4 + 3] >= 128;
    }

    private static int low(int[] rgba, int texel) {
        int at = texel * 4;
        return Math.min(rgba[at], Math.min(rgba[at + 1], rgba[at + 2]));
    }

    private static int luminance(int[] rgba, int texel) {
        int at = texel * 4;
        return rgba[at] * 77 + rgba[at + 1] * 150 + rgba[at + 2] * 29 >> 8;
    }

    private static int gap(int[] rgba, int one, int other) {
        int a = one * 4;
        int b = other * 4;
        return Math.abs(rgba[a] - rgba[b]) + Math.abs(rgba[a + 1] - rgba[b + 1]) + Math.abs(rgba[a + 2] - rgba[b + 2]);
    }

    /** A whole face drawn in one layer: an imported skin, a player's. */
    static boolean isWholeFace(int[] rgba) {
        int count = 0;
        for (int y = 8; y < 16; y++) {
            for (int x = 8; x < 16; x++) {
                count += solid(rgba, y * 64 + x) ? 1 : 0;
            }
        }
        return count > 40;
    }

    // ------------------------------------------------------------------ what the colour map says

    /**
     * @param category the element's category
     * @param keys     its colour keys, in the catalogue's order
     * @param map      which key each texel belongs to, from 1, 0 for none; or null for the first everywhere
     * @param rgba     the element's pixels, for when there is no map
     */
    public static int[] kinds(String category, List<String> keys, int[] map, int[] rgba) {
        int[] kinds = new int[TEXELS];
        boolean eyes = FaceAnim.EYES.equals(category);
        if (keys.isEmpty() || eyes && keys.size() < 2) {
            return kinds;
        }
        // A slit pupil moves in its iris, which then plays the part of the white.
        boolean slit = eyes && keys.contains("iris") && keys.contains("pupil");
        for (int texel = 0; texel < TEXELS; texel++) {
            int index = map != null ? map[texel] : rgba[texel * 4 + 3] != 0 ? 1 : 0;
            String key = index > 0 && index <= keys.size() ? keys.get(index - 1) : "";
            int kind = slit && key.equals("iris") ? WHITE : KIND_OF_KEY.getOrDefault(key, NONE);
            kinds[texel] = eyes == (kind == OUT) ? NONE : kind;
        }
        return kinds;
    }

    /** The catalogue's run-length string, {@code <length base 36><VALUE A-Z>}, as {@link #kinds} takes it. */
    public static int[] decode(String map) {
        if (map == null) {
            return null;
        }
        int[] values = new int[TEXELS];
        int at = 0;
        int from = 0;
        for (int index = 0; index < map.length(); index++) {
            char value = map.charAt(index);
            if (value < 'A' || value > 'Z') {
                continue;
            }
            int length = Integer.parseInt(map.substring(from, index), 36);
            for (int done = 0; done < length && at < TEXELS; done++) {
                values[at++] = value - 'A';
            }
            from = index + 1;
        }
        return values;
    }

    // ------------------------------------------------------------------ the eyes

    private static final class Eye {
        private final int[] group;
        private final List<int[]> ball = new ArrayList<>();
        private final List<Integer> lash = new ArrayList<>();
        private int[] light;
        private final Set<Integer> pupil = new TreeSet<>();
        private boolean glint;

        private Eye(int[] group) {
            this.group = group;
        }
    }

    /** @return null when there is nothing to move */
    static Eyes eyes(int[] rgba, int[] keyed, FaceAnim.Eyes set) {
        boolean full = isWholeFace(rgba);
        boolean manual = set.pupil() != null || set.white() != null;
        int[] kinds = keyed == null ? new int[TEXELS] : keyed;
        Set<Integer> all = new TreeSet<>();
        if (manual || full) {
            Guess guess = manual ? new Guess(set.pupil(), set.white(), null) : guess(rgba);
            kinds = new int[TEXELS];
            mark(rgba, kinds, all, guess.white(), WHITE);
            mark(rgba, kinds, all, guess.pupil(), PUPIL);
            // In a layer of eyes, what was not designated is their lashes.
            for (int texel = 0; !full && texel < HEAD; texel++) {
                if (kinds[texel] == NONE && solid(rgba, texel)) {
                    kinds[texel] = LASH;
                    all.add(texel);
                }
            }
        } else {
            for (int texel = 0; texel < HEAD; texel++) {
                if (rgba[texel * 4 + 3] >= 64) {
                    all.add(texel);
                }
            }
        }
        if (all.isEmpty()) {
            return null;
        }

        List<Eye> eyes = new ArrayList<>();
        for (int[] group : groups(all)) {
            eyes.add(eye(rgba, kinds, group, manual || full));
        }
        if (!manual) {
            findGlints(eyes);
        }

        boolean inBase = eyes.stream().anyMatch(eye -> x(eye.group[0]) < 32 && !eye.ball.isEmpty());
        Set<Integer> pupil = new TreeSet<>();
        Set<Integer> white = new TreeSet<>();
        List<Slide> rows = new ArrayList<>();
        List<Slide> columns = new ArrayList<>();
        List<Lid> lids = new ArrayList<>();
        for (Eye eye : eyes) {
            lids.add(new Lid(eye.ball, ints(eye.lash), x(eye.group[0]) < 32 || !inBase));
            if (eye.glint) {
                for (int texel : eye.group) {
                    pupil.add(texel);
                }
                continue;
            }
            for (int[] row : eye.ball) {
                for (int texel : row) {
                    (eye.pupil.contains(texel) ? pupil : white).add(texel);
                }
            }
            if (!inFront(eye.group[0]) || eye.pupil.isEmpty()) {
                continue;
            }
            for (int[] row : eye.ball) {
                addSlides(rows, runs(row, 1), eye.pupil::contains);
            }
            int[] byColumn = eye.ball.stream().flatMapToInt(Arrays::stream).boxed()
                    .sorted((a, b) -> x(a) != x(b) ? x(a) - x(b) : a - b).mapToInt(Integer::intValue).toArray();
            addSlides(columns, runs(byColumn, 64), eye.pupil::contains);
        }
        // An eye of a single colour is all pupil.
        if (!manual && pupil.isEmpty()) {
            pupil.addAll(white);
            white.clear();
        }
        int[] whole = {};
        if (rows.isEmpty() && !(manual && pupil.isEmpty())
                && all.stream().allMatch(texel -> inFront(texel) && inFront(texel - 1) && inFront(texel + 1))) {
            whole = ints(all);
        }
        return new Eyes(rows, columns, whole, lids, ints(pupil), ints(white), all, full);
    }

    private static void mark(int[] rgba, int[] kinds, Set<Integer> all, int[] texels, int kind) {
        for (int texel : texels == null ? new int[0] : texels) {
            if (solid(rgba, texel)) {
                kinds[texel] = kind;
                all.add(texel);
            }
        }
    }

    private static void addSlides(List<Slide> slides, List<int[]> runs, IntPredicate pupil) {
        for (int[] cells : runs) {
            int first = -1;
            int last = -1;
            for (int index = 0; index < cells.length; index++) {
                if (pupil.test(cells[index])) {
                    first = first < 0 ? index : first;
                    last = index;
                }
            }
            if (first >= 0 && last - first + 1 < cells.length) {
                slides.add(new Slide(cells, first, last - first + 1));
            }
        }
    }

    /**
     * A reflection, not a white: light texels on the same side in both eyes, where whites
     * mirror each other. Such an eye has nothing to slide in, and moves whole.
     */
    private static void findGlints(List<Eye> eyes) {
        for (int i = 0; i < eyes.size(); i++) {
            for (int j = i + 1; j < eyes.size(); j++) {
                Eye one = eyes.get(i);
                Eye other = eyes.get(j);
                if (one.light.length == 0 || one.group.length != other.group.length
                        || one.light.length != other.light.length
                        || half(one.group[0]) == half(other.group[0])
                        || one.light.length * 2 > one.group.length) {
                    continue;
                }
                int apart = other.group[0] - one.group[0];
                if (!shifted(one.group, other.group, apart) || !shifted(one.light, other.light, apart)) {
                    continue;
                }
                boolean mirrored = true;
                for (int texel : one.light) {
                    int facing = texel - x(texel) + (x(texel) < 32 ? 23 : 87) - x(texel);
                    mirrored &= Arrays.stream(other.light).anyMatch(light -> light == facing);
                }
                if (!mirrored) {
                    one.glint = true;
                    other.glint = true;
                }
            }
        }
    }

    private static boolean shifted(int[] one, int[] other, int apart) {
        for (int index = 0; index < one.length; index++) {
            if (other[index] - one[index] != apart) {
                return false;
            }
        }
        return true;
    }

    private static Eye eye(int[] rgba, int[] kinds, int[] group, boolean designated) {
        Eye eye = new Eye(group);
        int lightest = 0;
        for (int texel : group) {
            lightest = Math.max(lightest, low(rgba, texel));
        }
        int floor = lightest - 60;
        // The white of an eye: light and barely coloured, among the lightest of this one.
        eye.light = Arrays.stream(group).filter(texel -> kinds[texel] == WHITE
                || !designated && kinds[texel] == NONE && low(rgba, texel) >= 140 && low(rgba, texel) >= floor).toArray();
        Set<Integer> light = new TreeSet<>();
        for (int texel : eye.light) {
            light.add(texel);
        }
        boolean named = Arrays.stream(group).anyMatch(texel -> kinds[texel] == PUPIL);

        // Lashes: the rows above the first one that holds some white, or a first row much
        // darker than the rest in an eye without any.
        List<int[]> rows = byRow(group);
        int first = designated ? 0 : lashRows(rgba, kinds, rows, light, named);
        List<Integer> above = new ArrayList<>();
        for (int[] row : rows.subList(0, first)) {
            for (int texel : row) {
                above.add(texel);
            }
        }
        eye.lash.addAll(above);
        for (int[] row : rows.subList(first, rows.size())) {
            int[] cells = Arrays.stream(row).filter(texel -> !(kinds[texel] == LASH
                    || !designated && kinds[texel] == NONE && !light.contains(texel)
                    && above.stream().anyMatch(lash -> gap(rgba, texel, lash) < 48))).toArray();
            if (cells.length == 0 && !designated) {
                cells = row;
            }
            if (cells.length == 0) {
                for (int texel : row) {
                    eye.lash.add(texel);
                }
                continue;
            }
            eye.ball.add(cells);
            for (int texel : named || designated
                    ? Arrays.stream(cells).filter(cell -> kinds[cell] == PUPIL).toArray()
                    : pupil(rgba, cells, light)) {
                eye.pupil.add(texel);
            }
        }
        return eye;
    }

    private static int lashRows(int[] rgba, int[] kinds, List<int[]> rows, Set<Integer> light, boolean named) {
        int first = 0;
        while (first < rows.size() - 1 && Arrays.stream(rows.get(first)).allMatch(texel -> kinds[texel] == LASH)) {
            first++;
        }
        if (!light.isEmpty()) {
            for (int index = 0; index < rows.size(); index++) {
                if (Arrays.stream(rows.get(index)).anyMatch(light::contains)) {
                    return Math.max(first, index);
                }
            }
        } else if (!named && first == 0 && rows.size() > 1) {
            int[] rest = rows.subList(1, rows.size()).stream().flatMapToInt(Arrays::stream).toArray();
            if (mean(rgba, rows.get(0)) * 10 < mean(rgba, rest) * 6) {
                return 1;
            }
        }
        return first;
    }

    private static int mean(int[] rgba, int[] texels) {
        return Arrays.stream(texels).map(texel -> luminance(rgba, texel)).sum() / texels.length;
    }

    /** The pupil in a row nothing names: beside the white, or the texel toward the nose. */
    private static int[] pupil(int[] rgba, int[] cells, Set<Integer> light) {
        List<int[]> dark = runs(Arrays.stream(cells).filter(texel -> !light.contains(texel)).toArray(), 1);
        if (!light.isEmpty() && !dark.isEmpty() && Arrays.stream(cells).anyMatch(light::contains)) {
            return inner(dark.get(0)[0]) ? dark.get(dark.size() - 1) : dark.get(0);
        }
        if (cells.length > 1 && Arrays.stream(cells).anyMatch(texel -> gap(rgba, texel, cells[0]) >= 60)) {
            // Unless the middle one stands out between two twins.
            if (cells.length == 3 && gap(rgba, cells[0], cells[2]) < 24) {
                return new int[] {cells[1]};
            }
            return new int[] {inner(cells[0]) ? cells[cells.length - 1] : cells[0]};
        }
        return new int[0];
    }

    /** Whether the nose is to the right of this texel. */
    private static boolean inner(int texel) {
        return outward(texel) < 0;
    }

    // ------------------------------------------------------------------ groups of texels

    /** Touching texels, corners included, never across the middle of the face. */
    private static List<int[]> groups(Set<Integer> all) {
        Set<Integer> left = new TreeSet<>(all);
        List<int[]> groups = new ArrayList<>();
        for (int start : all) {
            if (!left.remove(start)) {
                continue;
            }
            List<Integer> group = new ArrayList<>(List.of(start));
            for (int index = 0; index < group.size(); index++) {
                int from = group.get(index);
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int column = x(from) + dx;
                        int row = y(from) + dy;
                        int texel = row * 64 + column;
                        if (column < 0 || column > 63 || row < 0 || row > 63
                                || half(texel) != half(start) || !left.remove(texel)) {
                            continue;
                        }
                        group.add(texel);
                    }
                }
            }
            groups.add(group.stream().sorted().mapToInt(Integer::intValue).toArray());
        }
        return groups;
    }

    /** Texels in reading order, one array per row. */
    private static List<int[]> byRow(int[] texels) {
        List<int[]> rows = new ArrayList<>();
        int from = 0;
        for (int index = 1; index <= texels.length; index++) {
            if (index == texels.length || y(texels[index]) != y(texels[from])) {
                rows.add(Arrays.copyOfRange(texels, from, index));
                from = index;
            }
        }
        return rows;
    }

    /** Texels that follow each other, {@code step} apart. */
    private static List<int[]> runs(int[] texels, int step) {
        List<int[]> runs = new ArrayList<>();
        int from = 0;
        for (int index = 1; index <= texels.length; index++) {
            if (index == texels.length || texels[index] != texels[index - 1] + step) {
                runs.add(Arrays.copyOfRange(texels, from, index));
                from = index;
            }
        }
        return runs;
    }

    private static int[] ints(java.util.Collection<Integer> values) {
        return values.stream().mapToInt(Integer::intValue).toArray();
    }

    // ------------------------------------------------------------------ a whole face in one layer

    private static int front(int x, int y) {
        return (y + 8) * 64 + x + 8;
    }

    /** Where the eyes and the mouth of a complete face probably are. */
    private static Guess guess(int[] rgba) {
        // The skin: the most frequent colour of the lower face.
        Map<Integer, int[]> counts = new LinkedHashMap<>();
        for (int y = 3; y < 8; y++) {
            for (int x = 1; x < 7; x++) {
                int texel = front(x, y);
                int at = texel * 4;
                int key = rgba[at] >> 4 << 8 | rgba[at + 1] >> 4 << 4 | rgba[at + 2] >> 4;
                counts.computeIfAbsent(key, unused -> new int[] {texel, 0})[1]++;
            }
        }
        int skin = 0;
        int most = 0;
        for (int[] count : counts.values()) {
            if (count[1] > most) {
                most = count[1];
                skin = count[0];
            }
        }

        Set<Integer> pupil = new TreeSet<>();
        Set<Integer> white = new TreeSet<>();
        int bottom = 4;
        for (int y = 2; y < 7; y++) {
            List<Integer> left = new ArrayList<>();
            List<Integer> right = new ArrayList<>();
            for (int x = 0; x < 8; x++) {
                int texel = front(x, y);
                if (low(rgba, texel) >= 140 && low(rgba, texel) >= low(rgba, skin) + 24 && gap(rgba, texel, skin) > 60) {
                    (x < 4 ? left : right).add(x);
                }
            }
            if (left.isEmpty() || right.isEmpty() || left.size() > 2 || right.size() > 2
                    || !white.isEmpty() && y > bottom + 1) {
                continue;
            }
            int first = beside(rgba, skin, y, left.get(left.size() - 1) + 1, left.get(0) - 1, true);
            int second = beside(rgba, skin, y, right.get(0) - 1, right.get(right.size() - 1) + 1, false);
            if (first < 0 || second < 0) {
                continue;
            }
            for (int x : left) {
                white.add(front(x, y));
            }
            for (int x : right) {
                white.add(front(x, y));
            }
            pupil.add(first);
            pupil.add(second);
            bottom = y;
        }
        // No white: two dark dots facing each other, with skin between them.
        for (int y = 5; y > 1 && pupil.isEmpty(); y--) {
            for (int x = 2; x > 0 && pupil.isEmpty(); x--) {
                if (gap(rgba, front(x, y), skin) > 90 && gap(rgba, front(7 - x, y), skin) > 90
                        && gap(rgba, front(3, y), skin) < 60 && gap(rgba, front(4, y), skin) < 60
                        && gap(rgba, front(x, y + 1), skin) < 60) {
                    pupil.add(front(x, y));
                    pupil.add(front(7 - x, y));
                    bottom = y;
                }
            }
        }
        List<Integer> mouth = new ArrayList<>();
        for (int y = Math.max(bottom + 1, 5); y < 8 && mouth.isEmpty(); y++) {
            if (gap(rgba, front(3, y), skin) <= 36 || gap(rgba, front(4, y), skin) <= 36) {
                continue;
            }
            int from = 3;
            int to = 4;
            while (from > 0 && gap(rgba, front(from - 1, y), skin) > 36) {
                from--;
            }
            while (to < 7 && gap(rgba, front(to + 1, y), skin) > 36) {
                to++;
            }
            for (int x = from; to - from < 6 && Math.abs(7 - from - to) < 2 && x <= to; x++) {
                mouth.add(front(x, y));
            }
        }
        return new Guess(ints(pupil), ints(white), ints(mouth));
    }

    /** The coloured texel next to a white, the inner side first; -1 when there is none. */
    private static int beside(int[] rgba, int skin, int y, int inner, int outer, boolean left) {
        for (int x : new int[] {inner, outer}) {
            if (x >= 0 && x < 8 && x < 4 == left && gap(rgba, front(x, y), skin) > 60) {
                return front(x, y);
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------ the mouth

    /** @return null when there is no mouth to move */
    static Mouth mouth(int[] rgba, int[] kinds, FaceAnim.Mouth set) {
        int[] from = set.texels() != null ? set.texels() : isWholeFace(rgba) ? guess(rgba).mouth() : null;
        List<Integer> texels = new ArrayList<>();
        if (from != null) {
            for (int texel : from) {
                if (solid(rgba, texel) && inFront(texel)) {
                    texels.add(texel);
                }
            }
        } else {
            for (int texel = HEAD / 2; texel < HEAD; texel++) {
                if (inFront(texel) && solid(rgba, texel) && !(kinds != null && kinds[texel] == OUT)) {
                    texels.add(texel);
                }
            }
        }
        List<List<int[]>> parts = new ArrayList<>();
        List<int[]> smile = new ArrayList<>();
        for (int layer = 0; layer < 2; layer++) {
            int wanted = layer;
            List<int[]> rows = byRow(texels.stream().filter(texel -> x(texel) >> 5 == wanted)
                    .mapToInt(Integer::intValue).toArray());
            if (rows.isEmpty() || rows.get(0).length == 0) {
                continue;
            }
            int height = y(rows.get(rows.size() - 1)[0]) - y(rows.get(0)[0]) + 1;
            // Neither a whole muzzle nor two tusks are a mouth.
            if (set.texels() == null && (height > 4
                    || rows.stream().flatMapToInt(Arrays::stream).noneMatch(FaceReader::inMiddle))) {
                continue;
            }
            parts.add(rows);
            int left = rows.get(0)[0];
            int right = rows.get(0)[rows.get(0).length - 1];
            if (rows.size() == 1 && right - left < 6 && inFront(left - 1) && inFront(right + 1) && inFront(left - 64)) {
                smile.add(new int[] {left, left - 65});
                smile.add(new int[] {right, right - 63});
            }
        }
        if (parts.isEmpty()) {
            return null;
        }
        if (parts.size() > 1) {
            smile.clear();
        }
        Set<Integer> all = new TreeSet<>();
        parts.forEach(rows -> rows.forEach(row -> Arrays.stream(row).forEach(all::add)));
        // The inside: the darkest colour the mouth already has, or a deep red.
        int darkest = -1;
        for (int texel : all) {
            if (darkest < 0 || luminance(rgba, texel) < luminance(rgba, darkest)) {
                darkest = texel;
            }
        }
        int[] inside = luminance(rgba, darkest) < 50
                ? Arrays.copyOfRange(rgba, darkest * 4, darkest * 4 + 3) : new int[] {58, 16, 20};
        return new Mouth(all, parts, inside, smile);
    }

    /** One of the two columns under the nose. */
    static boolean inMiddle(int texel) {
        int column = x(texel) & 31;
        return column == 11 || column == 12;
    }
}
