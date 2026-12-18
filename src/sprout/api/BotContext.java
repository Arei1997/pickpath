package sprout.api;

public interface BotContext {
    boolean move(Direction direction);
    boolean plant(Crop crop);
    boolean harvest();
    boolean till();
    boolean water();
    void idle();

    boolean canHarvest();
    Crop cropHere();
    boolean isTilled();
    boolean isWatered();
    double secondsUntilRipe();
    int x();
    int y();
    int fieldSize();
    long coins();
    double time();
    void print(String text);
}
