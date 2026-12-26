package com.example.data.model

import com.example.domain.CyclePhase

data class CuisineMeta(
    val key: String,
    val label: String,
    val flagEmoji: String
)

data class CycleRecipe(
    val id: String,
    val title: String,
    val phase: CyclePhase,
    val mealTag: String,
    val cuisine: String,
    val prepMinutes: Int,
    val calories: Int,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val fiber: Float,
    val benefitTag: String,
    val summary: String,
    val ingredients: List<String>,
    val steps: List<String>
)

data class ExerciseDefinition(
    val id: String,
    val name: String,
    val category: String,
    val met: Double,
    val description: String,
    val defaultMinutes: Int = 30
)

object StaticCatalogs {
    val cuisines = listOf(
        CuisineMeta("Tümü", "Tümü", "🌍"),
        CuisineMeta("Türk", "Türk", "🇹🇷"),
        CuisineMeta("Akdeniz", "Akdeniz", "🫒"),
        CuisineMeta("İtalyan", "İtalyan", "🇮🇹"),
        CuisineMeta("Japon", "Japon", "🇯🇵"),
        CuisineMeta("Çin", "Çin", "🇨🇳"),
        CuisineMeta("Kore", "Kore", "🇰🇷"),
        CuisineMeta("Meksika", "Meksika", "🇲🇽"),
        CuisineMeta("Hint", "Hint", "🇮🇳"),
        CuisineMeta("Orta Doğu", "Orta Doğu", "🧆"),
        CuisineMeta("Fransız", "Fransız", "🇫🇷"),
        CuisineMeta("Amerikan", "Amerikan", "🇺🇸"),
        CuisineMeta("Tayland", "Tayland", "🇹🇭"),
        CuisineMeta("Yunan", "Yunan", "🇬🇷"),
        CuisineMeta("Dünya & Temel", "Temel & Fit", "🥗")
    )

    val exerciseCategories = listOf(
        "Tümü",
        "Kardiyo",
        "Güç",
        "Yoga & Pilates",
        "HIIT",
        "Dans",
        "Doğa & Spor",
        "Günlük"
    )

    val cycleRecipes: List<CycleRecipe> = listOf(
        // MENSTRUAL (6 recipes)
        CycleRecipe(
            id = "m1",
            title = "Zerdeçallı Kırmızı Mercimek Çorbası",
            phase = CyclePhase.MENSTRUAL,
            mealTag = "Öğle / Akşam",
            cuisine = "Türk",
            prepMinutes = 25,
            calories = 245,
            protein = 13f, carbs = 34f, fat = 6.5f, fiber = 8.2f,
            benefitTag = "Demir & Anti-İnflamatuar",
            summary = "C vitamini limon eşliğinde demir emilimini artıran, kramp dostu sıcak Türk çorbası.",
            ingredients = listOf(
                "1 su bardağı kırmızı mercimek",
                "1 küçük soğan ve 1 havuç",
                "1 tatlı kaşığı zeytinyağı",
                "1/2 çay kaşığı zerdeçal, kimyon ve karabiber",
                "Taze sıkılmış yarım limon"
            ),
            steps = listOf(
                "Soğan ve havucu zeytinyağında 4 dakika yumuşatın.",
                "Yıkanmış mercimek, zerdeçal ve 4 bardak sıcak su ekleyin.",
                "Kısık ateşte 18 dakika pişirip blenderdan geçirin.",
                "Kimyon, karabiber ve bol limonla sıcak servis edin."
            )
        ),
        CycleRecipe(
            id = "m2",
            title = "Ispanaklı ve Tahinli Yumurta Sahanı",
            phase = CyclePhase.MENSTRUAL,
            mealTag = "Kahvaltı",
            cuisine = "Türk",
            prepMinutes = 12,
            calories = 330,
            protein = 19f, carbs = 12f, fat = 23f, fiber = 3.6f,
            benefitTag = "Demir & Kalsiyum",
            summary = "Sabah enerjisini nazikçe yükselten, yumuşak ıspanak ve susam tahinli yüksek proteinli kahvaltı.",
            ingredients = listOf(
                "2 adet gezen tavuk yumurtası",
                "2 avuç taze ıspanak",
                "1 yemek kaşığı tahin + 1 tatlı kaşığı zeytinyağı",
                "1 diş sarımsak, pul biber"
            ),
            steps = listOf(
                "Ispanağı sarımsakla hafif soteleyip suyunu çekmesini sağlayın.",
                "Ortasında iki yuva açıp yumurtaları kırın, kapağını kapatıp pişirin.",
                "Üzerine tahin gezdirip ılık servis edin."
            )
        ),
        CycleRecipe(
            id = "m3",
            title = "Zencefilli Somon & Buharda Tatlı Patates",
            phase = CyclePhase.MENSTRUAL,
            mealTag = "Akşam",
            cuisine = "Japon",
            prepMinutes = 25,
            calories = 415,
            protein = 32f, carbs = 28f, fat = 19f, fiber = 4.4f,
            benefitTag = "Omega-3 & Kramplara Destek",
            summary = "Somonun omega-3 yağ asitleri ve taze zencefilin yatıştırıcı etkisiyle akşam dengesi.",
            ingredients = listOf(
                "140 g somon fileto",
                "150 g tatlı patates (küp doğranmış)",
                "1 çay kaşığı rendelenmiş taze zencefil",
                "1 yemek kaşığı az tuzlu soya sosu"
            ),
            steps = listOf(
                "Somonu zencefil ve soya sosuyla 10 dakika marine edin.",
                "190°C fırında 14 dakika pişirin.",
                "Buharda pişmiş tatlı patates ve roka ile servis edin."
            )
        ),
        CycleRecipe(
            id = "m4",
            title = "Hurmalı Kakao & Bitter Badem Enerji Kasesi",
            phase = CyclePhase.MENSTRUAL,
            mealTag = "Ara Öğün",
            cuisine = "Orta Doğu",
            prepMinutes = 10,
            calories = 210,
            protein = 6f, carbs = 24f, fat = 11f, fiber = 4.5f,
            benefitTag = "Magnezyum & Tatlı Denge",
            summary = "Rafine şekersiz, krampları rahatlatan magnezyum deposu ılık çikolata hissi.",
            ingredients = listOf(
                "2 adet Medine hurması",
                "10 adet çiğ badem",
                "1 yemek kaşığı ham kakao tozu",
                "1 çay kaşığı chia tohumu"
            ),
            steps = listOf(
                "Çekirdeksiz hurmaları ılık suda 5 dakika bekletin.",
                "Badem ve kakao ile robotta çekip küçük toplar yapın.",
                "Chia tohumuna bulayıp tüketin."
            )
        ),
        CycleRecipe(
            id = "m5",
            title = "Papatya, Zencefil & Rezene Denge Çayı",
            phase = CyclePhase.MENSTRUAL,
            mealTag = "İçecek",
            cuisine = "Akdeniz",
            prepMinutes = 7,
            calories = 18,
            protein = 0.2f, carbs = 4f, fat = 0f, fiber = 0.3f,
            benefitTag = "Şişkinlik & Gevşeme",
            summary = "Karın bölgesindeki gerginliği ve şişkinliği azaltan ılık bitki infüzyonu.",
            ingredients = listOf(
                "1 tatlı kaşığı kurutulmuş papatya",
                "2 dilim taze zencefil",
                "1/2 çay kaşığı rezene tohumu",
                "250 ml sıcak su"
            ),
            steps = listOf(
                "Tüm malzemeleri sıcak suya ekleyip kapağını kapatın.",
                "6 dakika demlendikten sonra süzüp yudumlayın."
            )
        ),
        CycleRecipe(
            id = "m6",
            title = "Kızarmış Nohutlu Pancar & Keçi Peyniri Tabak",
            phase = CyclePhase.MENSTRUAL,
            mealTag = "Öğle",
            cuisine = "Akdeniz",
            prepMinutes = 20,
            calories = 340,
            protein = 14f, carbs = 35f, fat = 16f, fiber = 9.0f,
            benefitTag = "Folat & Bitkisel Demir",
            summary = "Haşlanmış pancar ve çıtır nohut ile kan yapımını destekleyen renkli öğün.",
            ingredients = listOf(
                "1 orta boy haşlanmış pancar",
                "1 çay bardağı haşlanmış nohut",
                "30 g keçi peyniri",
                "1 yemek kaşığı nar ekşisi ve zeytinyağı"
            ),
            steps = listOf(
                "Nohutları baharatlarla 12 dakika fırınlayın.",
                "Dilimlenmiş pancar, yeşillik ve peynirle birleştirin.",
                "Nar ekşili sosla servis edin."
            )
        ),

        // FOLLICULAR (6 recipes)
        CycleRecipe(
            id = "f1",
            title = "Izgara Somonlu Kinoa & Edamame Kasesi",
            phase = CyclePhase.FOLLICULAR,
            mealTag = "Öğle",
            cuisine = "Akdeniz",
            prepMinutes = 20,
            calories = 465,
            protein = 34f, carbs = 36f, fat = 20f, fiber = 7.8f,
            benefitTag = "Östrojen Dengesi & Enerji",
            summary = "Yükselen enerjiyi destekleyen, nar taneli, edamameli ve avokadolu taze güç kasesi.",
            ingredients = listOf(
                "120 g ızgara somon",
                "1/2 su bardağı haşlanmış kinoa",
                "50 g buharda edamame",
                "1/4 avokado ve 2 yemek kaşığı nar tanesi",
                "Salatalık şeritleri, limonlu zeytinyağı"
            ),
            steps = listOf(
                "Kinoayı geniş bir kaseye yayın.",
                "Izgara somon, edamame, avokado ve nar tanelerini dizin.",
                "Limon-zeytinyağı sosu gezdirerek servis edin."
            )
        ),
        CycleRecipe(
            id = "f2",
            title = "Probiyotik Kefir, İncir & Ceviz Kasesi",
            phase = CyclePhase.FOLLICULAR,
            mealTag = "Kahvaltı",
            cuisine = "Türk",
            prepMinutes = 5,
            calories = 295,
            protein = 14f, carbs = 32f, fat = 12f, fiber = 5.5f,
            benefitTag = "Bağırsak Florası & B12",
            summary = "Fermente kefir ve süzme yoğurtla mikrobiyomu besleyen hafif sabah kasesi.",
            ingredients = listOf(
                "150 g süzme yoğurt + 50 ml sade kefir",
                "2 adet taze incir",
                "3 adet tam ceviz",
                "1 tatlı kaşığı keten tohumu"
            ),
            steps = listOf(
                "Yoğurt ve kefiri pürüzsüz olana dek karıştırın.",
                "Dilimlenmiş incir, kırılmış ceviz ve keten tohumu ekleyin."
            )
        ),
        CycleRecipe(
            id = "f3",
            title = "Kimchi & Sebzeli Esmer Pirinç Bibimbap",
            phase = CyclePhase.FOLLICULAR,
            mealTag = "Akşam",
            cuisine = "Kore",
            prepMinutes = 25,
            calories = 390,
            protein = 17f, carbs = 48f, fat = 14f, fiber = 6.9f,
            benefitTag = "Fermente Probiyotik",
            summary = "Kore mutfağının efsanevi fermente lezzetiyle sindirimi canlandıran akşam yemeği.",
            ingredients = listOf(
                "1 çay bardağı haşlanmış esmer pirinç",
                "60 g ev yapımı kimchi",
                "1 haşlanmış veya göz yumurta",
                "Sote kabak, havuç ve susam yağı"
            ),
            steps = listOf(
                "Sebzeleri çok az susam yağında diri kalacak şekilde soteleyin.",
                "Esmer pirinç üzerine sebzeleri, kimchi ve yumurtayı yerleştirin.",
                "Kavrulmuş susam serperek servis edin."
            )
        ),
        CycleRecipe(
            id = "f4",
            title = "Ekşi Mayalı Avokado & Poşe Yumurta",
            phase = CyclePhase.FOLLICULAR,
            mealTag = "Kahvaltı",
            cuisine = "Amerikan",
            prepMinutes = 10,
            calories = 340,
            protein = 13f, carbs = 28f, fat = 19f, fiber = 7.0f,
            benefitTag = "Sağlıklı Yağ & Kolin",
            summary = "Güne yüksek zihinsel odak ve dengeli kan şekeriyle başlatan klasik fit tabak.",
            ingredients = listOf(
                "1 kalın dilim ekşi mayalı tam tahıl ekmek",
                "1/2 olgun avokado",
                "1 poşe yumurta",
                "Taze fesleğen, çörek otu ve limon kabuğu"
            ),
            steps = listOf(
                "Ekmeği hafif kızartın ve ezilmiş avokadoyu sürün.",
                "Üzerine sıcak poşe yumurtayı ekleyin.",
                "Çörek otu, pul biber ve fesleğenle tamamlayın."
            )
        ),
        CycleRecipe(
            id = "f5",
            title = "Zeytinyağlı Enginar & Dereotlu Bakla",
            phase = CyclePhase.FOLLICULAR,
            mealTag = "Öğle",
            cuisine = "Türk",
            prepMinutes = 30,
            calories = 225,
            protein = 8f, carbs = 26f, fat = 10f, fiber = 9.5f,
            benefitTag = "Karaciğer Detoksu",
            summary = "Foliküler fazda östrojen metabolizmasını nazikçe destekleyen Ege klasiği.",
            ingredients = listOf(
                "2 adet enginar çanağı",
                "100 g bezelye ve küp havuç",
                "1 yemek kaşığı sızma zeytinyağı",
                "Bol taze dereotu ve yarım limon"
            ),
            steps = listOf(
                "Sebzeleri zeytinyağı ve limon suyuyla hafif çevirin.",
                "Enginar çanaklarını doldurup kısık ateşte yumuşayana dek pişirin.",
                "Soğuyunca bol dereotuyla servis edin."
            )
        ),
        CycleRecipe(
            id = "f6",
            title = "Yeşil Elma, Salatalık & Nane Smoothie",
            phase = CyclePhase.FOLLICULAR,
            mealTag = "Ara Öğün",
            cuisine = "Dünya & Temel",
            prepMinutes = 5,
            calories = 145,
            protein = 4f, carbs = 25f, fat = 3f, fiber = 5.2f,
            benefitTag = "Canlandırıcı Hidrasyon",
            summary = "Antrenman öncesi hafif enerji ve ferahlık sağlayan düşük kalorili içecek.",
            ingredients = listOf(
                "1 küçük yeşil elma",
                "1 salatalık",
                "1 avuç bebek ıspanak",
                "1 tatlı kaşığı keten tohumu ve 200 ml soğuk su"
            ),
            steps = listOf(
                "Tüm malzemeleri yüksek devirde pürüzsüz olana kadar çekin.",
                "Taze nane yaprağıyla hemen tüketin."
            )
        ),

        // OVULATION (6 recipes)
        CycleRecipe(
            id = "o1",
            title = "Nohutlu & Narlı Akdeniz Tabule",
            phase = CyclePhase.OVULATION,
            mealTag = "Öğle",
            cuisine = "Orta Doğu",
            prepMinutes = 15,
            calories = 280,
            protein = 10f, carbs = 34f, fat = 12f, fiber = 8.8f,
            benefitTag = "Antioksidan & Hafif Lif",
            summary = "Bol maydanoz, domates, salatalık ve kinoa ile ferah, ödem attırıcı öğle salatası.",
            ingredients = listOf(
                "1 demet maydanoz ve yarım demet nane",
                "3 yemek kaşığı haşlanmış kinoa veya bulgur",
                "1 çay bardağı haşlanmış nohut",
                "Nar taneleri, domates ve limon suyu"
            ),
            steps = listOf(
                "Yeşillikleri ince ince kıyın.",
                "Kinoa, nohut, küp domates ve nar tanelerini harmanlayın.",
                "Zeytinyağı ve limon suyuyla servis edin."
            )
        ),
        CycleRecipe(
            id = "o2",
            title = "Izgara Tavuklu & Mangolu Tayland Salatası",
            phase = CyclePhase.OVULATION,
            mealTag = "Akşam",
            cuisine = "Tayland",
            prepMinutes = 20,
            calories = 370,
            protein = 35f, carbs = 24f, fat = 14f, fiber = 5.0f,
            benefitTag = "Yüksek Protein & C Vitamini",
            summary = "Zirve enerjide kas onarımını destekleyen tatlı-ekşi egzotik yüksek protein salatası.",
            ingredients = listOf(
                "130 g ızgara tavuk göğsü",
                "1/2 olgun mango",
                "Kırmızı lahana, havuç şeritleri, kişniş",
                "Lime suyu ve 1 yemek kaşığı yer fıstığı"
            ),
            steps = listOf(
                "Izgara tavuğu ince şeritler halinde doğrayın.",
                "Mango, lahana ve havuçla karıştırıp lime sosu ekleyin.",
                "Üzerine kırılmış yer fıstığı serpin."
            )
        ),
        CycleRecipe(
            id = "o3",
            title = "Kabak Çekirdekli Yunan Cacığı & Sebze Çubukları",
            phase = CyclePhase.OVULATION,
            mealTag = "Ara Öğün",
            cuisine = "Yunan",
            prepMinutes = 8,
            calories = 195,
            protein = 11f, carbs = 14f, fat = 10f, fiber = 3.2f,
            benefitTag = "Çinko & Probiyotik",
            summary = "Ovulasyon döneminde hormon sentezi için değerli çinko ve serinletici protein.",
            ingredients = listOf(
                "150 g süzme yoğurt",
                "1 küçük rendelenmiş salatalık",
                "1 yemek kaşığı kavrulmuş kabak çekirdeği",
                "Dereotu, sarımsak, havuç ve kereviz sapı"
            ),
            steps = listOf(
                "Rendelenmiş salatalığın suyunu sıkıp yoğurtla karıştırın.",
                "Dereotu ve kabak çekirdeğiyle süsleyin.",
                "Taze sebze çubuklarıyla tüketin."
            )
        ),
        CycleRecipe(
            id = "o4",
            title = "Böğürtlenli Chia & Badem Sütü Pudingi",
            phase = CyclePhase.OVULATION,
            mealTag = "Kahvaltı",
            cuisine = "Dünya & Temel",
            prepMinutes = 5,
            calories = 240,
            protein = 8f, carbs = 22f, fat = 13f, fiber = 10.2f,
            benefitTag = "Antioksidan & Glutatyon",
            summary = "Gece öncesinden hazırlanan lif zengini, şişkinlik yapmayan hafif kahvaltı.",
            ingredients = listOf(
                "3 yemek kaşığı chia tohumu",
                "200 ml şekersiz badem sütü",
                "1/2 çay bardağı böğürtlen ve yaban mersini",
                "1 çay kaşığı tarçın"
            ),
            steps = listOf(
                "Chia ve badem sütünü cam kavanozda karıştırıp 1 gece bekletin.",
                "Sabah taze orman meyveleri ve tarçınla servis edin."
            )
        ),
        CycleRecipe(
            id = "o5",
            title = "Meksika Usulü Avokadolu Levrek Ceviche",
            phase = CyclePhase.OVULATION,
            mealTag = "Akşam",
            cuisine = "Meksika",
            prepMinutes = 20,
            calories = 265,
            protein = 29f, carbs = 12f, fat = 11f, fiber = 4.1f,
            benefitTag = "Hafif Protein & Selenyum",
            summary = "Östrojen pikinde mideyi yormayan, düşük kalorili ferah deniz ürünü tabağı.",
            ingredients = listOf(
                "140 g taze levrek fileto (küçük küpler)",
                "2 lime suyu",
                "1/4 avokado, kırmızı soğan ve kişniş",
                "Çeri domates"
            ),
            steps = listOf(
                "Balık küplerini lime suyunda soğukta 15 dakika bekletin.",
                "İnce doğranmış soğan, domates, avokado ve kişnişle harmanlayın."
            )
        ),
        CycleRecipe(
            id = "o6",
            title = "Caprese Kabak Spagetti & Fesleğen Pesto",
            phase = CyclePhase.OVULATION,
            mealTag = "Öğle",
            cuisine = "İtalyan",
            prepMinutes = 12,
            calories = 235,
            protein = 11f, carbs = 12f, fat = 16f, fiber = 3.5f,
            benefitTag = "Düşük Kalori & Ferahlık",
            summary = "Makarna keyfini çok daha hafif ve antioksidanlı sunan İtalyan esintisi.",
            ingredients = listOf(
                "2 orta boy spiral kesilmiş kabak",
                "60 g light mozzarella topları",
                "1 yemek kaşığı ev yapımı fesleğen pesto",
                "Çeri domates"
            ),
            steps = listOf(
                "Kabak şeritlerini tavada sadece 2 dakika çevirin.",
                "Domates, mozzarella ve pesto ile karıştırıp ılık servis edin."
            )
        ),

        // LUTEAL (6 recipes)
        CycleRecipe(
            id = "l1",
            title = "Tarçınlı Fırın Elma & Badem Ezmeli Yulaf",
            phase = CyclePhase.LUTEAL,
            mealTag = "Kahvaltı",
            cuisine = "Amerikan",
            prepMinutes = 12,
            calories = 355,
            protein = 12f, carbs = 46f, fat = 13f, fiber = 7.8f,
            benefitTag = "Kompleks Karb & Serotonin",
            summary = "PMS tatlı isteğini dengede tutan, uzun süre tok bırakan sıcak tarçınlı kase.",
            ingredients = listOf(
                "4 yemek kaşığı yulaf ezmesi",
                "200 ml yarım yağlı veya yulaf sütü",
                "1 küçük elma (dilimlenmiş)",
                "1 tatlı kaşığı badem ezmesi ve tarçın"
            ),
            steps = listOf(
                "Yulafı süt ve tarçınla kısık ateşte kıvam alana dek pişirin.",
                "Sıcak elma dilimleri ve badem ezmesiyle süsleyin."
            )
        ),
        CycleRecipe(
            id = "l2",
            title = "Fırında Baharatlı Nohutlu Tatlı Patates Dolması",
            phase = CyclePhase.LUTEAL,
            mealTag = "Akşam",
            cuisine = "Orta Doğu",
            prepMinutes = 35,
            calories = 395,
            protein = 14f, carbs = 54f, fat = 13f, fiber = 10.6f,
            benefitTag = "B6, Magnezyum & Lif",
            summary = "Luteal fazda artan kalori ihtiyacını doyurucu ve dengeli biçimde karşılar.",
            ingredients = listOf(
                "1 orta boy tatlı patates",
                "1 çay bardağı haşlanmış nohut",
                "2 yemek kaşığı süzme yoğurtlu tahin sosu",
                "Kimyon, toz biber ve maydanoz"
            ),
            steps = listOf(
                "Tatlı patatesi çatallayıp 200°C fırında 30 dakika yumuşatın.",
                "Baharatlı nohutla doldurup tahinli yoğurt sos gezdirin."
            )
        ),
        CycleRecipe(
            id = "l3",
            title = "Mercimekli Hint Dal & Sebzeli Karnabahar Pilavı",
            phase = CyclePhase.LUTEAL,
            mealTag = "Öğle",
            cuisine = "Hint",
            prepMinutes = 25,
            calories = 315,
            protein = 17f, carbs = 40f, fat = 9f, fiber = 11.2f,
            benefitTag = "Kan Şekeri Dengesi",
            summary = "Baharatlı sıcak aroması ve yüksek lifiyle PMS şişkinliğini hafifleten öğün.",
            ingredients = listOf(
                "1 çay bardağı sarı veya kırmızı mercimek",
                "150 g ince çekilmiş karnabahar",
                "Köri, zerdeçal, zencefil ve domates",
                "1 tatlı kaşığı hindistan cevizi yağı"
            ),
            steps = listOf(
                "Mercimeği baharatlar ve domatesle koyu kıvamda pişirin.",
                "Karnabaharı 5 dakika soteleyip pirinç yerine yanına servis edin."
            )
        ),
        CycleRecipe(
            id = "l4",
            title = "Muz, Bitter Çikolata & Cevizli Fit Kurabiye",
            phase = CyclePhase.LUTEAL,
            mealTag = "Tatlı",
            cuisine = "Dünya & Temel",
            prepMinutes = 18,
            calories = 185,
            protein = 5f, carbs = 22f, fat = 8.5f, fiber = 3.8f,
            benefitTag = "Magnezyum & Potasyum",
            summary = "Şeker ilavesiz 2 kurabiye porsiyonuyla çikolata krizlerine sağlıklı çözüm.",
            ingredients = listOf(
                "1/2 olgun muz (püre)",
                "3 yemek kaşığı yulaf unu/ezmesi",
                "1 kare %70 bitter çikolata (doğranmış)",
                "2 adet kırılmış ceviz içi"
            ),
            steps = listOf(
                "Muz püresi, yulaf, çikolata ve cevizi karıştırın.",
                "Yağlı kağıt üzerinde 180°C fırında 14 dakika pişirin."
            )
        ),
        CycleRecipe(
            id = "l5",
            title = "Fırın Hindi Köfte & Bulgur Sebze Tava",
            phase = CyclePhase.LUTEAL,
            mealTag = "Akşam",
            cuisine = "Türk",
            prepMinutes = 25,
            calories = 385,
            protein = 33f, carbs = 35f, fat = 12f, fiber = 6.2f,
            benefitTag = "Triptofan & B6",
            summary = "Ruh halini dengeleyen triptofan zengini hindi eti ve düşük glisemik bulgur.",
            ingredients = listOf(
                "120 g yağsız hindi kıyma",
                "1 çay bardağı pişmiş iri bulgur",
                "Közlenmiş biber ve kabak",
                "Kekik, kimyon, sarımsak"
            ),
            steps = listOf(
                "Baharatlı hindi köfteleri 190°C fırında 15 dakika pişirin.",
                "Bulgur ve fırın sebzelerle sıcak tabak hazırlayın."
            )
        ),
        CycleRecipe(
            id = "l6",
            title = "Kızarmış Kabak Çekirdekli & Muzlu Kakao Smoothie",
            phase = CyclePhase.LUTEAL,
            mealTag = "Ara Öğün",
            cuisine = "Fransız",
            prepMinutes = 5,
            calories = 225,
            protein = 11f, carbs = 26f, fat = 8.5f, fiber = 4.6f,
            benefitTag = "PMS Rahatlatıcı",
            summary = "Öğleden sonra yorgunluğunu ve tatlı arzusunu şefkatle yatıştıran yoğun lezzet.",
            ingredients = listOf(
                "1/2 dondurulmuş muz",
                "200 ml badem sütü veya laktozsuz süt",
                "1 yemek kaşığı kakao ve 1 tatlı kaşığı kabak çekirdeği",
                "1/2 ölçek protein tozu veya 2 yemek kaşığı süzme yoğurt"
            ),
            steps = listOf(
                "Tüm malzemeleri blenderda kremamsı kıvama gelene dek çekin.",
                "Üzerine kakao parçacıkları serperek için."
            )
        )
    )

    val exercises: List<ExerciseDefinition> = listOf(
        // Kardiyo
        ExerciseDefinition("e1", "Hızlı Yürüyüş (6 km/s)", "Kardiyo", 4.3, "Tempolu düz zemin yürüyüşü, eklem dostu yağ yakımı", 40),
        ExerciseDefinition("e2", "Hafif Koşu / Jogging (8 km/s)", "Kardiyo", 8.0, "Orta tempo açık hava veya koşu bandı koşusu", 30),
        ExerciseDefinition("e3", "Hızlı Koşu (10 km/s)", "Kardiyo", 10.0, "Yüksek kardiyo ve dayanıklılık koşusu", 25),
        ExerciseDefinition("e4", "İp Atlama", "Kardiyo", 11.8, "Kısa sürede yüksek kalori yakan ritmik kardiyo", 15),
        ExerciseDefinition("e5", "Bisiklet (Orta Tempo)", "Kardiyo", 6.8, "Açık hava veya sabit bisiklet antrenmanı", 35),
        ExerciseDefinition("e6", "Spinning / Kondisyon Bisikleti", "Kardiyo", 8.5, "Yüksek dirençli interval bisiklet dersi", 30),
        ExerciseDefinition("e7", "Eliptik Bisiklet", "Kardiyo", 5.5, "Düşük eklem baskısıyla tüm vücut kardiyo", 30),
        ExerciseDefinition("e8", "Merdiven Çıkma", "Kardiyo", 8.8, "Kalça ve bacak odaklı yüksek tempo tırmanış", 20),
        ExerciseDefinition("e9", "Yüzme (Serbest, Orta)", "Kardiyo", 7.0, "Tüm kas gruplarını çalıştıran ferah kardiyo", 30),
        ExerciseDefinition("e10", "Kürek Çekme (Ergometre)", "Kardiyo", 7.5, "Sırt, kol ve kardiyo birleşimi yüksek verim", 25),

        // Güç
        ExerciseDefinition("e11", "Vücut Ağırlığı Antrenmanı", "Güç", 4.8, "Şınav, squat, lunge ve plank serileri", 30),
        ExerciseDefinition("e12", "Dambıl / Ağırlık Çalışması", "Güç", 5.0, "Kas kütlesini koruyup metabolizmayı hızlandırır", 40),
        ExerciseDefinition("e13", "Kettlebell Swing & Güç", "Güç", 7.8, "Patlayıcı güç ve arka zincir şekillendirme", 25),
        ExerciseDefinition("e14", "Direnç Bandı Şekillendirme", "Güç", 3.8, "Evde kalça, bacak ve kol sıkılaştırma", 30),
        ExerciseDefinition("e15", "Core & Karın Antrenmanı", "Güç", 4.2, "Plank, dead bug ve derin karın aktivasyonu", 20),

        // Yoga & Pilates
        ExerciseDefinition("e16", "Mat Pilates", "Yoga & Pilates", 3.6, "Duruş, esneklik ve ince kas tonusu", 40),
        ExerciseDefinition("e17", "Reformer Pilates", "Yoga & Pilates", 4.5, "Yay dirençli derin kas ve core kontrolü", 45),
        ExerciseDefinition("e18", "Vinyasa Flow Yoga", "Yoga & Pilates", 4.0, "Nefesle uyumlu akışkan ve canlandırıcı yoga", 40),
        ExerciseDefinition("e19", "Hatha & Restoratif Yoga", "Yoga & Pilates", 2.5, "Âdet dönemi ve stres azaltma için nazik esneme", 30),
        ExerciseDefinition("e20", "Barre & Esneme", "Yoga & Pilates", 3.8, "Bale esintili bacak ve kalça izometrik çalışması", 35),

        // HIIT
        ExerciseDefinition("e21", "Evde HIIT Antrenmanı", "HIIT", 9.5, "30 sn maksimum efor / 15 sn dinlenme", 20),
        ExerciseDefinition("e22", "Tabata (4 dk Bloklar)", "HIIT", 10.5, "Çok yoğun kısa aralıklı metabolik çalışma", 16),
        ExerciseDefinition("e23", "Burpee & Jumping Jack Devresi", "HIIT", 9.0, "Ekipmansız yüksek nabız yağ yakımı", 20),
        ExerciseDefinition("e24", "Boks / Kickboks Kardiyo", "HIIT", 8.2, "Stres attırıcı üst vücut ve nabız antrenmanı", 30),

        // Dans
        ExerciseDefinition("e25", "Zumba", "Dans", 7.2, "Eğlenceli Latin ritimleriyle tempolu kardiyo", 40),
        ExerciseDefinition("e26", "Serbest Dans Kardiyo", "Dans", 5.8, "Müzik eşliğinde ritmik tüm vücut hareketi", 30),
        ExerciseDefinition("e27", "Step Aerobik", "Dans", 7.5, "Yüksek enerjili koreografili basamak çalışması", 35),

        // Doğa & Spor
        ExerciseDefinition("e28", "Doğa Yürüyüşü / Trekking", "Doğa & Spor", 6.0, "Eğimli arazide keyifli kalori yakımı", 60),
        ExerciseDefinition("e29", "Tenis (Tekler)", "Doğa & Spor", 7.3, "Çeviklik, koordinasyon ve interval koşu", 45),
        ExerciseDefinition("e30", "Voleybol", "Doğa & Spor", 4.0, "Takım oyunu ile aktif zıplama ve hareket", 45),
        ExerciseDefinition("e31", "Basketbol", "Doğa & Spor", 7.0, "Yüksek tempolu kort içi kondisyon", 45),
        ExerciseDefinition("e32", "Badminton", "Doğa & Spor", 5.5, "Hızlı refleks ve hafif kardiyo sporu", 40),

        // Günlük
        ExerciseDefinition("e33", "Ev Temizliği (Aktif)", "Günlük", 3.3, "Süpürme, silme ve düzenleme işleri", 45),
        ExerciseDefinition("e34", "Bahçe İşleri", "Günlük", 3.8, "Dikim, sulama ve hafif toprak çalışması", 45),
        ExerciseDefinition("e35", "Alışveriş & Şehir Yürüyüşü", "Günlük", 2.8, "Gün içi hafif adımlar ve poşet taşıma", 50),
        ExerciseDefinition("e36", "Bebek / Çocukla Aktif Oyun", "Günlük", 3.5, "Park ve ev içi tempolu oyun zamanı", 40)
    )
}
