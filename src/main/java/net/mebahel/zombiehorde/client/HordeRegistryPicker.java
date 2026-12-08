package net.mebahel.zombiehorde.client;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import java.util.*;
import java.util.function.Consumer;

/** Named, searchable catalogues: IDs are supporting information, never required input. */
final class HordeRegistryPicker extends HordeFormScreen {
    private final Screen parent;
    private final String kind,slot;
    private final Consumer<String> select;
    private final List<Entry> entries=new ArrayList<>();
    private String query="";
    private int cursor;
    private boolean recommended=true,loaded;
    private record Entry(String id,String name,ItemStack icon,boolean recommended){}
    HordeRegistryPicker(Screen parent,String kind,Consumer<String> select){this(parent,kind,"",select);}
    HordeRegistryPicker(Screen parent,String kind,String slot,Consumer<String> select){
        super(switch(kind){case "id"->"Choisir une créature";case "itemId"->"Choisir un équipement";case "biomes"->"Choisir un biome";default->"Choisir un monde";});
        this.parent=parent;this.kind=kind;this.slot=slot;this.select=select;
    }
    @Override protected void init(){if(!loaded){load();loaded=true;}rebuild();}
    private void load(){
        if(minecraft.level==null)return;
        if(kind.equals("id")){
            for(ResourceLocation id:BuiltInRegistries.ENTITY_TYPE.keySet()){
                var type=BuiltInRegistries.ENTITY_TYPE.get(id);
                try{if(!(type.create(minecraft.level) instanceof Mob))continue;}catch(RuntimeException ignored){continue;}
                SpawnEggItem egg=SpawnEggItem.byId(type);
                entries.add(new Entry(id.toString(),type.getDescription().getString(),egg==null?ItemStack.EMPTY:new ItemStack(egg),true));
            }
        }else if(kind.equals("itemId")){
            for(ResourceLocation id:BuiltInRegistries.ITEM.keySet()){
                Item item=BuiltInRegistries.ITEM.get(id);if(item==Items.AIR)continue;
                boolean match=switch(slot){
                    case "head","chest","legs","feet"->item instanceof ArmorItem armor&&armor.getEquipmentSlot().getName().equals(slot);
                    case "weapons"->item instanceof SwordItem||item instanceof AxeItem||item instanceof BowItem||item instanceof CrossbowItem||item instanceof TridentItem||item instanceof MaceItem;
                    default->true;
                };
                entries.add(new Entry(id.toString(),item.getDescription().getString(),new ItemStack(item),match));
            }
        }else{
            var ids=kind.equals("biomes")?minecraft.level.registryAccess().registryOrThrow(Registries.BIOME).keySet():minecraft.getConnection().levels().stream().map(ResourceKey::location).collect(java.util.stream.Collectors.toSet());
            for(ResourceLocation id:ids)entries.add(new Entry(id.toString(),TextHelper.place(id.toString()),ItemStack.EMPTY,true));
        }
        entries.sort(Comparator.comparing(Entry::name,String.CASE_INSENSITIVE_ORDER).thenComparing(Entry::id));
    }
    @Override void tabs(){
        EditBox search=addRenderableWidget(new EditBox(font,left,51,panel,20,TextHelper.text("Rechercher par nom")));fixed.add(search);
        search.setMaxLength(128);search.setHint(TextHelper.text("Rechercher par nom ou par mod…"));search.setValue(query);
        setInitialFocus(search);search.moveCursorTo(Math.min(cursor,query.length()),false);
        search.setResponder(value->{
            cursor=search.getCursorPosition();
            // Yarn also notifies this listener when only the caret/selection changes.
            if(value.equals(query))return;
            query=value;scroll=0;rebuild();
        });
    }
    @Override void content(){
        String needle=query.toLowerCase(Locale.ROOT);
        List<Entry> visible=entries.stream().filter(e->(!kind.equals("itemId")||!recommended||e.recommended)&&(e.name.toLowerCase(Locale.ROOT).contains(needle)||e.id.toLowerCase(Locale.ROOT).contains(needle))).toList();
        info(visible.size()+" résultat(s)",kind.equals("id")?"Seules les créatures compatibles avec les hordes sont proposées.":"Cliquez sur Choisir ; aucun identifiant à recopier.");
        for(Entry e:visible)action(e.name,e.id,"Choisir",e.icon,()->{select.accept(e.id);minecraft.setScreen(parent);});
        if(visible.isEmpty())info("Aucun résultat","Essayez un nom plus court ou affichez tous les objets.");
    }
    @Override void footerButtons(){
        if(kind.equals("itemId")){
            footer(recommended?"Afficher tous les objets":"Objets recommandés",0,2,()->resetScroll(()->recommended=!recommended),true);
            footer("Annuler",1,2,this::onClose,true);
        }else footer("Annuler",0,1,this::onClose,true);
    }
    @Override public void onClose(){minecraft.setScreen(parent);}
}
