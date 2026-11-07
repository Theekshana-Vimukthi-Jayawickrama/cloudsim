# CloudSim Practical 01 — Run කරන ආකාරය

Presentation එකේ basic configuration එක අනුව `Practical01.java` සකස් කර ඇත:
Datacenter 1 → Host 1 → VM 1 → Cloudlet 1.

Code: `modules/cloudsim-examples/src/main/java/org/cloudbus/cloudsim/examples/Practical01.java`

Host: CPU 1 × 1000 MIPS, RAM 2048 MB, bandwidth 10000, storage 1000000.
VM: CPU 1 × 1000 MIPS, RAM 512 MB, bandwidth 1000, image size 10000 MB.
Cloudlet: length 400000 MI, input/output 300 bytes, full utilization.

## 1. Terminal එක open කරන්න

IntelliJ IDEA හි project එක `E:\cloudsim` ලෙස open කර Terminal tab එක භාවිත කරන්න.
නැත්නම් PowerShell open කරන්න. පහත commands PowerShell සඳහාය.

```powershell
cd E:\cloudsim
java -version
javac -version
mvn -version
```

JDK 21 අවශ්‍යයි. මේ පරිගණකයේ Java 21 සහ Maven තිබෙන බව පරීක්ෂා කර ඇත.

## 2. Build කරන්න

Project root එකේ සිට:

```powershell
mvn "-Dmaven.repo.local=E:\cloudsim\.maven-repo" clean install
```

පළමු build එකට dependencies download කිරීමට internet අවශ්‍යයි.
`BUILD SUCCESS` ලැබෙන තුරු ඉන්න. `.maven-repo` යනු මේ project එකට භාවිත කරන dependency cache එකයි;
පහත සියලු commands වලත් ඒ එකම location එක භාවිත කරන්න.

## 3. Default simulation එක run කරන්න

```powershell
mvn "-Dmaven.repo.local=E:\cloudsim\.maven-repo" -pl modules/cloudsim-examples exec:java "-Dexec.mainClass=org.cloudbus.cloudsim.examples.Practical01"
```

Output table එකේ `STATUS = SUCCESS` සහ `VM ID = 0` බලන්න.
`Time(s)` යනු simulated CPU execution time එකයි. Terminal එකේ command එක run වීමට ගිය සැබෑ කාලය නොවේ.
`Start(s)` සහ `Finish(s)` simulation clock එකේ වේලාවන්ය.

## 4. Experiments කරන්න

`-Dexec.args` හි පළමු අගය Cloudlet length (MI), දෙවන අගය VM MIPS ය.
Code එක නැවත edit නොකර වෙන වෙනම runs කරන්න පුළුවන්.

### A — Task size වෙනස් කරන්න

```powershell
# කුඩා task එක: 200000 MI, VM එක 1000 MIPS
mvn "-Dmaven.repo.local=E:\cloudsim\.maven-repo" -pl modules/cloudsim-examples exec:java "-Dexec.mainClass=org.cloudbus.cloudsim.examples.Practical01" "-Dexec.args=200000 1000"

# විශාල task එක: 400000 MI, VM එක 1000 MIPS
mvn "-Dmaven.repo.local=E:\cloudsim\.maven-repo" -pl modules/cloudsim-examples exec:java "-Dexec.mainClass=org.cloudbus.cloudsim.examples.Practical01" "-Dexec.args=400000 1000"
```

### B — VM CPU capacity වෙනස් කරන්න

```powershell
# මන්දගාමී VM එක: 500 MIPS, task එක 400000 MI
mvn "-Dmaven.repo.local=E:\cloudsim\.maven-repo" -pl modules/cloudsim-examples exec:java "-Dexec.mainClass=org.cloudbus.cloudsim.examples.Practical01" "-Dexec.args=400000 500"

# වේගවත් VM එක: 1000 MIPS, task එක 400000 MI
mvn "-Dmaven.repo.local=E:\cloudsim\.maven-repo" -pl modules/cloudsim-examples exec:java "-Dexec.mainClass=org.cloudbus.cloudsim.examples.Practical01" "-Dexec.args=400000 1000"
```

Host CPU එක runs සියල්ලේම 1000 MIPS ලෙස පවතී.
සරල ඇස්තමේන්තුව: `Time ≈ Cloudlet length / VM MIPS`.
Worksheet එකට ලියන්නේ console එකෙන් ලැබුණු measured `Time(s)` අගයන්ය.

මෙම project එකේ run කර පරීක්ෂා කළ ප්‍රතිඵල:

| Run | Cloudlet MI | VM MIPS | Time(s) | Status |
| --- | ---: | ---: | ---: | --- |
| A — Task shorter | 200000 | 1000 | 200.00 | SUCCESS |
| B — Task longer | 400000 | 1000 | 400.00 | SUCCESS |
| C — VM slower | 400000 | 500 | 800.00 | SUCCESS |
| D — VM faster | 400000 | 1000 | 400.00 | SUCCESS |

Task length දෙගුණ කළ විට processing time එක දෙගුණ විය.
එකම task එකට VM MIPS දෙගුණ කළ විට processing time එක අඩක් විය.
මේ සම්බන්ධතාවය මේ එක CPU task එක සහ dedicated VM configuration එකට අදාළය.
Build සහ console output project root එකේ `build-practical01.log` සහ
`run-practical01-*.log` තුළ ඇත. Project tests 180ක් failures/errors නැතිව pass විය.

## Code එකේ පියවර

1. `CloudSim.init(...)`: simulation engine එක initialize කරයි.
2. `createDatacenter()`: physical Host එක සහ Datacenter එක සාදයි.
3. `DatacenterBroker` සහ `Vm`: VM request එක submit කරයි.
4. `Cloudlet`: CPU task එක සාදා VM 0 වෙත assign කර broker එකට submit කරයි.
5. `CloudSim.startSimulation()`: simulation එක ක්‍රියාත්මක කරයි.
6. Broker එකෙන් completed Cloudlet ලබාගෙන results print කරයි.

IntelliJ එකෙන් run කිරීමට Project SDK සහ Maven JVM දෙකම JDK 21 කරන්න;
Maven project එක reload කර `Practical01.main()` අසල කොළ පාට Run button එක click කරන්න.
Run Configuration → Program arguments තුළ `200000 1000` වැනි අගයන් දිය හැක.

## සාමාන්‍ය ගැටලු

- `mvn` / `java` not recognized: PATH පරීක්ෂා කර අලුත් terminal එකක් open කරන්න.
- `release version 21 not supported`: `mvn -version` හි Java runtime එක JDK 21 ද බලන්න.
- `ClassNotFoundException`: project root එකේ build command එක නැවත run කරන්න.
- Dependencies download නොවේ: internet/proxy access පරීක්ෂා කර build command එක නැවත run කරන්න.
- Code edit කළ පසු නැවත build කර run කරන්න.

මෙය simulated cloud එකකි; real AWS/Azure servers සාදන්නේ නැත.
