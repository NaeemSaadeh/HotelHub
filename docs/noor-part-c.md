# Noor’s Part C module

## Java 17 build

### macOS isolated tests

Use Temurin 17 and IntelliJ’s bundled Maven from the repository root:

```sh
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
export HOTELHUB_MAVEN="/Applications/IntelliJ IDEA.app/Contents/plugins/maven-plugin/lib/maven3/bin/mvn"
sh hotelhub-app/src/isolated-test/run.sh
```

The runner copies the application to a temporary workspace and supplies test doubles for the missing teammate contracts. Those doubles and their tests live outside Maven’s standard source directories.

### Windows setup with PowerShell

1. Install an Eclipse Temurin **JDK 17** and extract the Apache Maven binary distribution into a folder such as `C:\Tools`.
2. Open PowerShell in the repository root. Replace the two example installation paths with your actual directories. Set `JAVA_HOME` to the JDK directory that contains `bin`.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-17'
$mavenHome = 'C:\Tools\apache-maven'
$env:Path = "$env:JAVA_HOME\bin;$mavenHome\bin;$env:Path"
java -version
mvn.cmd -v
```

Both commands should report Java 17. These environment settings apply to the current PowerShell session. For new terminals, configure the same paths in Windows Environment Variables and reopen IntelliJ.

### Windows isolated tests

Run the following in the same PowerShell session from the repository root. It compiles and tests a temporary copy with the same test doubles as the macOS runner.

```powershell
$app = (Resolve-Path .\hotelhub-app).Path
$suite = Join-Path $app 'src\isolated-test'
$work = Join-Path $env:TEMP ("hotelhub-tests-" + [guid]::NewGuid())
$src = Join-Path $work 'src'

Get-ChildItem "$suite\fixtures" -Recurse -Filter '*.java' | ForEach-Object {
    $relative = $_.FullName.Substring("$suite\fixtures\".Length)
    if (Test-Path (Join-Path "$app\src\main\java" $relative)) {
        throw "Real contract already present at $relative. Use the integrated build when the team contracts are ready."
    }
}

New-Item -ItemType Directory -Path $src -Force | Out-Null
Copy-Item "$app\pom.xml", '.\rooms.txt' -Destination $work
Copy-Item "$app\src\main", "$app\src\test" -Destination $src -Recurse
Copy-Item "$suite\fixtures\*" -Destination "$src\main\java" -Recurse -Force
Copy-Item "$suite\tests\*" -Destination "$src\test\java" -Recurse -Force

mvn.cmd -f "$work\pom.xml" test
```

### Integrated build and application

Wait until the production booking, payment and refund classes land before running the normal Maven build. Full console execution also requires the team to connect the roles and services in `hotelhub.Main`. The current startup code loads the rooms.

- **macOS.** From the repository root, keep the Java and Maven settings above. Run `"$HOTELHUB_MAVEN" -f hotelhub-app/pom.xml test`, then run `"$JAVA_HOME/bin/java" -cp hotelhub-app/target/classes hotelhub.Main`.
- **Windows.** From the repository root, run `mvn.cmd -f .\hotelhub-app\pom.xml test`, then run `java -cp .\hotelhub-app\target\classes hotelhub.Main`.
- **IntelliJ.** Open `hotelhub-app/pom.xml` as a Maven project. Set **Project SDK** to JDK 17. Under **Build Tools → Maven**, select Bundled Maven or your Apache Maven installation and set **Runner → JRE** to JDK 17. Configure an Application run target for `hotelhub.Main` with the repository root as the working directory so it can read `rooms.txt`. To run the isolated tests in the integrated terminal on Windows, select PowerShell and use the temporary-copy commands above.

## Team integration

- **Startup.** `Main` loads the room file into one `RoomRepository`. Share that repository with booking, housekeeping, and reporting so room status changes stay visible across roles. Register new room types in the factory map in `Main`.
- **Naeem.** Supply `model.BookingBuilder`, `DateRange`, `BookingExtra`, `MembershipLevel`, `Booking` and `repository.BookingRepository`. Build `PricingContext(room, dates, membership, extras)` in `BookingBuilder.pricingContext()`. Call `PricingService.calculate(builder)` when creating a booking and store the returned `Money` as the booking total. Bookings expose `getDates()`, `getTotal()`, `countsForOccupancy()` and `countsForRevenue()`. Booking logic rejects maintenance bookings and dirty check-ins.
- **Kinda.** Supply `payment.PaymentService`, `PaymentGateway`, `RefundRecord` and `repository.RefundRepository`. The report sums `RefundRecord.amount()` over the successful positive refunds returned by `findByMonth(YearMonth)`. The manager uses `PaymentService.setGateway` with injected adapters. Keep the original provider on receipts for refunds.
- **Composition.** Register the three priced extras in `PriceCalculatorFactory` using their decorator constructors. Construct a shared `PricingService` with `StandardPricing` as the default. Construct `ReportService` with the shared room, booking and refund repositories. Pass those services, the two pricing policies, the two payment adapters, a `TextReportExporter`, and the console streams to `ManagerMenu`. Call `run()` from the manager role of the team console.

After integration, build with Maven’s normal sources. Move the isolated scenario coverage into the normal test suite using the real booking builder, repositories, state classes and payment service. Verify P5 with a saved booking, verify L3 with real booking validation, and verify provider selection and original-provider refunds. Compare cross-month reports against real booking states and stored refunds. The current 21 isolated tests remain available while those production dependencies are missing.

## Monthly reporting rules

The assignment’s B1 Reports section defines occupancy as booked room-nights divided by the number of rooms times days in the month. It defines revenue as the sum of `CONFIRMED`, `CHECKED_IN` and `CHECKED_OUT` booking totals minus refunds. Both results must be displayed in the console and exported to a text file.

| Rule | Current code and team contract | Instructor confirmation |
| --- | --- | --- |
| Occupancy numerator | Count eligible booking nights that fall within the selected month. The booking interval includes check-in and excludes checkout. The shared contract provisionally excludes `PENDING`, `CANCELLED` and `NO_SHOW` through `countsForOccupancy()`. | Confirm which booking states count and that cross-month stays are split by nights in each month. |
| Occupancy capacity | Use every room, including those under maintenance, times the calendar days in the month. Display 0.00% for zero capacity and display percentages to two decimals. | Confirm the team’s zero-capacity and display conventions if required. |
| Revenue | The shared contract implements the assignment’s eligible states through `countsForRevenue()`. The service attributes the full booking total to the check-in month and deducts successful refunds in the refund transaction month. | Confirm check-in-month attribution for cross-month stays and refund-month attribution when the booking and refund fall in different months. |

## شرح مبسّط للمناقشة

- **`Main`** يبدأ تشغيل البرنامج. الدالة `main` تسجّل المصانع وتقرأ ملف الغرف وتحفظها في المستودع.
- **`Room`** يمثّل بيانات أي غرفة. `getNumber` و`getStatus` تعرضان رقمها وحالتها، و`setStatus` تغيّر الحالة، و`charges` تحسب سعر الإقامة. الدالة المساعدة `nightlyCharges` تتحقق من عدد الليالي وتضربه في السعر.
- **`SingleRoom`، `DoubleRoom`، `SuiteRoom`** تطبّق كل منها `charges` حسب نوعها. الغرفة المزدوجة تشمل الفطور والجناح يشمل خدمة الخادم وسلة ترحيب تُحسب مرة واحدة.
- **`RoomStatus`** يحدّد الحالات المتاحة للغرفة، من متاحة إلى مشغولة أو متّسخة أو تحت الصيانة.
- **`RoomFactory`** توحّد إنشاء الغرف. `create` ينشئ الغرفة ثم يضبط حالتها. كل من `SingleRoomFactory` و`DoubleRoomFactory` و`SuiteRoomFactory` تطبّق `makeRoom` لإنشاء نوعها.
- **`RoomLoader`** تقرأ `load` الملف وتُرجع قائمة الغرف. `parse` تفصل حقول السطر وتختار المصنع المسجّل. **`RoomLoadException`** تحمل رسالة الخطأ ورقم السطر والسبب.
- **`RoomRepository` و`InMemoryRoomRepository`** يحدّد الأول عمليات التخزين وينفّذها الثاني في الذاكرة. `save` يحفظ الغرفة، و`findById` يبحث بالرقم، و`findAll` يعرض قائمة الغرف.
- **`Money`** قيمة مالية ثابتة تُقرّب إلى منزلتين. `amount` تعيد القيمة، و`add` و`subtract` تعيدان قيمة جديدة.
- **`PricingContext`** يجمع الغرفة والفترة والعضوية والإضافات. `room` و`dates` و`membership` و`extras` تعرض بياناته، و`nights` و`checkIn` تعرضان طول الإقامة وتاريخ بدايتها.
- **`PriceCalculator` و`BaseRoomPrice`** يحدّد الأول دالة `calculate`، ويستخدم الثاني سعر الغرفة الأساسي لتنفيذها.
- **`ExtraDecorator`** يحتفظ بالحاسبة التي يغلّفها. `calculate` في **`ExtraBedDecorator`** تضيف تكلفة السرير عن كل ليلة، وفي **`AirportPickupDecorator`** تضيف تكلفة التوصيل مرة واحدة، وفي **`LateCheckoutDecorator`** تضيف تكلفة المغادرة المتأخرة مرة واحدة.
- **`PriceCalculatorFactory`** تستخدم `create` لتركيب الإضافات المطلوبة حول الحاسبة الأساسية.
- **`PricingStrategy`** تحدّد دالة `adjust`. **`StandardPricing`** تطبّق الموسم وطول الإقامة والعضوية بالترتيب، و**`RamadanPricing`** تطبّق معامل عرض رمضان.
- **`PricingService`** تحسب `calculate` السعر مع الإضافات وسياسة التسعير وضريبة القيمة المضافة، ثم تُرجع السعر النهائي. `setStrategy` تبدّل السياسة للحسابات القادمة.
- **`ReportService`** تحسب `generate` الإيراد والإشغال للشهر، وتقصّ `nightsInMonth` فترة الحجز على حدود الشهر.
- **`MonthlyReport`** يحتوي الشهر وليالي الحجز والسعة ونسبة الإشغال والإيراد. `asText` تجهّز النص للعرض والحفظ.
- **`ReportExporter` و`TextReportExporter`** يحدّد الأول دالة `export`، ويكتب الثاني التقرير إلى ملف نصي.
- **`ManagerMenu`** تعرض `run` الخيارات وتنفّذ اختيار المدير. `report` تقرأ الشهر ثم تعرض أو تحفظ التقرير.
