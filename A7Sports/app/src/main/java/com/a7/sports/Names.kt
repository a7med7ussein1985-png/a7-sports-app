package com.a7.sports

import java.text.Normalizer

/** Arabic names for clubs and national teams. Unknown names stay as the API gives them. */
object Names {
    private val drop = setOf("fc", "cf", "afc", "sc", "ac", "as", "ssc", "rc", "sv", "vfb", "vfl", "tsg", "bsc", "fk", "cd", "ud", "rcd", "sd", "us", "ssd", "fsv", "1", "de", "club", "the", "sk", "ca", "cfc")
    fun norm(s: String): String {
        val n = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()
        return n.replace("&", " ").replace(Regex("[^a-z0-9 ]"), " ").split(" ").filter { it.isNotBlank() && it !in drop }.joinToString(" ")
    }
    private val map = HashMap<String, String>()
    private fun a(ar: String, vararg keys: String) { keys.forEach { map[norm(it)] = ar } }

    init {
        // England
        a("أرسنال", "arsenal"); a("أستون فيلا", "aston villa"); a("بورنموث", "bournemouth"); a("برينتفورد", "brentford")
        a("برايتون", "brighton", "brighton hove albion", "brighton & hove albion"); a("تشيلسي", "chelsea"); a("كريستال بالاس", "crystal palace")
        a("إيفرتون", "everton"); a("فولهام", "fulham"); a("إيبسويتش تاون", "ipswich", "ipswich town"); a("ليستر سيتي", "leicester", "leicester city")
        a("ليفربول", "liverpool"); a("مانشستر سيتي", "man city", "manchester city"); a("مانشستر يونايتد", "man united", "manchester united", "man utd")
        a("نيوكاسل يونايتد", "newcastle", "newcastle united"); a("نوتنغهام فورست", "nottingham", "nottingham forest"); a("ساوثهامبتون", "southampton")
        a("توتنهام", "tottenham", "tottenham hotspur", "spurs"); a("وست هام", "west ham", "west ham united"); a("وولفرهامبتون", "wolves", "wolverhampton", "wolverhampton wanderers")
        a("ليدز يونايتد", "leeds", "leeds united"); a("بيرنلي", "burnley"); a("سندرلاند", "sunderland"); a("شيفيلد يونايتد", "sheffield united"); a("ساوثهامبتون", "southampton")
        // Spain
        a("ريال مدريد", "real madrid"); a("برشلونة", "barcelona", "barca", "fc barcelona"); a("أتلتيكو مدريد", "atletico", "atletico madrid", "club atletico de madrid")
        a("إشبيلية", "sevilla"); a("ريال بيتيس", "real betis", "betis"); a("ريال سوسيداد", "real sociedad"); a("فياريال", "villarreal"); a("أتلتيك بلباو", "athletic", "athletic club", "athletic bilbao")
        a("فالنسيا", "valencia"); a("جيرونا", "girona"); a("أوساسونا", "osasuna"); a("سيلتا فيغو", "celta", "celta vigo"); a("خيتافي", "getafe"); a("مايوركا", "mallorca")
        a("رايو فاليكانو", "rayo vallecano", "rayo"); a("ألافيس", "alaves", "deportivo alaves"); a("لاس بالماس", "las palmas"); a("إسبانيول", "espanyol"); a("ليغانيس", "leganes")
        a("بلد الوليد", "valladolid", "real valladolid"); a("إلتشي", "elche"); a("ليفانتي", "levante"); a("أوفييدو", "real oviedo", "oviedo")
        // Italy
        a("يوفنتوس", "juventus", "juve"); a("إنتر ميلان", "inter", "internazionale", "inter milan"); a("ميلان", "milan", "ac milan"); a("نابولي", "napoli")
        a("روما", "roma"); a("لاتسيو", "lazio"); a("أتالانتا", "atalanta"); a("فيورنتينا", "fiorentina"); a("بولونيا", "bologna"); a("تورينو", "torino"); a("أودينيزي", "udinese")
        a("جنوى", "genoa"); a("ساسولو", "sassuolo"); a("هيلاس فيرونا", "verona", "hellas verona"); a("كالياري", "cagliari"); a("ليتشي", "lecce"); a("بارما", "parma"); a("كومو", "como")
        a("إمبولي", "empoli"); a("مونزا", "monza"); a("فينيسيا", "venezia"); a("كريمونيزي", "cremonese"); a("بيزا", "pisa")
        // Germany
        a("بايرن ميونخ", "bayern", "bayern munich", "bayern munchen", "fc bayern munchen"); a("بوروسيا دورتموند", "dortmund", "borussia dortmund", "bvb"); a("باير ليفركوزن", "leverkusen", "bayer leverkusen", "bayer 04 leverkusen")
        a("لايبزيغ", "rb leipzig", "leipzig"); a("آينتراخت فرانكفورت", "eintracht frankfurt", "frankfurt"); a("شتوتغارت", "vfb stuttgart", "stuttgart"); a("مونشنغلادباخ", "gladbach", "monchengladbach", "borussia monchengladbach")
        a("فولفسبورغ", "wolfsburg"); a("فيردر بريمن", "werder bremen", "bremen"); a("فرايبورغ", "freiburg", "sc freiburg"); a("هوفنهايم", "hoffenheim", "tsg hoffenheim"); a("ماينتس", "mainz", "mainz 05")
        a("أوغسبورغ", "augsburg"); a("يونيون برلين", "union berlin", "1 union berlin"); a("هايدنهايم", "heidenheim"); a("سانت باولي", "st pauli", "fc st pauli"); a("بوخوم", "bochum"); a("كولن", "koln", "cologne", "1 fc koln"); a("هامبورغ", "hamburg", "hamburger sv")
        // France
        a("باريس سان جيرمان", "psg", "paris sg", "paris saint germain", "paris saint-germain"); a("مارسيليا", "marseille", "olympique de marseille", "olympique marseille"); a("ليون", "lyon", "olympique lyonnais")
        a("موناكو", "monaco", "as monaco"); a("ليل", "lille", "losc lille", "losc"); a("نيس", "nice", "ogc nice"); a("لانس", "lens", "rc lens"); a("رين", "rennes", "stade rennais"); a("ستراسبورغ", "strasbourg")
        a("نانت", "nantes"); a("تولوز", "toulouse"); a("بريست", "brest", "stade brestois"); a("ريمس", "reims", "stade de reims"); a("مونبلييه", "montpellier"); a("لوهافر", "le havre"); a("أوكسير", "auxerre")
        a("أنجيه", "angers"); a("سانت إتيان", "saint etienne", "st etienne"); a("ميتز", "metz"); a("لوريان", "lorient")
        // Rest of Europe
        a("أياكس", "ajax"); a("آيندهوفن", "psv", "psv eindhoven"); a("فينورد", "feyenoord"); a("بنفيكا", "benfica", "sl benfica"); a("بورتو", "porto", "fc porto"); a("سبورتينغ لشبونة", "sporting", "sporting cp", "sporting lisbon")
        a("براغا", "braga", "sc braga"); a("سيلتيك", "celtic"); a("رينجرز", "rangers", "glasgow rangers"); a("غلطة سراي", "galatasaray"); a("فنربخشة", "fenerbahce"); a("بشكتاش", "besiktas")
        a("شاختار دونيتسك", "shakhtar", "shakhtar donetsk"); a("أولمبياكوس", "olympiacos", "olympiakos"); a("كلوب بروج", "club brugge", "brugge"); a("ريد بول سالزبورغ", "salzburg", "red bull salzburg")
        a("كوبنهاغن", "copenhagen", "fc copenhagen"); a("يانغ بويز", "young boys", "bsc young boys"); a("دينامو زغرب", "dinamo zagreb"); a("النجم الأحمر", "red star belgrade", "crvena zvezda", "red star")
        a("سلافيا براغ", "slavia praha", "slavia prague"); a("قره باغ", "qarabag"); a("بودو غليمت", "bodo glimt", "bodo/glimt"); a("أونيون سان جيلواز", "union saint gilloise", "union sg")
        a("أتلتيكو مينيرو", "atletico mineiro"); a("فلامنغو", "flamengo"); a("بالميراس", "palmeiras"); a("بوكا جونيورز", "boca juniors"); a("ريفر بليت", "river plate")
        // Egypt
        a("الأهلي", "al ahly", "ahly", "al-ahly", "al ahly sc", "al ahly cairo"); a("الزمالك", "zamalek", "zamalek sc"); a("بيراميدز", "pyramids", "pyramids fc"); a("المصري", "al masry", "masry", "al masry sc")
        a("الاتحاد السكندري", "al ittihad alexandria", "ittihad alexandria", "ittihad el iskandary", "al ittihad"); a("سيراميكا كليوباترا", "ceramica cleopatra", "ceramica"); a("الجونة", "el gouna", "el gouna fc")
        a("إنبي", "enppi"); a("فيوتشر", "future fc", "future", "modern future", "modern sport"); a("سموحة", "smouha"); a("الإسماعيلي", "ismaily", "ismaily sc"); a("المقاولون العرب", "al mokawloon", "arab contractors", "mokawloon al arab")
        a("غزل المحلة", "ghazl el mahalla", "ghazl al mahalla"); a("حرس الحدود", "haras el hodoud", "haras el hodood"); a("الإنتاج الحربي", "el entag el harby", "enta el harby"); a("بنك الأهلي", "bank el ahly")
        a("البنك الأهلي", "national bank of egypt", "national bank"); a("طلائع الجيش", "tala'ea el gaish", "talaea el gaish", "tala ea el gaish", "telephonat beni suef"); a("وادي دجلة", "wadi degla"); a("زد", "zed", "zed fc")
        // Clubs that show up in the Arabic feed and were missing from this map.
        a("بلدية المحلة", "baladeyet el mahalla", "baladiyet el mahalla"); a("أسوان", "aswan"); a("الترسانة", "el teranah", "teranah", "el tersana")
        a("ميجا سبورت", "mega sport"); a("بروكسي", "proxy"); a("ديروط", "dairout", "dayrout"); a("تيم اف سي", "team fc", "team f.c")
        a("مالية كفر الزيات", "maleyat kafr el zayat", "kafr el zayat"); a("عمراني سبور", "omrani sport"); a("بولو سبور", "polo sport")
        a("أبو قير للأسمدة", "abu qir fertilizers", "abu qir"); a("منتخب السويس", "suez", "suez team"); a("المراغة", "el maragha")
        a("كهرباء الإسماعيلية", "kahrabaa ismailia"); a("فاركو", "pharco", "pharco fc"); a("المنصورة", "el mansoura", "mansoura"); a("بتروجت", "petrojet"); a("لافيينا", "la viena"); a("الداخلية", "el dakhleya", "ceramica")
        // Saudi
        a("الهلال", "al hilal", "al-hilal", "hilal", "al hilal saudi"); a("النصر", "al nassr", "al-nassr", "nassr"); a("الاتحاد", "al ittihad jeddah", "al-ittihad", "al ittihad saudi"); a("الأهلي السعودي", "al ahli", "al-ahli", "al ahli saudi", "al ahli jeddah")
        a("الشباب", "al shabab", "al-shabab"); a("الاتفاق", "al ettifaq", "al-ettifaq", "ettifaq"); a("الفتح", "al fateh", "al-fateh"); a("التعاون", "al taawoun", "al-taawoun"); a("الرائد", "al raed", "al-raed")
        a("الفيحاء", "al fayha", "al-fayha"); a("الخليج", "al khaleej", "al-khaleej"); a("الأخدود", "al okhdood", "al-okhdood"); a("ضمك", "damac", "damac fc"); a("الرياض", "al riyadh", "al-riyadh")
        a("القادسية", "al qadsiah", "al-qadsiah"); a("الخلود", "al kholood", "al-kholood"); a("العروبة", "al orobah", "al-orobah"); a("نيوم", "neom", "neom sc"); a("الحزم", "al hazem", "al-hazem"); a("أبها", "abha")
        // UAE / Qatar / Gulf
        a("العين", "al ain", "al-ain"); a("الوحدة", "al wahda", "al-wahda"); a("شباب الأهلي دبي", "shabab al ahli", "shabab al-ahli"); a("الشارقة", "sharjah"); a("الجزيرة", "al jazira", "al-jazira")
        a("النصر الإماراتي", "al nasr dubai", "al-nasr"); a("الوصل", "al wasl", "al-wasl"); a("بني ياس", "baniyas"); a("عجمان", "ajman"); a("خورفكان", "khor fakkan"); a("الظفرة", "al dhafra"); a("البطائح", "al bataeh"); a("كلباء", "kalba", "ittihad kalba")
        a("السد", "al sadd", "al-sadd"); a("الدحيل", "al duhail", "al-duhail"); a("الريان", "al rayyan", "al-rayyan"); a("الغرافة", "al gharafa", "al-gharafa"); a("العربي", "al arabi", "al-arabi"); a("الوكرة", "al wakrah", "al-wakrah")
        a("الأهلي القطري", "al ahli doha"); a("قطر", "qatar sc", "qatar"); a("أم صلال", "umm salal"); a("الشمال", "al shamal"); a("الخور", "al khor"); a("الشحانية", "al shahaniya")
        // Morocco / Tunisia / Algeria / Africa
        a("الوداد", "wydad", "wydad ac", "wydad casablanca"); a("الرجاء", "raja", "raja ca", "raja casablanca"); a("الجيش الملكي", "far rabat", "as far"); a("نهضة بركان", "rs berkane", "berkane")
        a("الفتح الرياضي", "fus rabat"); a("حسنية أكادير", "hassania agadir"); a("اتحاد طنجة", "ittihad tanger", "irt tanger"); a("المغرب الفاسي", "maghreb fes", "mas fes"); a("أولمبيك آسفي", "olympic safi"); a("الدفاع الحسني الجديدي", "difaa el jadidi")
        a("الترجي", "esperance", "esperance de tunis", "esperance sportive de tunis", "es tunis"); a("النادي الإفريقي", "club africain"); a("النجم الساحلي", "etoile du sahel", "etoile sportive du sahel"); a("الصفاقسي", "cs sfaxien", "sfaxien"); a("الاتحاد المنستيري", "us monastir", "monastir")
        a("مولودية الجزائر", "mc alger"); a("شباب بلوزداد", "cr belouizdad", "belouizdad"); a("شبيبة القبائل", "js kabylie"); a("اتحاد الجزائر", "usm alger"); a("وفاق سطيف", "es setif"); a("شباب قسنطينة", "cs constantine"); a("باراڤو", "paradou ac", "paradou"); a("مولودية وهران", "mc oran")
        a("ماميلودي صنداونز", "mamelodi sundowns", "sundowns"); a("أورلاندو بيرتس", "orlando pirates"); a("كايزر تشيفز", "kaizer chiefs"); a("مازيمبي", "tp mazembe", "mazembe"); a("أسيك ميموزا", "asec mimosas"); a("سيمبا", "simba", "simba sc"); a("يانغ أفريكانز", "young africans", "yanga")
        // National teams
        a("مصر", "egypt"); a("السعودية", "saudi arabia"); a("المغرب", "morocco"); a("تونس", "tunisia"); a("الجزائر", "algeria"); a("السنغال", "senegal"); a("نيجيريا", "nigeria"); a("غانا", "ghana"); a("الكاميرون", "cameroon")
        a("كوت ديفوار", "ivory coast", "cote d ivoire"); a("مالي", "mali"); a("جنوب أفريقيا", "south africa"); a("قطر", "qatar"); a("الإمارات", "uae", "united arab emirates"); a("العراق", "iraq"); a("الأردن", "jordan"); a("الكويت", "kuwait"); a("عُمان", "oman")
        a("البحرين", "bahrain"); a("سوريا", "syria"); a("لبنان", "lebanon"); a("فلسطين", "palestine"); a("ليبيا", "libya"); a("السودان", "sudan"); a("البرازيل", "brazil"); a("الأرجنتين", "argentina"); a("فرنسا", "france"); a("ألمانيا", "germany")
        a("إسبانيا", "spain"); a("إيطاليا", "italy"); a("إنجلترا", "england"); a("البرتغال", "portugal"); a("هولندا", "netherlands"); a("بلجيكا", "belgium"); a("كرواتيا", "croatia"); a("الأوروغواي", "uruguay"); a("كولومبيا", "colombia"); a("المكسيك", "mexico")
        a("الولايات المتحدة", "usa", "united states"); a("اليابان", "japan"); a("كوريا الجنوبية", "south korea", "korea republic"); a("تركيا", "turkey", "turkiye"); a("اسكتلندا", "scotland"); a("ويلز", "wales"); a("سويسرا", "switzerland"); a("الدنمارك", "denmark")
        a("السويد", "sweden"); a("النرويج", "norway"); a("بولندا", "poland"); a("النمسا", "austria"); a("أوكرانيا", "ukraine"); a("صربيا", "serbia"); a("التشيك", "czechia", "czech republic"); a("اليونان", "greece"); a("المجر", "hungary"); a("رومانيا", "romania")
        a("إيران", "iran"); a("أستراليا", "australia"); a("كندا", "canada"); a("تشيلي", "chile"); a("الإكوادور", "ecuador"); a("باراغواي", "paraguay"); a("بيرو", "peru")
    }

    fun team(name: String, ar: Boolean): String {
        if (!ar || name.isBlank()) return name
        val n = norm(name)
        map[n]?.let { return it }
        // loose match: a long key contained in the name (e.g. "El Gouna FC Youth")
        var best: String? = null; var bl = 0
        for ((k, v) in map) if (k.length >= 7 && n.contains(k) && k.length > bl) { best = v; bl = k.length }
        return best ?: name
    }
}
