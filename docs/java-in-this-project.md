# How Java Works in This Project

SkillBridge is a Java 17 application whose job is to turn students, postings and applications into an explainable employability score. Java shows up at every layer.

First, compilation. `javac` reads every `.java` file under `src/main/java`, checks types and emits `.class` bytecode into `out/`. The JVM then executes that bytecode through `java -cp out com.skillbridge.Main`. Because bytecode is platform-neutral, the same `out/` folder runs on a Windows lab laptop and a Linux server unchanged.

Second, structure. Packages (`model`, `repository`, `service`, `cli`) are directories, and package declarations plus imports let the compiler enforce the boundaries: model classes never print, the CLI never computes a score. Static typing catches mistakes at build time: passing a `String` where an `int` belongs fails compilation, not the viva.

Third, object modelling. Encapsulation runs throughout: `Student` keeps a private `Map<String,Integer>` of skill levels and only exposes `setSkillLevel()`, which clamps input to 0–100. `MatchResult` and `SkillGap` are effectively read-only once built, so a score cannot change in the middle of ranking. Enums model closed sets (`ApplicationStatus`, `OpportunityType`, `GapStatus`) and even carry behaviour — `ApplicationStatus.next()` encodes the recruitment pipeline.

Fourth, collections and the algorithm. `SkillMatchEngine` iterates a `List<SkillRequirement>`, accumulates the weighted sum in primitives, and returns results in `ArrayList`/`LinkedHashMap`. Comparator lambdas sort candidates by score, so ranking is data-driven, not hard-coded. Repository lookups return `Optional`, so "no such student" is explicit, not a silent null.

Fifth, I/O and exceptions. `java.nio.file` reads and writes the pipe-delimited files in `data/`, `java.time` stamps applications, and checked exceptions are handled where the user can act: a failed export prints a message instead of crashing the menu.

Finally, the JDK replaces frameworks: the 23 self-tests are plain Java with assert-style checks, and `ReportService` builds an HTML dashboard with `StringBuilder`. Java works here as a typed, packaged, garbage-collected runtime that keeps a team predictable and gives you concrete interview answers.
