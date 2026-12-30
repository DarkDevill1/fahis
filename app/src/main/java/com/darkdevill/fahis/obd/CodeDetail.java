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
