package parking.core;

import parking.api.*;

import java.util.List;

/** Standalone rehearsal with an in-memory store and a manually advanced clock. */
public final class CoreDemo {
    private CoreDemo() {}

    public static void main(String[] args) throws ParkingException {
        ParkingEngine engine = new ParkingEngine(new FakeStore(), ignored -> List.of());
        engine.start(new Preset("", "Practice", 1, 1, 1));
        try {
            System.out.println("Practice session | Test store | Manual clock");
            System.out.println(engine.arrive("ka01", VehicleType.CAR).message());
            System.out.println(engine.arrive("KA02", VehicleType.CAR).message());
            System.out.println(engine.arrive("KA02", VehicleType.BIKE).message());
            for (int i = 0; i < 3; i++) engine.tick();
            Outcome exit = engine.depart("KA01");
            System.out.println(exit.message() + " | " + exit.feePaise() + " paise");
            for (SlotView slot : engine.snapshot().slots()) {
                System.out.println(slot.id() + "  " + (slot.plate().isEmpty() ? "free" : slot.plate()));
            }
            for (String line : engine.runRaceDemo().log()) System.out.println(line);
        } finally {
            engine.stop();
        }
        Snapshot end = engine.snapshot();
        System.out.println(end.state() + " | Completed revenue " + end.revenuePaise() + " paise");
    }
}
