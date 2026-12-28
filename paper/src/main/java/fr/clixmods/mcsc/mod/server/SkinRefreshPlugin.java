/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * What {@link SkinRefresh} is to a modded server, for Paper, which loads plugins and no mods:
 * the same command, the same checks and the same limits, through Paper's own API.
 *
 * <p>One thing differs. {@code setPlayerProfile} shows the player again to themself too, by
 * respawning them where they stand: their client reloads the world for an instant, which closes
 * the editor on recent versions. Paper has no call that spares them it.
 */
public final class SkinRefreshPlugin extends JavaPlugin {
    private static final long MILLIS_PER_TICK = 50;

    private final Map<UUID, LookupPlan> plans = new ConcurrentHashMap<>();

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] words) {
        if (!(sender instanceof Player player) || words.length == 0 || !SkinRequest.REFRESH.equals(words[0])) {
            return false;
        }
        if (words.length == 1) {
            ask(player, null);
        } else if (words.length == 3) {
            SkinRequest.parse(words[1], words[2]).ifPresent(wanted -> ask(player, wanted));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] words) {
        return words.length == 1 ? List.of(SkinRequest.REFRESH) : List.of();
    }

    private void ask(Player player, SkinRequest wanted) {
        boolean tell = wanted == null;
        if (player.getUniqueId().version() != 4) {
            if (tell) {
                say(player, "offline", "This server does not know your Minecraft account: it cannot look up your skin.");
            }
            return;
        }
        long now = System.currentTimeMillis();
        this.plans.values().removeIf(plan -> plan.stale(now));
        LookupPlan plan = this.plans.computeIfAbsent(player.getUniqueId(), id -> new LookupPlan());
        if (tell) {
            if (plan.spent(now)) {
                say(player, "too_many", "You have asked too many times. Try again later.");
                return;
            }
            say(player, "looking", "Looking up your skin...");
        }
        plan.ask(wanted, tell, now).ifPresent(wait -> look(player.getUniqueId(), player.getName(), wait));
    }

    private void look(UUID id, String name, long wait) {
        Bukkit.getScheduler().runTaskLaterAsynchronously(this, () -> {
            ProfileProperty found = null;
            SignedSkin skin = null;
            try {
                found = SessionServer.textures(id);
                if (found != null) {
                    ProfileProperty signed = found;
                    skin = SignedSkin.verified(found.getValue(), id, signed::isSigned);
                }
            } catch (SignedSkin.RefusedException refused) {
                getLogger().warning("Refused the skin of " + name + ": " + refused.getMessage());
            } catch (IOException | RuntimeException failure) {
                getLogger().log(Level.WARNING, "Could not look up the skin of " + name, failure);
            }
            ProfileProperty property = found;
            SignedSkin read = skin;
            Bukkit.getScheduler().runTask(this, () -> answered(id, property, read));
        }, wait / MILLIS_PER_TICK);
    }

    private void answered(UUID id, ProfileProperty textures, SignedSkin found) {
        LookupPlan plan = this.plans.get(id);
        if (plan == null) {
            return;
        }
        long now = System.currentTimeMillis();
        plan.looked(now);
        Player player = Bukkit.getPlayer(id);
        if (player == null) {
            plan.end();
            return;
        }
        PlayerProfile profile = player.getPlayerProfile();
        ProfileProperty worn = textures(profile);
        boolean seen = found != null && found.looksLike(worn == null ? null : SignedSkin.read(worn.getValue()));
        SkinRequest wanted = plan.wanted();
        if (found != null && (wanted == null ? !seen : found.answers(wanted))) {
            plan.end();
            if (!seen) {
                profile.setProperty(textures);
                player.setPlayerProfile(profile);
                getLogger().info("Showing everyone the new skin of " + player.getName());
            }
            if (plan.tell()) {
                say(player, "shown", "The other players now see your current skin.");
            }
            return;
        }
        plan.again(now).ifPresentOrElse(again -> look(id, player.getName(), again), () -> {
            if (plan.tell()) {
                say(player, "unchanged", "Minecraft's servers have no new skin for you.");
            }
        });
    }

    private static ProfileProperty textures(PlayerProfile profile) {
        return profile.getProperties().stream()
                .filter(property -> SessionServer.TEXTURES.equals(property.getName())).findFirst().orElse(null);
    }

    private static void say(Player player, String key, String english) {
        player.sendMessage(Component.translatable("server.mcskincreator." + key, english));
    }
}
