package AOSSteamEngine;

public class Config {
    public static Config INSTANCE = new Config();

    public double Boiler_Target_Heat = 300+273.15; // the heat where max steam is produced
    public double Boiler_Target_Steam = 10; // mb steam to produce at target heat per bucket of water in tank

    public double Boiler_Thermal_Inertia_Per_Tank_Block = 40000;
    public double Water_Heat_Capacity = 300000; // how much joule to heat 1 bucket of water by 1 kelvin
    public double Water_Latent_Heat = Water_Heat_Capacity * 100; // how much joule boil 1 bucket of water at boiling temp
    public double Steam_Water_Ratio = 20; // how much mb steam does 1 mb water make

    // how much energy a burn tick adds
    public double Solid_Fuel_joule_Per_Tick = 80000;
}
