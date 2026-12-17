# Member 3 rehearsal

## Two-minute walkthrough

1. Show the [design diagram](design.md). Point to ParkingApi as the dashboard's entry point and ParkingStore as the boundary for durable changes. The practice run uses a fake store.
2. Run `mvn clean test`. On macOS, run `java -cp target/classes:target/test-classes parking.core.CoreDemo`. Windows users can use `java -cp "target/classes;target/test-classes" parking.core.CoreDemo`.
3. Point to C01. The practice preset deliberately has one car slot. KA01 enters, KA02 waits and a second request for KA02 is rejected even though it requests a bike slot.
4. Advance three simulated minutes in CoreDemo. KA01 owes 3 × 200 = 600 paise (₹6). KA02 takes C01 at minute 3. Time spent waiting is free. Stopping leaves KA02 unfinished.
5. Show the two race counts. Both unsafe threads report a claim. The synchronized trial has exactly one winner. Show the separate live concurrency test in ParkingEngineTest.
6. For real workers, run `mvn "-Dtest=ParkingEngineTest#liveWorkersTickGenerateStopAndRestart" test`. The practice demo uses a manual clock so its fees are repeatable.

## Viva questions

**Why two locks?** Starting another session must wait until shutdown finishes. Workers need the state lock to finish a last tick or command. Holding that lock during join would risk a deadlock.

**What does start() do that run() alone cannot?** Thread.start() schedules a new execution thread that calls run(). Calling run() directly executes on the caller's thread. A stopped Thread cannot be started twice. Priority is only a scheduling hint.

**Where are the four OOP pillars?** ParkingSlot protects its occupant. Vehicle defines an abstract type. ElectricCar inherits from Car. Calling fee(long) through Vehicle selects the concrete implementation at runtime. Overloading selects a signature at compile time.

**Why is the minimum charge one minute?** A zero-minute exit calls the default fee() overload, which delegates to fee(1). Each subtype supplies its own rate. Integer paise avoid floating-point currency errors.

**What if storage fails?** A failed insert leaves the slot free. A failed close leaves it occupied. A failed promotion after a successful close preserves payment and queue position.

**How are objects passed?** Java copies reference values. EngineState and its indexes refer to the same slot. Reassigning a method parameter cannot replace the caller’s reference. Snapshot lists and their elements expose no mutable slot objects.

**How do you demonstrate bytecode?** After compiling, run `javap -c -classpath target/classes parking.core.Car`. The compiler writes JVM bytecode to .class files. The JVM executes it and reclaims unreachable objects when needed. No explicit garbage collection is necessary.

## Integrated team presentation

Start Demo Lot (3 bikes, 6 cars, 2 EVs). Fill a zone, show a waiting request and release a slot. Toggle auto traffic, show the clock, run the race lab, then stop and check worker status. Hand over to Member 2 for history, preset CRUD, export and reopen. Use the [integrated screenshots](../screens/) and [test results](../verification.md) as supporting evidence.
