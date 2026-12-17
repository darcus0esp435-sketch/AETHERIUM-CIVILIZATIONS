package com.aetherium.civilizations;

import java.util.*;

/** Autonomous diplomacy state shared by AI rulers and player-led governments. */
public final class DiplomacyService {
    public enum Relation { ALLIED, FRIENDLY, NEUTRAL, TENSE, HOSTILE, AT_WAR, VASSAL }
    public enum TreatyType { TRADE, NON_AGGRESSION, MILITARY_ALLIANCE, OPEN_BORDERS, VASSALAGE, PEACE }
    public record Treaty(String id, String firstCivilization, String secondCivilization,
                         TreatyType type, long signedAt, long expiresAt, boolean active) {}
    public record Pair(String first, String second) {
        public Pair {
            if (first == null || second == null || first.isBlank() || second.isBlank() || first.equals(second))
                throw new IllegalArgumentException("Se requieren dos civilizaciones distintas.");
            if (first.compareTo(second) > 0) { String swap = first; first = second; second = swap; }
        }
    }

    private final Map<Pair, Relation> relations = new HashMap<>();
    private final Map<String, Treaty> treaties = new HashMap<>();

    public synchronized Relation relation(String first, String second) {
        return relations.getOrDefault(new Pair(first, second), Relation.NEUTRAL);
    }

    public synchronized void setRelation(String first, String second, Relation relation) {
        relations.put(new Pair(first, second), Objects.requireNonNull(relation));
    }

    public synchronized Treaty sign(String id, String first, String second, TreatyType type,
                                    long now, long durationMillis) {
        if (id == null || id.isBlank() || type == null || durationMillis < 0)
            throw new IllegalArgumentException("Tratado inválido.");
        Pair pair = new Pair(first, second);
        long expiry = durationMillis == 0 ? 0 : Math.addExact(now, durationMillis);
        Treaty treaty = new Treaty(id, pair.first(), pair.second(), type, now, expiry, true);
        treaties.put(id, treaty);
        if (type == TreatyType.MILITARY_ALLIANCE) relations.put(pair, Relation.ALLIED);
        else if (type == TreatyType.PEACE) relations.put(pair, Relation.NEUTRAL);
        else if (type == TreatyType.VASSALAGE) relations.put(pair, Relation.VASSAL);
        return treaty;
    }

    public synchronized List<Treaty> activeTreaties(String civilizationId, long now) {
        expire(now);
        return treaties.values().stream().filter(t -> t.active()
                && (t.firstCivilization().equals(civilizationId) || t.secondCivilization().equals(civilizationId)))
                .sorted(Comparator.comparingLong(Treaty::signedAt)).toList();
    }

    public synchronized void expire(long now) {
        for (var entry : new ArrayList<>(treaties.entrySet())) {
            Treaty t = entry.getValue();
            if (t.active() && t.expiresAt() > 0 && now >= t.expiresAt())
                treaties.put(entry.getKey(), new Treaty(t.id(), t.firstCivilization(), t.secondCivilization(),
                        t.type(), t.signedAt(), t.expiresAt(), false));
        }
    }
}
