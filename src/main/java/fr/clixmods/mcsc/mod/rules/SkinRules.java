/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.rules;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;

/**
 * The player's rules, in order, and the switch over all of them, kept in a file of the
 * config folder.
 *
 * <p>Every change is written at once and rises {@link #revision()}. Read and changed on the
 * client thread only.
 */
public final class SkinRules {
    static final String FILE_NAME = "skin-rules.json";
    private static final int VERSION = 1;

    private static SkinRules current;

    private final Path file;
    private List<SkinRule> rules = List.of();
    private boolean enabled = true;
    /** Whether the player wants the others to see them too. */
    private boolean shown;
    /** Whether the player wants to see those of the others. */
    private boolean received = true;
    private int revision;

    private SkinRules(Path file) {
        this.file = file;
        read();
    }

    public static SkinRules get() {
        if (current == null) {
            current = at(Platform.configDir().resolve("mcskincreator").resolve(FILE_NAME));
        }
        return current;
    }

    /** The rules kept in {@code file}, which need not exist. */
    public static SkinRules at(Path file) {
        return new SkinRules(file);
    }

    /** The rules, the first to be asked first. */
    public List<SkinRule> rules() {
        return this.rules;
    }

    public boolean enabled() {
        return this.enabled;
    }

    public boolean shown() {
        return this.shown;
    }

    public void setShown(boolean shown) {
        this.shown = shown;
        changed();
    }

    public boolean received() {
        return this.received;
    }

    public void setReceived(boolean received) {
        this.received = received;
        changed();
    }

    /** The rules that count: none while the switch is off. */
    public List<SkinRule> active() {
        return this.enabled ? this.rules : List.of();
    }

    public int revision() {
        return this.revision;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        changed();
    }

    /** Files a rule in the place of the one it replaces, or last when it is new. */
    public void put(SkinRule rule) {
        List<SkinRule> changed = new ArrayList<>(this.rules);
        int place = indexOf(rule.id());
        if (place < 0) {
            changed.add(rule);
        } else {
            changed.set(place, rule);
        }
        this.rules = List.copyOf(changed);
        changed();
    }

    public void remove(String id) {
        this.rules = this.rules.stream().filter(rule -> !rule.id().equals(id)).toList();
        changed();
    }

    /** Asks a rule one place sooner. */
    public void moveUp(String id) {
        int place = indexOf(id);
        if (place <= 0) {
            return;
        }
        List<SkinRule> changed = new ArrayList<>(this.rules);
        changed.add(place - 1, changed.remove(place));
        this.rules = List.copyOf(changed);
        changed();
    }

    private int indexOf(String id) {
        for (int index = 0; index < this.rules.size(); index++) {
            if (this.rules.get(index).id().equals(id)) {
                return index;
            }
        }
        return -1;
    }

    private void changed() {
        this.revision++;
        write();
    }

    private void read() {
        if (!Files.isRegularFile(this.file)) {
            return;
        }
        try {
            JsonObject json = JsonParser.parseString(Files.readString(this.file, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            JsonElement on = json.get("enabled");
            this.enabled = on == null || on.getAsBoolean();
            this.shown = json.has("shown") && json.get("shown").getAsBoolean();
            this.received = !json.has("received") || json.get("received").getAsBoolean();
            List<SkinRule> kept = new ArrayList<>();
            for (JsonElement element : json.getAsJsonArray("rules")) {
                SkinRule rule = rule(element.getAsJsonObject());
                if (rule != null) {
                    kept.add(rule);
                }
            }
            this.rules = List.copyOf(kept);
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not read the automatic skins from {}", this.file, cause);
        }
    }

    /** @return the rule, or null for one this version does not know the condition of */
    private static SkinRule rule(JsonObject json) {
        String id = string(json, "id");
        String skin = string(json, "skin");
        Condition.Kind kind = named(Condition.Kind.values(), string(json, "when"));
        if (id.isEmpty() || skin.isEmpty() || kind == null) {
            return null;
        }
        Condition condition = Condition.of(kind);
        if (kind.hasAmount() && json.has("amount")) {
            condition = condition.withAmount(json.get("amount").getAsInt());
        }
        if (kind == Condition.Kind.WEARING) {
            Condition.Piece piece = named(Condition.Piece.values(), string(json, "piece"));
            Condition.Material material = named(Condition.Material.values(), string(json, "material"));
            if (piece == null || material == null) {
                return null;
            }
            condition = condition.withPiece(piece).withMaterial(material);
        }
        return new SkinRule(id, condition, skin);
    }

    private static JsonObject json(SkinRule rule) {
        Condition condition = rule.condition();
        JsonObject json = new JsonObject();
        json.addProperty("id", rule.id());
        json.addProperty("when", condition.kind().id());
        if (condition.kind().hasAmount()) {
            json.addProperty("amount", condition.amount());
        }
        if (condition.kind() == Condition.Kind.WEARING) {
            json.addProperty("piece", condition.piece().id());
            json.addProperty("material", condition.material().id());
        }
        json.addProperty("skin", rule.skinId());
        return json;
    }

    private void write() {
        JsonObject json = new JsonObject();
        json.addProperty("v", VERSION);
        json.addProperty("enabled", this.enabled);
        json.addProperty("shown", this.shown);
        json.addProperty("received", this.received);
        JsonArray list = new JsonArray();
        this.rules.forEach(rule -> list.add(json(rule)));
        json.add("rules", list);
        try {
            Files.createDirectories(this.file.getParent());
            // Beside itself and then moved, so a game that stops halfway leaves the rules
            // there were rather than half of them.
            Path partial = this.file.resolveSibling(this.file.getFileName() + ".tmp");
            Files.writeString(partial, json.toString(), StandardCharsets.UTF_8);
            try {
                Files.move(partial, this.file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(partial, this.file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not write the automatic skins to {}", this.file, cause);
        }
    }

    private static <E extends Enum<E>> E named(E[] values, String id) {
        for (E value : values) {
            if (value.name().equalsIgnoreCase(id)) {
                return value;
            }
        }
        return null;
    }

    private static String string(JsonObject json, String key) {
        JsonElement value = json.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }
}
