package com.aetherium.civilizations;

/** Deterministic aggregate economy cycle; independent of NPC count and safe for offline catch-up. */
public final class CivilizationEconomyCycle {
    public record Result(long foodProduced, long foodConsumed, long treasuryIncome,
                         long foodAfter, long treasuryAfter, double stabilityAfter) {}
    private CivilizationEconomyCycle() {}

    public static Result advance(long population, long food, long treasury, double stability,
                                 long elapsedHours, double foodPerCapitaHour,
                                 double incomePerCapitaHour) {
        if(population<0 || food<0 || treasury<0 || elapsedHours<0
                || !Double.isFinite(foodPerCapitaHour) || foodPerCapitaHour<0
                || !Double.isFinite(incomePerCapitaHour) || incomePerCapitaHour<0)
            throw new IllegalArgumentException("Datos económicos inválidos.");
        long hours=Math.min(elapsedHours,720);
        long produced=safeRound(population*foodPerCapitaHour*hours);
        long consumed=safeRound(population*0.02*hours);
        long income=safeRound(population*incomePerCapitaHour*hours);
        long afterFood=saturatingAdd(food,produced);
        afterFood=Math.max(0,afterFood-consumed);
        long afterTreasury=saturatingAdd(treasury,income);
        double nextStability=afterFood==0 && population>0
                ? Math.max(0,stability-0.15*hours)
                : Math.min(100,stability+0.02*hours);
        return new Result(produced,consumed,income,afterFood,afterTreasury,nextStability);
    }
    private static long safeRound(double value) {
        if(!Double.isFinite(value) || value>=Long.MAX_VALUE) return Long.MAX_VALUE;
        return Math.max(0,Math.round(value));
    }
    private static long saturatingAdd(long a,long b) {
        return Long.MAX_VALUE-a<b?Long.MAX_VALUE:a+b;
    }
}
