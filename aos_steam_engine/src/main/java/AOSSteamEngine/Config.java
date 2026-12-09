package AOSSteamEngine;

public class Config {
    public static Config INSTANCE = new Config();

    public double Boiler_Max_Heat = 800;
    public double Boiler_Max_Pressure = 10;
    public double Boiler_Burn_Fraction_Per_Tick = 1d / 800; // fraction of the fuel in firebox burning per tick
    public double Solid_Fuel_joule_Per_Tick = 4000; // the total energy delivered by a piece of fuel is (item burn time) * this
    public double Water_Heat_Capacity = 41870; // how much joule to heat 1 bucket of water by 1 kelvin
    public double Water_Latent_Heat = Water_Heat_Capacity * 100; // how much joule boil 1 bucket of water at boiling temp
    public double Boiler_Thermal_Inertia_Per_m2_surface = 5000; // thermal mass of the boiler for 1 square meter of surface
    public double Steam_Water_Ratio = 5; // how much mb steam does 1 mb water make
}
