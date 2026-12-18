# Member 3 evidence

| Unit | Source and method | Demonstration | Test |
| --- | --- | --- | --- |
| 1 | parking/api/Preset.java, Preset constructor and cars() | Private final fields and validated construction | presetLimitsApplyPerZoneAndAcrossLot |
| 3 | parking/api/ParkingException.java and StoreException.java, constructors | Checked exceptions preserve the original cause | exceptionsPreserveUnderlyingCause |
| 5 | parking/api/Visit.java, exitMinute() and feePaise() | Nullable Long fields represent an unfinished visit | openVisitHasNeitherExitNorFee |
| 5 | parking/api/Snapshot.java, events() and RaceResult.java, log() | Generic lists are copied before publication | snapshotAndRaceLogAreIndependentOfTheirSource |
| 5 | parking/api/Outcome.java, constructor | OutcomeKind restricts which outcomes carry fees | onlyDeparturesCarryFees |
| 1 | parking/core/EngineState.java, addZone(), utilization() | Shared slot references populate the array and sorted sets. Casting before division preserves percentages. | EngineStateTest.ratesAndLowestAvailableSlot |
| 1 | parking/core/EventBuffer.java, newestFirst() | Copy the stack and pop the copy to preserve the original events. | EngineStateTest.auditIsCappedAndReadingItDoesNotConsumeEvents |
| 1 | parking/app/Main.java, parse() | Read the command-line array, validate --db and handle --help. | MainTest.rejectsMalformedArguments |
| 2 | parking/core/Vehicle.java, create(), getPlate(), description() | Abstract base class implements Chargeable and Describable. The final getter preserves plate identity. Bike and Car extend Vehicle. ElectricCar extends Car. | VehicleTest.pricesDispatchThroughBaseReference |
| 2 | parking/core/Chargeable.java, fee(), charge(), billableMinutes() | Default, static and private interface methods enforce a one-minute minimum. EngineState.depart selects an overload and the vehicle overrides fee(long). | EngineStateTest.ratesAndLowestAvailableSlot |
| 3 | parking/core/PlateValidator.java, normalize(), hasPrefix() | Character boxing, ASCII validation, substring comparison and checked InvalidPlateException. | VehicleTest.asciiOnly, LifecycleTest.demoPresetHasElevenSlotsAndIndependentGatePrefixes |
| 4 | parking/core/ParkingEngine.java, newWorkers(), trafficStatus(), finish() | GateWorker extends Thread. GateTask and ClockTask implement Runnable. Observe priority and liveness, interrupt and join. | ParkingEngineTest.liveWorkersTickGenerateStopAndRestart |
| 4 | parking/core/ParkingEngine.java, start(), stop(), arrive() | Lifecycle and state locks serialize transitions and prevent duplicates. | LifecycleTest.closingSessionIsReadableAndNewStartWaitsForShutdown, ParkingEngineTest.concurrentArrivalsHaveOneWinner |
| 4 | parking/core/RaceConditionLab.java, Trial.unsafe(), Trial.safe() | Compare forced stale reads with synchronized check and claim. | ParkingEngineTest.repeatedRaceIsIsolated |
| 5 | parking/core/EngineState.java, arrive(), promote(), snapshot() | HashMap visits, HashSet queued plates, TreeMap slots, TreeSet free spaces, LinkedList queue, Iterator removal and ArrayList snapshots. | EngineStateTest.firstCompatibleRequestSkipsOtherZonesAndPaysOnlyAfterAdmission |
| 5 | parking/core/EngineState.java, utilization() and parking/core/ParkingEngine.java, trafficStatus() | Pair holds typed counters and percentages or a Boolean and worker list. Values are boxed and unboxed by Java. | EngineStateTest.ratesAndLowestAvailableSlot, ParkingEngineTest.snapshotsAndRestart |

Paths are relative to `src/main/java`. Test classes are under `src/test/java`. The first five rows use ContractTest. Run `mvn clean test` and inspect `target/surefire-reports` for the current results.
