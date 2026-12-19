package AOSSteamEngine;

public class Config {
    public static Config INSTANCE = new Config();

    public double Boiler_Target_Heat = 300 + 273.15; // the heat where target steam is produced
    public double Boiler_Target_Steam = 50; // mb steam to produce at target heat per bucket of water in tank

    public double Boiler_Thermal_Inertia_Per_Tank_Block = 40000;
    public double Water_Heat_Capacity = 300000; // how much joule to heat 1 bucket of water by 1 kelvin
    public double Water_Latent_Heat = Water_Heat_Capacity * 100; // how much joule boil 1 bucket of water at boiling temp
    public double Steam_Water_Ratio = 50; // how much mb steam does 1 mb water make

    public double Solid_Fuel_joule_Per_Tick = 50000; // how much energy a burn tick adds
    public double Solid_Burn_Time_Multiplier = 2; // make stuff burn longer or large boilers would be too expensive

    public int Liquid_Firebox_Capacity = 4000; // how much liquid fuel (mb) a liquid firebox can hold
    public int Liquid_Firebox_Extract_Per_Burn = 20; // how much liquid fuel (mb) is drawn each time burn is replenished

    public int pipeCapacity = 5000;
    public int pipeFlowRate = 500;

    public double Steam_Engine_Pressure_Chamber_Capacity = 2000; // how much steam fits in the pressure chamber
    public double Steam_Engine_Steam_Loss_Per_Tick_Per_Bucket = 2; // relative to the pressure buffer, how much steam is lost per tick because it cools back to water (or a single boiler could drive 100 flywheels with max force)
    public double Steam_Engine_Max_Torque = 1800;
    public int Steam_Engine_Pressure_Buffer = 30000; // usually you would have boiler and pipes under pressure...
}
