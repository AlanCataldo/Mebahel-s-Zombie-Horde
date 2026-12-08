package net.mebahel.zombiehorde.client;

import com.google.gson.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

final class TextHelper {
    static Component text(String s){return Component.literal(s);}
    static String entity(String id) {var key=ResourceLocation.tryParse(id);return key!=null&&BuiltInRegistries.ENTITY_TYPE.containsKey(key)?BuiltInRegistries.ENTITY_TYPE.get(key).getDescription().getString():id;}
    static String item(String id) {var key=ResourceLocation.tryParse(id);return key!=null&&BuiltInRegistries.ITEM.containsKey(key)?BuiltInRegistries.ITEM.get(key).getDescription().getString():id;}
    static ItemStack icon(String id) {var key=ResourceLocation.tryParse(id);return key!=null&&BuiltInRegistries.ITEM.containsKey(key)?new ItemStack(BuiltInRegistries.ITEM.get(key)):ItemStack.EMPTY;}
    static String name(JsonObject h,int index){return h.has("name")&&!h.get("name").getAsString().isBlank()?h.get("name").getAsString():"Horde "+(index+1);}
    static String share(JsonObject o,JsonArray list) {long total=0;for(JsonElement e:list)total+=e.getAsJsonObject().get("weight").getAsLong();return String.format(java.util.Locale.FRANCE,"%.1f %%",total==0?0:o.get("weight").getAsDouble()*100/total);}
    static String place(String id) {return switch(id){case "minecraft:overworld"->"Monde normal";case "minecraft:the_nether"->"Nether";case "minecraft:the_end"->"End";default->Component.translatable("biome."+id.replace(':','.')).getString();};}
}
