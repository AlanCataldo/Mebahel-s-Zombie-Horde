package net.mebahel.zombiehorde.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;

/** Exercises the real caret callbacks without bootstrapping a world or renderer. */
public final class HordePickerChecks {
    public static void run() throws Exception {
        for(String kind:java.util.List.of("id","itemId","biomes","dimensions")) {
            HordeRegistryPicker picker=new HordeRegistryPicker(null,kind,id->{});
            var renderer=Screen.class.getDeclaredField("font");renderer.setAccessible(true);
            renderer.set(picker,new Font(id->null,false) {
                @Override public String plainSubstrByWidth(String s,int width){return s.substring(0,Math.min(s.length(),Math.max(0,width/6)));}
                @Override public String plainSubstrByWidth(String s,int width,boolean backwards){return plainSubstrByWidth(s,width);}
            });
            var query=HordeRegistryPicker.class.getDeclaredField("query");query.setAccessible(true);
            picker.panel=600;picker.left=20;
            for(String text:java.util.List.of("","zombie","")) {
                query.set(picker,text);picker.fixed.clear();picker.tabs();
                EditBox field=search(picker);
                if(!field.getValue().equals(text))throw new AssertionError("Search text lost during restoration");
                for(int i=0;i<100;i++) {
                    field.moveCursorTo(i%(text.length()+1),false);
                    field.setHighlightPos((i+1)%(text.length()+1));
                    field.setValue(text);
                    if(search(picker)!=field)throw new AssertionError("Unchanged text rebuilt the picker");
                }
            }
        }
        System.out.println("Picker checks passed: empty/populated search restoration and repeated caret/selection changes in all four catalogues.");
    }
    private static EditBox search(HordeRegistryPicker picker) {
        return (EditBox)picker.fixed.stream().filter(EditBox.class::isInstance).findFirst().orElseThrow();
    }
}
