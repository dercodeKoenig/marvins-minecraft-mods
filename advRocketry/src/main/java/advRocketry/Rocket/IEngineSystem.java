package advRocketry.Rocket;

public interface IEngineSystem {
    // TODO, individual engine systems like nuclear / monoprop / maybe other in future? ion thruster?
    //

    int getFuel();

    int getMaxFuelRate();

    double getMaxThrust();

    void burnFuel(int amount);
}
