package pickpath.content;

import pickpath.sim.Simulation;

import java.util.function.Supplier;

/**
 * A playable warehouse. Sandbox levels run forever and pay coins; challenges end
 * when their goal is met and are scored against par for ticks and code size.
 * The config is a supplier so every run starts from a fresh order source.
 */
public record Level(
        String id,
        String title,
        String summary,
        String lesson,
        Supplier<Simulation.Config> config,
        String starterCode,
        Pars tickPars,
        Pars tokenPars) {

    public boolean isSandbox() {
        return tickPars == null;
    }

    public Simulation newSimulation() {
        return new Simulation(config.get());
    }
}
