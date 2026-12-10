# Noor’s Part C module

## Java 17 build

Use Temurin 17 and IntelliJ’s bundled Maven from the repository root:

```sh
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
export HOTELHUB_MAVEN="/Applications/IntelliJ IDEA.app/Contents/plugins/maven-plugin/lib/maven3/bin/mvn"
sh hotelhub-app/src/isolated-test/run.sh
```

The runner copies the application to a temporary workspace, then supplies test doubles for the missing teammate contracts. Those doubles and their tests live outside Maven’s standard source directories. After the real contracts land, use `"$HOTELHUB_MAVEN" -f hotelhub-app/pom.xml test` for the integrated app.

## Team integration

- **Startup.** `Main` loads the room file into one `RoomRepository`. Share that repository with booking, housekeeping, and reporting so room status changes stay visible across roles. Register new room types in the factory map in `Main`.
- **Naeem.** Supply `model.BookingBuilder`, `DateRange`, `BookingExtra`, `MembershipLevel`, `Booking` and `repository.BookingRepository`. Build `PricingContext(room, dates, membership, extras)` in `BookingBuilder.pricingContext()`. Call `PricingService.calculate(builder)` when creating a booking and store the returned `Money` as the booking total. Bookings expose `getDates()`, `getTotal()`, `countsForOccupancy()` and `countsForRevenue()`. Booking logic rejects maintenance bookings and dirty check-ins.
- **Kinda.** Supply `payment.PaymentService`, `PaymentGateway`, `RefundRecord` and `repository.RefundRepository`. The report sums `RefundRecord.amount()` over the successful positive refunds returned by `findByMonth(YearMonth)`. The manager uses `PaymentService.setGateway` with injected adapters. Keep the original provider on receipts for refunds.
- **Composition.** Register the three priced extras in `PriceCalculatorFactory` using their decorator constructors. Construct a shared `PricingService` with `StandardPricing` as the default. Construct `ReportService` with the shared room, booking and refund repositories. Pass those services, the two pricing policies, the two payment adapters, a `TextReportExporter`, and the console streams to `ManagerMenu`. Call `run()` from the manager role of the team console.
- **Checkpoint.** Reporting counts eligible room-nights within the month and uses all rooms for capacity. Eligible revenue follows check-in month and refunds follow transaction month. These month-attribution and occupancy-eligibility rules are provisional and await instructor confirmation. An empty hotel displays 0.00% occupancy. The displayed percentage uses two decimal places.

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
