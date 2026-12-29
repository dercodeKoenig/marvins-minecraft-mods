package BetterResearchStation.JEI;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.world.item.ItemStack;

/**
 * Bridge between the mod's custom GUIs and JEI's runtime API.
 *
 * JEI does not auto-hook custom Screens (like ARLib's ModularScreen), so instead of
 * trying to fake a container hook, we use JEI's official runtime API:
 *  - {@link BetterResearchStation.JEI.myPlugin} captures the IJeiRuntime via
 *    {@code IModPlugin.onRuntimeAvailable} (this class is only ever loaded when JEI is installed)
 *  - GUI code calls {@link #openHowToObtain(ItemStack)}, guarded by a ModList check at the call site
 */
public class JeiHooks {

    /** Set by myPlugin.onRuntimeAvailable when JEI is loaded; null when JEI is absent. */
    public static volatile IJeiRuntime RUNTIME = null;

    /**
     * Opens JEI's recipe view focused on recipes that produce the given stack,
     * i.e. "how to obtain this item". No-op if JEI is not installed or the stack is empty.
     */
    public static void openHowToObtain(ItemStack stack) {
        IJeiRuntime runtime = RUNTIME;
        if (runtime == null || stack == null || stack.isEmpty()) return;
        IFocus<?> focus = runtime.getJeiHelpers().getFocusFactory()
                .createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack.copyWithCount(1));
        runtime.getRecipesGui().show(focus);
    }
}