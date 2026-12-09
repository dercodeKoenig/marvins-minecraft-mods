package AOSSteamEngine;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class Config {
    public static Config INSTANCE = new Config();

    public double Boiler_Max_Heat = 800;
    public double Boiler_Max_Pressure = 10;
    public double Boiler_Valve_Max_Output = 2000; // max output of the tank when at max pressure
    public double Boiler_Burn_Fraction_Per_Tick = 1d / 2000; // fraction of the fuel in firebox burning per tick
    public double Boiler_Thermal_Inertia_Per_m2_surface = 5000; // thermal mass of the boiler for 1 square meter of surface

    public double Water_Heat_Capacity = 41870; // how much joule to heat 1 bucket of water by 1 kelvin
    public double Water_Latent_Heat = Water_Heat_Capacity * 100; // how much joule boil 1 bucket of water at boiling temp
    public double Steam_Water_Ratio = 20; // how much mb steam does 1 mb water make

    // the total energy delivered by a piece of fuel is (item burn time) * this
    public double Solid_Fuel_joule_Per_Tick = 4000;

    // if fuel energy drops below this, refuel from inventory
    public double Solid_Firebox_Fuel_Energy_Capacity = 6 * new ItemStack(Items.COAL).getBurnTime(null) * Solid_Fuel_joule_Per_Tick;

}
