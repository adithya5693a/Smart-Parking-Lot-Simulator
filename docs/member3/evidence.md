# Member 3 evidence

| Unit | Source and method | Demonstration | ContractTest method |
| --- | --- | --- | --- |
| 1 | parking/api/Preset.java, Preset constructor and cars() | Private final fields and validated construction | presetLimitsApplyPerZoneAndAcrossLot |
| 3 | parking/api/ParkingException.java and StoreException.java, constructors | Checked exceptions preserve the original cause | exceptionsPreserveUnderlyingCause |
| 5 | parking/api/Visit.java, exitMinute() and feePaise() | Nullable Long fields represent an unfinished visit | openVisitHasNeitherExitNorFee |
| 5 | parking/api/Snapshot.java, events() and RaceResult.java, log() | Generic lists are copied before publication | snapshotAndRaceLogAreIndependentOfTheirSource |
| 5 | parking/api/Outcome.java, constructor | OutcomeKind restricts which outcomes carry fees | onlyDeparturesCarryFees |

Run `mvn test`. Engine, thread and integration evidence will follow implementation.
