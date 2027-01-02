/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.rules;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Decides which rule is worn, tick after tick: the first of the list that holds.
 *
 * <p>Two things keep the skin from flickering. A threshold has a margin, see
 * {@link Condition#holds}; and a change waits until the same answer has come for
 * {@link #DELAY} ticks, so a head bobbing at the surface of the water changes nothing.
 */
public final class RuleChooser {
    /** How long an answer has to last before it is worn: one second. */
    public static final int DELAY = 20;

    private final Set<String> held = new HashSet<>();
    private SkinRule worn;
    private SkinRule next;
    private int waited;
    /** Whether anything was decided yet: the first answer has nothing to wait for. */
    private boolean settled;

    /** Forgets what came before, for another world or another list: the next answer is worn at once. */
    public void reset() {
        this.held.clear();
        this.worn = null;
        this.next = null;
        this.waited = 0;
        this.settled = false;
    }

    /**
     * @param wearable whether the skin of a rule is there to be worn; a rule whose skin is
     *                 not leaves its turn to the ones under it
     * @return the rule to wear now, or null for the usual skin
     */
    public SkinRule tick(List<SkinRule> rules, Situation now, Predicate<SkinRule> wearable) {
        SkinRule first = null;
        for (SkinRule rule : rules) {
            // Every rule is asked, not only up to the first: each keeps its own margin.
            boolean holds = rule.condition().holds(now, this.held.contains(rule.id()));
            if (holds) {
                this.held.add(rule.id());
            } else {
                this.held.remove(rule.id());
            }
            if (holds && first == null && wearable.test(rule)) {
                first = rule;
            }
        }

        if (!this.settled || same(first, this.worn)) {
            this.settled = true;
            this.worn = first;
            this.next = first;
            this.waited = 0;
        } else if (!same(first, this.next)) {
            this.next = first;
            this.waited = 1;
        } else if (++this.waited >= DELAY) {
            this.worn = first;
            this.waited = 0;
        }
        return this.worn;
    }

    private static boolean same(SkinRule one, SkinRule other) {
        return one == null ? other == null : other != null && one.id().equals(other.id());
    }
}
