package ARLib.utils;

import net.minecraft.resources.ResourceLocation;

public class RecipePart {
    public String id = "";       // id/tag
    public int amount = 1;         // how often to 'roll the dice' / max num

    public RecipePart(String id, int num) {
        this.id = id;
        this.amount = num;
    }

    public RecipePart(String id) {
        this.id = id;
    }

    public RecipePart() {
    }

    // parse from namespace:path:count, minecraft:stick:4 / c:ingots/iron:3
    // or parse with probability namespace:path:count:p
    public static RecipePart loadFromString(String s) {
        String[] parts = s.split(":");
        if (parts.length == 3 || parts.length == 2) {
            RecipePart r = new RecipePart();
            r.id = parts[0] + ":" + parts[1];
            r.amount = parts.length == 3 ? Integer.parseInt(parts[2]) : 1;
            return r;
        }
        if (parts.length == 4) {
            RecipePartWithProbability r = new RecipePartWithProbability();
            r.id = parts[0] + ":" + parts[1];
            r.amount = Integer.parseInt(parts[2]);
            r.p = Float.parseFloat(parts[3]);
            return r;
        }
        return null;
    }
}
