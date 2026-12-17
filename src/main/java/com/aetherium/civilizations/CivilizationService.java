package com.aetherium.civilizations;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.io.IOException;
import java.util.*;

public final class CivilizationService {
    public enum Government { TRIBAL, REPUBLIC, KINGDOM, EMPIRE, THEOCRACY, COUNCIL, VASSAL }
    public record Civilization(String id,String name,String constellationId,Government government,long population,long treasury,long food,double stability,long lastSimulationAt,long historyEvents){}
    private final JavaPlugin plugin; private final File file; private final Map<String,Civilization> civilizations=new HashMap<>();
    public CivilizationService(JavaPlugin plugin){this.plugin=plugin;this.file=new File(plugin.getDataFolder(),"civilizations.yml");}
    public synchronized void load(){
        civilizations.clear();if(!file.exists())return;YamlConfiguration y=YamlConfiguration.loadConfiguration(file);ConfigurationSection root=y.getConfigurationSection("civilizations");if(root==null)return;
        for(String id:root.getKeys(false)){ConfigurationSection s=root.getConfigurationSection(id);if(s==null)continue;try{
            civilizations.put(id,new Civilization(id,s.getString("name",id),s.getString("constellation",""),Government.valueOf(s.getString("government","TRIBAL")),
                Math.max(0,s.getLong("population")),Math.max(0,s.getLong("treasury")),Math.max(0,s.getLong("food")),clamp(s.getDouble("stability",50),0,100),
                s.getLong("last-simulation-at",System.currentTimeMillis()),s.getLong("history-events")));
        }catch(RuntimeException ex){plugin.getLogger().warning("Civilización inválida ignorada: "+id);}}
        simulateElapsedTime();
    }
    public synchronized Civilization found(String id,String name,String constellationId,long initialPopulation){
        if(id==null||!id.matches("[a-z0-9_.:-]{2,96}")||name==null||name.isBlank())throw new IllegalArgumentException("Identificador y nombre válidos son obligatorios.");
        if(civilizations.containsKey(id))throw new IllegalStateException("La civilización ya existe.");long now=System.currentTimeMillis();
        Civilization c=new Civilization(id,name,constellationId==null?"":constellationId,Government.TRIBAL,Math.max(1,initialPopulation),0,100,50,now,1);civilizations.put(id,c);save();return c;
    }
    /** Producción, consumo e ingresos se calculan por lotes; nunca se itera NPC por NPC. */
    public synchronized void simulateElapsedTime(){
        long now=System.currentTimeMillis();boolean changed=false;
        for(Civilization c:new ArrayList<>(civilizations.values())){
            long elapsed=Math.max(0,(now-c.lastSimulationAt())/3_600_000L);if(elapsed==0)continue;
            long hours=Math.min(elapsed,Math.max(1,plugin.getConfig().getLong("simulation.max-offline-catchup-hours",720)));
            double growth=plugin.getConfig().getDouble("simulation.natural-growth-per-hour",0.00008);
            long births=Math.max(0,Math.round(c.population()*growth*hours));
            var cycle=CivilizationEconomyCycle.advance(c.population(),c.food(),c.treasury(),c.stability(),hours,
                plugin.getConfig().getDouble("economy.food-production-per-capita-hour",0.025),
                plugin.getConfig().getDouble("economy.treasury-income-per-capita-hour",0.01));
            long population=saturatingAdd(c.population(),births);
            civilizations.put(c.id(),new Civilization(c.id(),c.name(),c.constellationId(),c.government(),population,
                cycle.treasuryAfter(),cycle.foodAfter(),cycle.stabilityAfter(),now,c.historyEvents()+(births>0||cycle.foodProduced()>0?1:0)));
            changed=true;
        }if(changed)save();
    }
    /** Las constelaciones pueden impulsar una civilización sin anular su autonomía. */
    public synchronized Civilization constellationIntervention(String id,long population,long food,long treasury){
        Civilization c=require(id);if(population<0||food<0||treasury<0)throw new IllegalArgumentException("Las aportaciones no pueden ser negativas.");
        Civilization updated=new Civilization(c.id(),c.name(),c.constellationId(),c.government(),saturatingAdd(c.population(),population),
            saturatingAdd(c.treasury(),treasury),saturatingAdd(c.food(),food),Math.min(100,c.stability()+2),System.currentTimeMillis(),c.historyEvents()+1);
        civilizations.put(id,updated);save();return updated;
    }
    public synchronized Optional<Civilization> find(String id){return Optional.ofNullable(civilizations.get(id));}
    public synchronized Collection<Civilization> all(){return List.copyOf(civilizations.values());}
    private Civilization require(String id){Civilization c=civilizations.get(id);if(c==null)throw new IllegalArgumentException("Civilización desconocida: "+id);return c;}
    public synchronized void save(){
        YamlConfiguration y=new YamlConfiguration();for(Civilization c:civilizations.values()){String p="civilizations."+c.id();y.set(p+".name",c.name());y.set(p+".constellation",c.constellationId());y.set(p+".government",c.government().name());y.set(p+".population",c.population());y.set(p+".treasury",c.treasury());y.set(p+".food",c.food());y.set(p+".stability",c.stability());y.set(p+".last-simulation-at",c.lastSimulationAt());y.set(p+".history-events",c.historyEvents());}
        try{if(!plugin.getDataFolder().exists())plugin.getDataFolder().mkdirs();y.save(file);}catch(IOException ex){plugin.getLogger().severe("No se pudo guardar civilizations.yml: "+ex.getMessage());}
    }
    private static long saturatingAdd(long a,long b){return Long.MAX_VALUE-a<b?Long.MAX_VALUE:a+b;}
    private static double clamp(double value,double min,double max){return Math.max(min,Math.min(max,value));}
}
