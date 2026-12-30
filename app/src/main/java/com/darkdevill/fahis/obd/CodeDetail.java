package com.darkdevill.fahis.obd;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The long explanation for a code: what it means, the ranked likely causes, what
 * to check first, whether it is safe to keep driving, a typical Egyptian repair
 * cost marked as an estimate, and video searches for that specific fault.
 *
 * Costs are workshop prices in Egyptian pounds for 2026, written as ranges on
 * purpose: the same fault costs very different money depending on the car and
 * the shop, and a single number would be a guess dressed up as a fact.
 */
public final class CodeDetail {

    public static final class Detail {
        public final String code;
        public final TroubleCode code_info;
        public final List<String> causesEn;
        public final List<String> causesAr;
        public final List<String> checkEn;
        public final List<String> checkAr;
        public final boolean safeToDrive;
        public final String driveEn;
        public final String driveAr;
        public final int costMinEgp;
        public final int costMaxEgp;
        public final List<String> videos;
        public final boolean detailed;

        Detail(String code, TroubleCode code_info, List<String> causesEn, List<String> causesAr,
               List<String> checkEn, List<String> checkAr, boolean safeToDrive, String driveEn, String driveAr,
               int costMinEgp, int costMaxEgp, List<String> videos, boolean detailed) {
            this.code = code;
            this.code_info = code_info;
            this.causesEn = causesEn;
            this.causesAr = causesAr;
            this.checkEn = checkEn;
            this.checkAr = checkAr;
            this.safeToDrive = safeToDrive;
            this.driveEn = driveEn;
            this.driveAr = driveAr;
            this.costMinEgp = costMinEgp;
            this.costMaxEgp = costMaxEgp;
            this.videos = videos;
            this.detailed = detailed;
        }

        public String costRange() {
            if (costMinEgp <= 0 && costMaxEgp <= 0) {
                return "not estimated";
            }
            return costMinEgp + " - " + costMaxEgp + " EGP (estimate)";
        }
    }

    private static final Map<String, Detail> DETAILS = new HashMap<>();

    /** Cylinder misfire codes share every word except the cylinder number. */
    private static void cylinderMisfire(int cylinder, int min, int max) {
        put("P030" + cylinder,
                Arrays.asList("Spark plug on cylinder " + cylinder, "Ignition coil on cylinder " + cylinder,
                        "Injector on cylinder " + cylinder, "Compression loss on cylinder " + cylinder),
                Arrays.asList("بوجيه الأسطوانة " + cylinder, "كويل الأسطوانة " + cylinder,
                        "بخاخ الأسطوانة " + cylinder, "فقد ضغط في الأسطوانة " + cylinder),
                Arrays.asList("Swap the coil and plug with another cylinder and see whether the misfire moves with them",
                        "Compression test on cylinder " + cylinder),
                Arrays.asList("بدل الكويل والبوجيه مع أسطوانة أخرى وشوف إذا كان العطل انتقل معاهم",
                        "قياس الضغط في الأسطوانة " + cylinder),
                false,
                "No. Drive it to the workshop only, slowly, and not on a long trip.",
                "لا. تحرك بها إلى الورشة فقط وببطء، وليس في مشوار طويل.",
                min, max);
    }



    private static void put(String code, List<String> causesEn, List<String> causesAr, List<String> checkEn,
                            List<String> checkAr, boolean safe, String driveEn, String driveAr, int min, int max) {
        DETAILS.put(code, new Detail(code, Dtc.describe(code), causesEn, causesAr, checkEn, checkAr, safe,
                driveEn, driveAr, min, max, videosFor(code), true));
    }

    static {
        put("P0300",
                Arrays.asList("Worn spark plugs or coils", "Vacuum leak after the air flow meter",
                        "Low fuel pressure or a weak pump", "Injector not spraying evenly", "Mechanical fault: valve or head gasket"),
                Arrays.asList("بوجيهات أو كويلات تالفة", "تسريب هواء بعد حساس التدفق",
                        "ضغط وقود منخفض أو طرمبة ضعيفة", "بخاخ لا يرش بالتساوي", "عطل ميكانيكي: بلف أو وجه رأس"),
                Arrays.asList("Read the misfire counters per cylinder while idling", "Check the plugs and coils on the affected cylinders",
                        "Spray carburetor cleaner around the intake for a leak"),
                Arrays.asList("اقرأ عدادات الاحتراق لكل أسطوانة والموتور واقف", "افحص البوجيهات والكويلات في الأسطوانات المتأثرة",
                        "رش سبراي تنظيف حول مجمع السحب للكشف عن تسريب"),
                false,
                "No. A misfiring engine pours unburnt fuel into the catalyst, which can destroy it, and the car can lose power suddenly.",
                "لا. المحرك الذي يحترق فيه الوقود بشكل غير منتظم يرسل وقودا غير محترق إلى المحول الحفاز وقد يتلفه، وقد تفقد السيارة قوتها فجأة.",
                1200, 9000);

        put("P0301",
                Arrays.asList("Spark plug on cylinder 1", "Ignition coil on cylinder 1", "Injector on cylinder 1",
                        "Compression loss on cylinder 1"),
                Arrays.asList("بوجيه الأسطوانة 1", "كويل الأسطوانة 1", "بخاخ الأسطوانة 1", "فقد ضغط في الأسطوانة 1"),
                Arrays.asList("Swap the coil and plug with another cylinder and see whether the misfire moves",
                        "Compression test on cylinder 1"),
                Arrays.asList("بدل الكويل والبوجيه مع أسطوانة أخرى وشوف إذا كان العطل انتقل معاهم",
                        "قياس الضغط في الأسطوانة 1"),
                false,
                "No. Drive it to the workshop only, slowly, and not on a long trip.",
                "لا. تحرك بها إلى الورشة فقط وببطء، وليس في مشوار طويل.",
                350, 4000);

        put("P0171",
                Arrays.asList("Unmetered air entering after the air flow meter", "Dirty or failing air flow meter",
                        "Weak fuel pump or clogged fuel filter", "Leaking intake gasket", "Exhaust leak before the oxygen sensor"),
                Arrays.asList("هواء غير محسوب يدخل بعد حساس التدفق", "حساس تدفق الهواء متسخ أو تالف",
                        "طرمبة بنزين ضعيفة أو فلتر مسدود", "جوان مجمع السحب به تسريب", "تسريب في العادم قبل حساس الأكسجين"),
                Arrays.asList("Look at the long term fuel trim at idle and at 2500 rpm",
                        "Smoke test the intake", "Check fuel pressure"),
                Arrays.asList("اقرأ تصحيح الوقود طويل المدى في التباطؤ وعند 2500 لفة", "اختبار دخان لمجمع السحب", "قياس ضغط البنزين"),
                true,
                "Usually yes for short trips, but the engine runs hot and lean and that is not healthy for the valves.",
                "غالبا نعم للمشاوير القصيرة، لكن المحرك يعمل فقيرا وحرارته ترتفع وهذا ليس صحيا للبلف.",
                300, 3500);

        put("P0420",
                Arrays.asList("Catalyst worn out", "Rear oxygen sensor reading wrong", "Exhaust leak before the catalyst",
                        "An underlying misfire or rich mixture that killed the catalyst"),
                Arrays.asList("المحول الحفاز تالف", "حساس الأكسجين الخلفي قراءته غلط", "تسريب في العادم قبل المحول",
                        "عطل أساسي في الاحتراق أو خلطة غنية أتلفت المحول"),
                Arrays.asList("Compare the front and rear oxygen sensor signals", "Check for exhaust leaks",
                        "Fix any misfire or fuel trim fault first"),
                Arrays.asList("قارن إشارة حساس الأكسجين الأمامي والخلفي", "افحص تسريبات العادم", "أصلح أي عطل احتراق أو تصحيح وقود أولا"),
                true,
                "Yes. It is an emissions fault, not a safety fault. It will fail an emissions test.",
                "نعم. هو عطل في منظومة العادم وليس عطلا في الأمان، لكنه سيرسب في اختبار الانبعاثات.",
                2500, 12000);

        put("P0128",
                Arrays.asList("Thermostat stuck open", "Coolant temperature sensor reading low", "Low coolant level"),
                Arrays.asList("الثرموستات مفتوح باستمرار", "حساس حرارة سائل التبريد يقرأ منخفضا", "مستوى سائل التبريد منخفض"),
                Arrays.asList("Watch the coolant temperature from a cold start: it should reach about 90 C in a few minutes",
                        "Check the coolant level and the sensor wiring"),
                Arrays.asList("راقب حرارة سائل التبريد من بداية باردة: المفروض توصل حوالي 90 درجة في دقائق",
                        "افحص مستوى السائل وتوصيلات الحساس"),
                true,
                "Yes. The engine runs cold, which wastes fuel and wears it slowly, but it is not dangerous.",
                "نعم. المحرك يعمل باردا فيستهلك بنزين أكثر ويتآكل ببطء، لكنه غير خطير.",
                400, 1800);

        put("P0335",
                Arrays.asList("Crankshaft position sensor failed", "Damaged sensor wiring or connector",
                        "Reluctor wheel damaged", "Metal debris on the sensor tip"),
                Arrays.asList("حساس موضع عمود الكرنك تالف", "أسلاك أو فيشة الحساس تالفة", "ترس الحساس تالف", "شوائب معدنية على طرف الحساس"),
                Arrays.asList("Check whether the engine cranks but does not start", "Inspect the sensor and its connector",
                        "Measure the sensor signal while cranking if a scope is available"),
                Arrays.asList("شوف إذا الموتور بيدور مارش ولا لا يشتغل", "افحص الحساس وفيشته", "اقيس إشارة الحساس أثناء التدوير إذا توفر أوسيلوسكوب"),
                false,
                "No. This sensor tells the module when to fire; without it the engine can stop without warning.",
                "لا. هذا الحساس يحدد للوحدة وقت الإشعال، وبدونه قد يتوقف المحرك بدون إنذار.",
                500, 2500);

        put("P0101",
                Arrays.asList("Air flow meter dirty or worn", "Air leak between the filter and the manifold",
                        "Clogged air filter", "Wiring to the air flow meter"),
                Arrays.asList("حساس تدفق الهواء متسخ أو تالف", "تسريب هواء بين الفلتر والمجمع", "فلتر هواء مسدود", "أسلاك حساس التدفق"),
                Arrays.asList("Clean the air flow meter with the proper cleaner, not carburetor spray",
                        "Compare the measured air flow with what the engine should draw at idle"),
                Arrays.asList("نظف حساس التدفق بمنظف مخصص وليس سبراي كربيراتير", "قارن قراءة الهواء بالمتوقع في التباطؤ"),
                true,
                "Yes for short trips. Expect poor fuel economy and rough running.",
                "نعم للمشاوير القصيرة، مع استهلاك بنزين أعلى وتشغيل غير منتظم.",
                250, 3000);

        put("P0455",
                Arrays.asList("Fuel cap loose or its seal torn", "Evaporative hose cracked", "Purge valve stuck open",
                        "Charcoal canister cracked"),
                Arrays.asList("غطاء البنزين غير محكم أو جلسته مقطوعة", "خرطوم أبخرة مشقوق", "بلف التبخير مفتوح", "علبة الفحم مشقوقة"),
                Arrays.asList("Tighten or replace the fuel cap, clear the code, and see whether it returns",
                        "Look at the hoses around the tank and the canister"),
                Arrays.asList("اقفل غطاء البنزين كويس أو غيره، امسح الكود وشوف إذا رجع", "افحص الخراطيم حول التنك وعلبة الفحم"),
                true,
                "Yes. It is a vapour leak, not a fuel leak, though it should be fixed for the emissions test.",
                "نعم. هو تسريب أبخرة وليس تسريب بنزين، لكنه لازم يتصلح لاختبار الانبعاثات.",
                100, 2200);
        put("P0100",
                Arrays.asList("Air flow meter failed or unplugged", "Wiring or connector to the air flow meter",
                        "Blown fuse feeding the sensor"),
                Arrays.asList("حساس تدفق الهواء تالف أو فيشته مفصولة", "أسلاك أو فيشة حساس التدفق",
                        "فيوز يغذي الحساس ضارب"),
                Arrays.asList("Check the connector and the fuse first", "Read the air flow value with the engine idling"),
                Arrays.asList("افحص الفيشة والفيوز الأول", "اقرأ قيمة تدفق الهواء والموتور واقف"),
                true,
                "Usually yes. The module falls back to a calculated value, so the car runs but uses more fuel.",
                "غالبا نعم. الوحدة تستخدم قيمة محسوبة بديلة، فتعمل السيارة لكن باستهلاك بنزين أعلى.",
                400, 3000);

        put("P0113",
                Arrays.asList("Intake air temperature sensor failed", "Broken wire or corroded connector",
                        "Sensor unplugged"),
                Arrays.asList("حساس حرارة هواء السحب تالف", "سلك مقطوع أو فيشة متأكسدة", "الحساس مفصول"),
                Arrays.asList("Check the connector, then the resistance of the sensor when cold",
                        "Compare the reading with the ambient temperature on a cold start"),
                Arrays.asList("افحص الفيشة، ثم مقاومة الحساس وهو بارد",
                        "قارن القراءة بحرارة الجو عند بداية باردة"),
                true,
                "Yes. It affects the mixture slightly and the emissions test, not the safety.",
                "نعم. يؤثر قليلا على الخليط وعلى اختبار الانبعاثات، وليس على الأمان.",
                250, 1200);

        put("P0117",
                Arrays.asList("Coolant temperature sensor failed shorted", "Wiring shorted to ground",
                        "Wrong sensor fitted"),
                Arrays.asList("حساس حرارة سائل التبريد مقفول على الأرضي", "أسلاك مقفولة على الأرضي", "حساس غير مطابق"),
                Arrays.asList("Read the coolant temperature from cold: a wrong sensor reads hot immediately",
                        "Check the wiring for a short to ground"),
                Arrays.asList("اقرأ حرارة سائل التبريد من بارد: الحساس التالف يقرأ حرارة عالية فورا",
                        "افحص الأسلاك من حيث القفل على الأرضي"),
                true,
                "Yes, but the fan may run constantly and the mixture will be wrong.",
                "نعم، لكن المروحة قد تعمل باستمرار والخليط سيكون غير صحيح.",
                250, 1500);

        put("P0172",
                Arrays.asList("Leaking injector", "Fuel pressure too high", "Dirty air flow meter reading high",
                        "Clogged air filter", "Evaporative purge valve stuck open"),
                Arrays.asList("بخاخ به تسريب", "ضغط البنزين أعلى من اللازم", "حساس تدفق الهواء يقرأ أعلى من الحقيقة",
                        "فلتر هواء مسدود", "بلف التبخير مفتوح"),
                Arrays.asList("Look at the long term fuel trim: a negative number confirms a rich mixture",
                        "Check the fuel pressure and the purge valve"),
                Arrays.asList("اقرأ تصحيح الوقود طويل المدى: الرقم السالب يؤكد خلطة غنية",
                        "افحص ضغط البنزين وبلف التبخير"),
                true,
                "Yes for short trips. Running rich washes the bores and destroys the catalyst over time.",
                "نعم للمشاوير القصيرة. الخلطة الغنية تغسل جدران الأسطوانات وتتلف المحول الحفاز مع الوقت.",
                300, 4000);

        put("P0174",
                Arrays.asList("Unmetered air after the air flow meter on bank 2", "Intake gasket leak on bank 2",
                        "Weak fuel delivery to bank 2"),
                Arrays.asList("هواء غير محسوب بعد حساس التدفق في البنك الثاني", "تسريب جوان مجمع السحب في البنك الثاني",
                        "ضعف توصيل الوقود للبنك الثاني"),
                Arrays.asList("Smoke test the intake on bank 2", "Compare both banks' fuel trims"),
                Arrays.asList("اختبار دخان لمجمع السحب في البنك الثاني", "قارن تصحيح الوقود بين البنكين"),
                true,
                "Yes for short trips, same as a lean mixture on one bank.",
                "نعم للمشاوير القصيرة، مثل الخلطة الفقيرة في بنك واحد.",
                300, 3500);

        put("P0401",
                Arrays.asList("Carbon blocking the EGR passages", "EGR valve stuck closed", "Faulty differential pressure sensor"),
                Arrays.asList("كربون سادد مسارات غاز العادم المرتجع", "بلف EGR مقفول", "حساس فرق الضغط تالف"),
                Arrays.asList("Remove the EGR valve and look at the passages", "Command the valve open and watch the reading"),
                Arrays.asList("فك بلف EGR وافحص المسارات", "أمر البلف بالفتح وراقب القراءة"),
                true,
                "Yes. It raises combustion temperature and NOx, which is why it fails an emissions test.",
                "نعم. يرفع حرارة الاحتراق وأكاسيد النيتروجين، ولهذا يرسب في اختبار الانبعاثات.",
                600, 3500);

        put("P0442",
                Arrays.asList("Fuel cap seal", "Small crack in an evaporative hose", "Purge or vent valve not sealing"),
                Arrays.asList("جلسة غطاء البنزين", "شرخ صغير في خرطوم التبخير", "بلف التبخير أو التهوية لا يقفل"),
                Arrays.asList("Replace the fuel cap first, clear the code, and see whether it returns",
                        "Smoke test the evaporative system"),
                Arrays.asList("غير غطاء البنزين أولا، امسح الكود وشوف إذا رجع", "اختبار دخان لمنظومة التبخير"),
                true,
                "Yes. A vapour leak is not a fuel leak and it does not affect how the car drives.",
                "نعم. تسريب الأبخرة ليس تسريب بنزين ولا يؤثر على سير السيارة.",
                100, 1800);

        put("P0500",
                Arrays.asList("Vehicle speed sensor failed", "Wiring or connector at the gearbox",
                        "Reluctor ring or drive gear damaged"),
                Arrays.asList("حساس سرعة السيارة تالف", "أسلاك أو فيشة عند الفتيس", "ترس الحساس تالف"),
                Arrays.asList("Check whether the speedometer reads while driving", "Inspect the sensor and its connector at the gearbox"),
                Arrays.asList("شوف إذا عداد السرعة بيقرأ أثناء السير", "افحص الحساس وفيشته عند الفتيس"),
                true,
                "Yes, but the gearbox may shift badly and the ABS may lose a signal.",
                "نعم، لكن الفتيس قد ينقل بشكل سيئ وقد تفقد الفرامل المانعة للانغلاق إشارة.",
                400, 2500);

        put("P0505",
                Arrays.asList("Dirty throttle body", "Idle air control valve stuck", "Vacuum leak", "Throttle body adaptation lost"),
                Arrays.asList("جسم الخانق متسخ", "بلف التحكم في التباطؤ عالق", "تسريب هواء", "فقد معايرة جسم الخانق"),
                Arrays.asList("Clean the throttle body and relearn the idle", "Look for a vacuum leak"),
                Arrays.asList("نظف جسم الخانق وأعد معايرة التباطؤ", "ابحث عن تسريب هواء"),
                true,
                "Yes. The idle may hunt or stall at a stop, so keep a foot ready.",
                "نعم. قد يتذبذب التباطؤ أو يتوقف المحرك عند الوقوف، فخلي رجلك جاهزة.",
                300, 2000);

        put("P0562",
                Arrays.asList("Weak battery", "Alternator not charging", "Corroded battery terminals", "Belt slipping"),
                Arrays.asList("بطارية ضعيفة", "الدينامو لا يشحن", "أطراف البطارية متأكسدة", "سير الدينامو مرتخي"),
                Arrays.asList("Measure the battery voltage at rest and with the engine running: it should be above 13.5 V running",
                        "Clean and tighten the terminals"),
                Arrays.asList("اقيس جهد البطارية وهي واقفة ومع تشغيل المحرك: المفروض أعلى من 13.5 فولت أثناء التشغيل",
                        "نظف واربط أطراف البطارية"),
                true,
                "Yes, but a car that stops charging will leave you stranded, so get it checked today.",
                "نعم، لكن سيارة لا تشحن ستوقفك في الطريق، فافحصها اليوم.",
                800, 6000);

        put("P0700",
                Arrays.asList("A fault stored in the gearbox module", "Low or dirty transmission fluid",
                        "Solenoid or sensor inside the gearbox"),
                Arrays.asList("عطل مسجل في وحدة الفتيس", "زيت فتيس منخفض أو متسخ", "سولينويد أو حساس داخل الفتيس"),
                Arrays.asList("Read the gearbox module's own codes: P0700 only says there are some",
                        "Check the transmission fluid level and colour"),
                Arrays.asList("اقرأ أكواد وحدة الفتيس نفسها: P0700 يقول فقط أن هناك أكوادا",
                        "افحص مستوى زيت الفتيس ولونه"),
                true,
                "Yes, gently, and get the gearbox codes read before driving far.",
                "نعم بهدوء، واقرأ أكواد الفتيس قبل مشوار طويل.",
                500, 15000);

        put("U0100",
                Arrays.asList("CAN wiring between modules damaged", "Engine module power or ground fault",
                        "Failed engine control module", "Blown fuse feeding the module"),
                Arrays.asList("أسلاك CAN بين الوحدات تالفة", "عطل في تغذية أو أرضي وحدة المحرك",
                        "وحدة التحكم في المحرك تالفة", "فيوز يغذي الوحدة ضارب"),
                Arrays.asList("Check the fuses and the grounds first", "Look at the CAN wiring near the module"),
                Arrays.asList("افحص الفيوزات والأرضيات أولا", "افحص أسلاك CAN قرب الوحدة"),
                false,
                "No. If the engine module is not talking, the car may not start or may stop without warning.",
                "لا. إذا كانت وحدة المحرك لا تتحدث فقد لا تدور السيارة أو تتوقف بدون إنذار.",
                300, 8000);

        put("U0121",
                Arrays.asList("ABS module power or ground fault", "Damaged CAN wiring to the ABS module",
                        "Failed ABS module"),
                Arrays.asList("عطل في تغذية أو أرضي وحدة الفرامل", "أسلاك CAN إلى وحدة الفرامل تالفة", "وحدة الفرامل تالفة"),
                Arrays.asList("Check the ABS fuse and the connector at the module", "Look for water in the ABS connector"),
                Arrays.asList("افحص فيوز ABS والفيشة عند الوحدة", "ابحث عن مياه داخل فيشة ABS"),
                true,
                "Yes, but you have no ABS: brake earlier and leave more room.",
                "نعم، لكن بدون فرامل مانعة للانغلاق: فرمل أبكر واترك مسافة أكبر.",
                400, 9000);

        cylinderMisfire(2, 350, 4000);
        cylinderMisfire(3, 350, 4000);
        cylinderMisfire(4, 350, 4000);

        put("P0325",
                Arrays.asList("Knock sensor failed", "Sensor not tightened to the block", "Shielded wiring damaged"),
                Arrays.asList("حساس الطرق تالف", "الحساس غير مربوط بإحكام في البلوك", "أسلاك الحساس المعزولة تالفة"),
                Arrays.asList("Check that the sensor is tight and its wiring is intact",
                        "Listen for pinging under load: real knock damages the engine"),
                Arrays.asList("اتأكد أن الحساس مربوط بإحكام وأسلاكه سليمة",
                        "استمع لصوت طرق تحت الحمل: الطرق الحقيقي يتلف المحرك"),
                true,
                "Yes, but if the engine is really knocking, keep the revs low until it is fixed.",
                "نعم، لكن إذا كان هناك طرق حقيقي فخلي اللفات منخفضة حتى الإصلاح.",
                400, 2500);

        put("P0340",
                Arrays.asList("Camshaft position sensor failed", "Wiring or connector at the sensor",
                        "Timing belt jumped a tooth", "Metal debris on the sensor"),
                Arrays.asList("حساس موضع عمود الكامات تالف", "أسلاك أو فيشة الحساس", "سير التقسيمة نط قسنة",
                        "شوائب معدنية على الحساس"),
                Arrays.asList("Check whether the engine starts after a long crank",
                        "Inspect the sensor and the timing marks"),
                Arrays.asList("شوف إذا المحرك بيدور طويل قبل ما يشتغل", "افحص الحساس وعلامات التوقيت"),
                false,
                "No. The module may not know which cylinder is firing, so it can stall or refuse to start.",
                "لا. الوحدة قد لا تعرف الأسطوانة التي عليها الإشعال، فقد يتوقف المحرك أو يرفض الدوار.",
                500, 3500);

        put("P0600",
                Arrays.asList("CAN bus wiring damaged", "A module pulling the bus down",
                        "Poor ground at one of the modules"),
                Arrays.asList("أسلاك CAN تالفة", "وحدة تسحب الخط بالكامل", "أرضي سيئ في إحدى الوحدات"),
                Arrays.asList("Look for water or corrosion in the connectors", "Check the grounds under the bonnet and behind the dash"),
                Arrays.asList("ابحث عن مياه أو تأكسد في الفيش", "افحص الأرضيات في الكبوت وخلف التابلوه"),
                true,
                "Yes, but several warning lights may come on together and some systems stop working.",
                "نعم، لكن قد تضاء عدة لمبات تحذير معا وتتوقف بعض الأنظمة.",
                400, 5000);

        put("P0740",
                Arrays.asList("Torque converter clutch solenoid failed", "Low or dirty transmission fluid",
                        "Wiring to the solenoid", "Worn torque converter"),
                Arrays.asList("سولينويد قابض محول العزم تالف", "زيت فتيس منخفض أو متسخ", "أسلاك السولينويد", "محول عزم تالف"),
                Arrays.asList("Check the fluid level and condition first", "Read the gearbox module codes"),
                Arrays.asList("افحص مستوى الزيت وحالته أولا", "اقرأ أكواد وحدة الفتيس"),
                true,
                "Yes, gently. The converter will not lock up, so expect higher revs and more fuel.",
                "نعم بهدوء. المحول لن يقفل، فتوقع لفات أعلى واستهلاك بنزين أكثر.",
                800, 12000);

        put("C0035",
                Arrays.asList("Wheel speed sensor failed", "Damaged sensor wiring at the hub",
                        "Dirty or damaged reluctor ring", "Water in the connector"),
                Arrays.asList("حساس سرعة العجلة تالف", "أسلاك الحساس عند العجلة تالفة", "ترس الحساس متسخ أو تالف",
                        "مياه في الفيشة"),
                Arrays.asList("Look at the live wheel speeds while rolling: the odd one out is the fault",
                        "Inspect the sensor and the ring at that wheel"),
                Arrays.asList("راقب سرعات العجلات الأربع أثناء السير: العجلة المختلفة هي العطل",
                        "افحص الحساس والترس في تلك العجلة"),
                true,
                "Yes, but ABS and traction control are off for that wheel, so brake earlier.",
                "نعم، لكن الفرامل المانعة للانغلاق والتحكم في الجر متوقفان لتلك العجلة، ففرمل أبكر.",
                350, 2500);


    }

    private CodeDetail() {
    }

    public static Detail forCode(String rawCode) {
        String code = rawCode.trim().toUpperCase(Locale.ROOT);
        Detail detail = DETAILS.get(code);
        if (detail != null) {
            return detail;
        }
        TroubleCode info = Dtc.describe(code);
        return new Detail(code, info,
                Collections.singletonList("Not listed in the built-in table; read the freeze frame and live data for this system"),
                Collections.singletonList("غير مدرج في الجدول المدمج؛ اقرأ بيانات لحظة التسجيل والبيانات الحية لهذه المنظومة"),
                Collections.singletonList("Record a session and share the report with a mechanic"),
                Collections.singletonList("سجل جلسة وشارك التقرير مع الميكانيكي"),
                true,
                "Depends on the code. Treat a flashing warning light as stop now.",
                "يعتمد على الكود. اعتبر الضوء الوامض إشارة للتوقف فورا.",
                0, 0, videosFor(code), false);
    }

    public static boolean hasDetail(String code) {
        return DETAILS.containsKey(code.trim().toUpperCase(Locale.ROOT));
    }

    /** One to three search links for this exact fault, so they never go stale. */
    public static List<String> videosFor(String rawCode) {
        String code = rawCode.trim().toUpperCase(Locale.ROOT);
        TroubleCode info = Dtc.describe(code);
        List<String> videos = new ArrayList<>();
        videos.add("https://www.youtube.com/results?search_query=" + encode(code + " " + info.meaningEn + " diagnose fix"));
        videos.add("https://www.youtube.com/results?search_query=" + encode(code + " " + info.meaningAr + " اصلاح"));
        return videos;
    }

    private static String encode(String text) {
        try {
            return URLEncoder.encode(text, "UTF-8").replace("+", "%20");
        } catch (UnsupportedEncodingException error) {
            return text.replace(" ", "%20");
        }
    }
}
