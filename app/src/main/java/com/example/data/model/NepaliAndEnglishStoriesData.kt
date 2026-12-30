package com.example.data.model

object EnglishStoriesData {
    val stories: List<StoryEntry> = listOf(
        // KIDS & CHILDREN (ENGLISH)
        StoryEntry(
            id = "story_en_kids_owl",
            title = "The Clockmaker's Little Owl",
            subtitle = "A gentle bedtime adventure about patience and helping others shine",
            language = StoryLanguage.ENGLISH,
            audience = StoryAudience.KIDS,
            readMinutes = 4,
            moodTag = "Kids • Gentle Bedtime",
            moral = "Everyone has a quiet gift that becomes brightest right when someone needs it.",
            authorNote = "SauraTV Kids Storytelling • English",
            paragraphs = listOf(
                "At the edge of Maplewood Town stood a crooked little shop filled with ticking clocks, brass gears, and warm amber lanterns. Inside lived old Mr. Barnaby and a tiny silver-feathered owl named Pip, who had never quite learned how to hoot loudly like the bigger owls in the forest.",
                "Every evening at seven, Pip perched beside the window to watch the streetlamps blink awake one by one. Whenever a clock stopped, Pip gently tapped the glass with his beak until Mr. Barnaby adjusted the tiny pendulum.",
                "One snowy December night, the town's grand tower clock froze right before midnight. The baker couldn't tell when to bake the morning bread, and the sleepy town grew anxious beneath the falling snow.",
                "While the wind howled too loudly for lanterns to stay lit outside, Pip flew softly through the quiet belfry, carrying a single glowing ember from the fireplace in a brass thimble. With soft wingbeats, he warmed the frozen gear just enough for it to turn again.",
                "At twelve o'clock sharp, the golden chimes rang across the valley. Pip didn't need a loud hoot after all—he curled back onto his velvet cushion beside the warm stove and drifted to sleep smiling."
            )
        ),
        StoryEntry(
            id = "story_en_kids_fox",
            title = "Pippin and the Whispering Pine",
            subtitle = "How a curious fox discovered the secret of sharing in the silver woods",
            language = StoryLanguage.ENGLISH,
            audience = StoryAudience.KIDS,
            readMinutes = 5,
            moodTag = "Kids • Woodland Fable",
            moral = "Kindness shared in secret always grows back twice as strong.",
            authorNote = "SauraTV Kids Storytelling • English",
            paragraphs = listOf(
                "In a valley painted with moss and morning mist lived a young red fox named Pippin, whose curiosity was always two paw-steps ahead of his caution. His favorite friend was the oldest pine tree on the ridge, whose needles hummed like quiet violins whenever the breeze blew.",
                "One dry autumn week, the forest brook grew shallow, and the hedgehogs carried empty acorn cups up and down the dusty trail. Pippin remembered hearing the Whispering Pine murmur about a cool spring hidden beneath three mossy stones.",
                "Instead of keeping the spring for himself, Pippin spent the whole afternoon digging a neat little channel with his paws and lining it with smooth river pebbles so even the smallest mice could drink safely.",
                "By sunset, deer, rabbits, and bluejays gathered peacefully by the sparkling water. As the moon rose over the pines, the old tree dropped a single golden pinecone right beside Pippin's den—the forest's quiet way of saying thank you."
            )
        ),
        StoryEntry(
            id = "story_en_kids_cloud",
            title = "The Boy Who Borrowed a Cloud",
            subtitle = "An imaginative dreamscape floating above quiet rooftops",
            language = StoryLanguage.ENGLISH,
            audience = StoryAudience.KIDS,
            readMinutes = 4,
            moodTag = "Kids • Dream Voyage",
            moral = "Imagination turns ordinary evenings into boundless wonder.",
            authorNote = "SauraTV Kids Bedtime • English",
            paragraphs = listOf(
                "Whenever rain washed the city streets clean, eight-year-old Leo climbed up to his attic window to watch the low silver clouds drift past the chimneys. One twilight, a cloud the size of a cozy armchair bumped softly against his windowsill.",
                "Before he could blink, Leo stepped lightly onto the cool cotton mist and floated up past the church spire, past the kites resting on telephone wires, and right into the quiet upper sky where the first stars were waking up.",
                "From up there, every house looked like a tiny glowing matchbox full of warm dinners and bedtime stories. When Leo yawned, the cloud tilted gently back toward his open window and tucked him softly under his quilt—leaving only three drops of silver dew on the sill."
            )
        ),

        // NORMAL & EVERYDAY READERS (ENGLISH)
        StoryEntry(
            id = "story_en_general_lighthouse",
            title = "The Lighthouse Keeper's Ledger",
            subtitle = "Finding quiet purpose in a fast-moving world",
            language = StoryLanguage.ENGLISH,
            audience = StoryAudience.GENERAL,
            readMinutes = 6,
            moodTag = "Inspiring • Life & Purpose",
            moral = "Steadiness in small daily duties quietly safeguards more lives than we ever know.",
            authorNote = "SauraTV Modern Short Fiction",
            paragraphs = listOf(
                "For thirty-two years, Arthur kept a leather-bound ledger on the oak desk of Cape Halcyon Lighthouse. Every evening before dusk, he polished the curved brass reflector, checked the oil pressure, and wrote down two lines: wind direction and the name of any ship passing on the horizon.",
                "In an age of satellite GPS and automated buoys, his nephew visiting from the city asked gently why Arthur still kept every single log entry by hand. 'Nobody reads paper ledgers anymore, Uncle.'",
                "Arthur poured two mugs of dark roast coffee and pointed toward the harbor pier below. The next morning, a retired cargo captain walked up the steep stone steps holding a framed photograph of a storm from 1998. When radar failed in blinding fog that night, it was Arthur's steady beacon—logged at 2:14 a.m.—that guided forty crewmen safely past the reef.",
                "Driving back toward the city that evening, Arthur's nephew stopped rushing through traffic lights. Some forms of work don't make noise—they simply keep the light on when someone else needs a harbor."
            )
        ),
        StoryEntry(
            id = "story_en_general_bakery",
            title = "A Bench Across from the Bakery",
            subtitle = "A warm slice-of-life story about community and quiet generosity",
            language = StoryLanguage.ENGLISH,
            audience = StoryAudience.GENERAL,
            readMinutes = 5,
            moodTag = "Heartwarming • Community",
            moral = "Warmth offered without pride turns strangers into neighbors.",
            authorNote = "SauraTV Everyday Stories",
            paragraphs = listOf(
                "Every weekday at 6:30 a.m., Claire unlocked the green door of Hearthstone Bakery while the street was still blue with dawn. Inside, cardamom buns and sourdough loaves filled the corner block with cinnamon steam.",
                "On the wooden bench across the street sat an elderly violinist named Tomas, resting between early morning subway busking shifts. Without ever making a speech, Claire began leaving a paper bag with two warm rolls and black tea on the corner counter labeled 'For the Musician.'",
                "Weeks later, when Claire sprained her wrist lifting flour sacks and worried she couldn't afford extra help for the weekend rush, Tomas showed up at 5:45 a.m. with his two college-age granddaughters ready to pack boxes and greet customers.",
                "That Saturday became the busiest day Hearthstone had ever seen, ending with Tomas playing soft waltzes on the sidewalk while neighbors shared leftover pastries beneath the streetlamps."
            )
        ),
        StoryEntry(
            id = "story_en_general_bookshop",
            title = "The Margin Note on Elm Street",
            subtitle = "Two readers connected across decades by a forgotten bookmark",
            language = StoryLanguage.ENGLISH,
            audience = StoryAudience.GENERAL,
            readMinutes = 5,
            moodTag = "Literary • Serendipity",
            moral = "The kindness we place inside ordinary things travels farther than we imagine.",
            authorNote = "SauraTV Contemporary Fiction",
            paragraphs = listOf(
                "Inside a secondhand paperback bought for four dollars on a rainy Tuesday, Maya found a faded train ticket dated 1996 and a sentence penciled delicately in the margin: 'If you're reading this during a hard week, walk down to the river at sunset—it always helps.'",
                "Curious and tired from months of late hospital shifts, Maya walked to the riverfront bench that evening for the first time in a year. Watching swans glide across copper water softened a knot in her chest she hadn't noticed carrying.",
                "When she finished the novel a month later, she left her own small pencil note beneath the 1996 line and returned the book to the shop's 'Pay It Forward' shelf—turning a stranger's small tenderness into an ongoing tradition."
            )
        ),

        // HIGH-END DAILY NIGHT STORIES (ENGLISH)
        StoryEntry(
            id = "story_en_night_observatory",
            title = "The Midnight Observatory",
            subtitle = "High-end nocturnal prose beneath alpine stars for deep wind-down rest",
            language = StoryLanguage.ENGLISH,
            audience = StoryAudience.DAILY_NIGHT,
            readMinutes = 7,
            moodTag = "High-End Night • Deep Rest",
            moral = "Beneath timeless constellations, tomorrow can wait until morning.",
            authorNote = "SauraTV Midnight Sanctuary • Night Series",
            isFeaturedNight = true,
            paragraphs = listOf(
                "High above the timberline, where the last pine needles meet silver granite, sits a glass-domed observatory bathed in velvet silence. Inside, no screens flicker and no alarms ring; only the brass telescope turns slowly in step with the Earth's unhurried spin.",
                "Tonight the air is crystal clear. Through the eyepiece, Saturn hangs suspended like a pearl inside delicate rings of ice, untouched by traffic, deadlines, or hurried conversations. Down in the valley far below, warm amber lights go out one by one across sleeping villages.",
                "The night astronomer brews peppermint tea in a heavy stoneware cup and listens to wind brushing across the snowline. Every thought that felt urgent at noon begins to soften at midnight, shrinking gently against the quiet scale of deep space.",
                "Let your breathing slow to match the steady turn of the sky. Your shoulders settle into the cushion, your eyes rest away from bright glass, and the night wraps around the room like warm wool. Everything that needs doing will greet you rested in the light."
            )
        ),
        StoryEntry(
            id = "story_en_night_lantern_river",
            title = "Lanterns on the Quiet River",
            subtitle = "Slow riverside twilight meditation crafted for calm evening sleep",
            language = StoryLanguage.ENGLISH,
            audience = StoryAudience.DAILY_NIGHT,
            readMinutes = 6,
            moodTag = "High-End Night • Serene Drift",
            moral = "Peace arrives not by holding tightly, but by letting the current carry what is finished.",
            authorNote = "SauraTV Daily Night Sanctuary",
            isFeaturedNight = true,
            paragraphs = listOf(
                "Picture a winding river bordered by weeping willows long after dusk has fallen. Paper lanterns float downstream at a gentle walking pace, casting golden ripples onto water dark as polished obsidian.",
                "A small cedar boat glides past timber bridges without a motor, steered only by a quiet wooden oar that dips and lifts in slow four-second rhythms. Crickets sing softly along the reeds, keeping an ancient tempo older than cities.",
                "With every lantern that drifts past the bend, imagine placing one lingering worry of the day inside its warm paper glow and watching it float harmlessly out toward the wide sea.",
                "Now only the soft lap of water against cedar remains. The horizon turns deep indigo, your mind settles into quiet stillness, and sleep opens like a calm harbor."
            )
        ),
        StoryEntry(
            id = "story_en_night_velvet_minutes",
            title = "Twelve Velvet Minutes Before Sleep",
            subtitle = "Minimalist luxury evening reflection for peaceful night listening",
            language = StoryLanguage.ENGLISH,
            audience = StoryAudience.DAILY_NIGHT,
            readMinutes = 6,
            moodTag = "High-End Night • Mindfulness",
            moral = "Rest is not earned by exhaustion; it is welcomed by stillness.",
            authorNote = "SauraTV Evening Collection",
            isFeaturedNight = true,
            paragraphs = listOf(
                "There is a brief, sacred threshold between the last lamp clicking off and the first quiet dream arriving. Rain taps softly against tall library windows while distant trains hum along steel tracks miles away—a comforting reminder that the world stays safely on watch while you rest.",
                "Feel the weight of gravity gently holding you against soft pillows. Notice three quiet things around you right now: the cool hush of evening air, the steady rhythm of your own heartbeat, and the complete absence of anywhere you need to rush.",
                "Whatever went unfinished today has permission to pause until sunrise. Tomorrow brings its own strength; tonight belongs solely to deep, uninterrupted peace."
            )
        )
    )
}

object NepaliStoriesData {
    val stories: List<StoryEntry> = listOf(
        // KIDS & CHILDREN (NEPALI)
        StoryEntry(
            id = "story_ne_kids_yak",
            title = "हिमालको सानो याक र सुनौलो घण्टी",
            subtitle = "हिमाली गाउँको इमानदारी र साहसको रमाइलो बाल कथा",
            language = StoryLanguage.NEPALI,
            audience = StoryAudience.KIDS,
            readMinutes = 4,
            moodTag = "Kids • हिमाली बाल कथा",
            moral = "साँचो मित्रता र साहसले कठिन बाटो पनि रमाइलो बनाउँछ।",
            authorNote = "SauraTV Nepali Bal Katha • Original",
            paragraphs = listOf(
                "माथि मुस्ताङको सुन्दर पहाडी गाउँमा 'कालु' नामको एउटा सानो र फुर्तिलो याक बस्थ्यो। उसको घाँटीमा बज्ने सानो सुनौलो घण्टीको मधुर आवाज सुनेर गाउँका सबै केटाकेटीहरू रमाउँथे।",
                "एक साँझ बाक्लो कुहिरो लाग्दा बाख्राको एउटा सानो पाठो चौरबाट घर फर्किने बाटो बिर्सिएर चट्टानको कापमा अड्कियो। चिसो हावा चल्न थालेकाले सबै जना चिन्तित भए।",
                "कालुले आफ्नो सुनौलो घण्टी बजाउँदै र सुँघ्दै कुहिरोभित्र बाटो खोज्न थाल्यो। घण्टीको टुनटुन आवाज सुनेर त्यो सानो पाठोले हिम्मत पायो र करायो। कालुले बिस्तारै उसलाई न्यानो खोरसम्म सुरक्षित ल्याइपुऱ्यायो।",
                "त्यस रात हजुरआमाले कालुलाई तातो जौको पिठो खान दिनुभयो र भन्नुभयो, 'सच्चा साथी त्यही हो जसले अरूको मुसीबतमा बाटो देखाइदिन्छ।' कालु खुसीले गुनगुनाउँदै मस्त निदायो।"
            )
        ),
        StoryEntry(
            id = "story_ne_kids_suga",
            title = "नानीमाया र बोल्ने पहाडी सुगा",
            subtitle = "विवेक, मिठो बोली र प्रकृतिको मायाको कथा",
            language = StoryLanguage.NEPALI,
            audience = StoryAudience.KIDS,
            readMinutes = 4,
            moodTag = "Kids • मिठो बोली",
            moral = "विनम्र बोली र राम्रो बानीले सबैको मन जित्न सकिन्छ।",
            authorNote = "SauraTV Nepali Kids • Original",
            paragraphs = listOf(
                "काठमाडौँ उपत्यकाको हरियो डाँडाको काखमा सानी नानीमाया बस्थिन्। उनको बगैँचामा पैयुँ र गुराँसका बोटहरू ढकमक्क फुलेका थिए। एक बिहान घाइते पखेटा भएको एउटा हरियो पहाडी सुगा उनको आँगनमा झऱ्यो।",
                "नानीमायाले मायाले सुगाको पखेटा सफा गरिदिइन् र मिठो फलफूल खुवाइन्। केही दिनमै सुगा निको भयो र उड्न सक्ने भयो, तर उड्नुअघि उसले भन्यो, 'नानी, तिम्रो दया र मीठो बोली म कहिल्यै बिर्सन्नँ।'",
                "त्यसपछि हरेक बिहान सुगा डाँडाबाट झरेर बगैँचाको डालीमा बस्थ्यो र गाउँभरिका बालबालिकालाई जंगलका रमाइला गीत र कथाहरू सुनाउँथ्यो।"
            )
        ),
        StoryEntry(
            id = "story_ne_kids_juneli",
            title = "जुनेली रात र बादलको पुल",
            subtitle = "साना नानीबाबुलाई सुताउने शान्त र मीठो रात्रि कल्पना कथा",
            language = StoryLanguage.NEPALI,
            audience = StoryAudience.KIDS,
            readMinutes = 4,
            moodTag = "Kids • Bedtime Magic",
            moral = "न्यानो सपना र शान्त मनले भोलिको बिहानी उज्यालो बनाउँछ।",
            authorNote = "SauraTV Nepali Lullaby Tale",
            paragraphs = listOf(
                "राति आकाशमा जून टहटह लागेको बेला सेता बादलहरूले हिमालको एक चुचुरोदेखि अर्को चुचुरोसम्म नरम कपासको पुल बनाउँछन् रे। त्यही पुलमा साना ताराहरू लुकामारी खेल्छन्।",
                "झ्यालबाट हेरिरहेकी सानी पियाले मनमनै भनिन्, 'कति नरम बादल होला!' उनको मीठो कल्पना सुनेर हावाले पियाको कोठामा शीतल र सुगन्धित बतास पठाइदियो।",
                "आँखा चिम्लिँदै गर्दा पियालाई लाग्यो कि उनी पनि त्यो चम्किलो बादलमाथि बसेर जूनतारासँग मुस्कुराउँदै छिन्, अनि हेर्दाहेर्दै उनी गहिरो मीठो निद्रामा डुबिन्।"
            )
        ),

        // NORMAL & EVERYDAY READERS (NEPALI)
        StoryEntry(
            id = "story_ne_general_chautari",
            title = "बर-पिपलको चौतारी र थकित यात्री",
            subtitle = "जीवनको गति, सन्तुष्टि र मानवीय आत्मीयताको नेपाली कथा",
            language = StoryLanguage.NEPALI,
            audience = StoryAudience.GENERAL,
            readMinutes = 6,
            moodTag = "Heartwarming • नेपाली जीवनशैली",
            moral = "जीवन केवल गन्तव्यमा पुग्ने हतार होइन, बाटोको शीतलता महसुस गर्ने कला पनि हो।",
            authorNote = "SauraTV Nepali Literature • Original",
            paragraphs = listOf(
                "पाल्पाको उकालो बाटोमा सधैँझैँ वर र पिपलको पुरानो चौतारी यात्रीहरूलाई शीतल छाया दिइरहेथ्यो। शहरको व्यस्त जागिर छोडेर वर्षौँपछि गाउँ फर्किएका सुमन त्यही ढुङ्गे चौतारीमा झोला बिसाएर बसे।",
                "घाम चर्को थियो तर चौतारीमुनि चल्ने चिसो बतासले सारा थकान हरिरहेथ्यो। नजिकै बसिरहनुभएका ७० वर्षीय हजुरबुवाले तामाको लोटाबाट चिसो पानी दिँदै सोध्नुभयो, 'बाबु, सहरमा त समय नै पाइन्न भन्छन् नि, आज कसरी यति बेर चौतारीमा?'",
                "सुमनले मुस्कुराउँदै उत्तर दिए, 'हजुरबुवा, दौडँदा-दौडँदै थाहा भयो कि हामीले कमाउन खोजेको सुख त सहरको भीडमा होइन, यही शान्त हावा र अपनत्वमा पो लुकेको रहेछ।'",
                "त्यो दिन चौतारीमा बसेका सबै गाउँलेहरूसँग साटिएको दोहोरो हाँसो र सरल चियाको स्वादले सुमनलाई जीवनको सबैभन्दा ठूलो पाठ सिकाइदियो—साँचो समृद्धि शान्त मनमा हुन्छ।"
            )
        ),
        StoryEntry(
            id = "story_ne_general_ilam",
            title = "इलामको बिहानी कुहिरो र चियाबारी",
            subtitle = "परिश्रम, कृतज्ञता र पारिवारिक प्रेमको सुन्दर कथा",
            language = StoryLanguage.NEPALI,
            audience = StoryAudience.GENERAL,
            readMinutes = 5,
            moodTag = "Inspiring • प्रकृति र श्रम",
            moral = "मिहिनेतले सिञ्चिएको पसिना र परिवारको साथ नै जीवनको साँचो धन हो।",
            authorNote = "SauraTV Nepali Everyday Reads",
            paragraphs = listOf(
                "अन्तोडाँडाबाट पहिलो सूर्योदयको सुनौलो किरण झर्दा इलामका हरिया चियाबारीहरू हिराजस्तै टल्कन्छन्। बिहानै डोको बोकेर चियाको मुना टिप्न निस्कने कमला दिदीको मुहारमा सधैँ एउटा शान्त मुस्कान देखिन्छ।",
                "विदेशबाट फर्केका उनका भाइले दिदीलाई सोधे, 'दिदी, यति कठिन उकालो-ओरालोमा पनि तिमी कसरी सधैँ यति खुसी रहन सक्छ्यौ?'",
                "दिदीले भर्खरै टिपेको हरियो तीनपाते मुना देखाउँदै भनिन्, 'भाइ, जब तिमी आफ्नो माटो र मिहिनेतलाई माया गर्छौ, तब काम बोझ होइन, पूजा बन्छ। बेलुका घर फर्केर परिवारसँग तातो दालभात खाँदा स्वर्ग यहीँ छ जस्तो लाग्छ।'",
                "त्यो बिहान चियाको बगैँचामा उठेको सुनौलो घामले भाइको मनमा पनि आफ्नै देश र कर्मप्रति गहिरो सम्मान जगाइदियो।"
            )
        ),
        StoryEntry(
            id = "story_ne_general_pokhara",
            title = "फेवातालको पुरानो माझी र शान्त साँझ",
            subtitle = "साधारण जीवनभित्र लुकेको गहिरो दर्शन",
            language = StoryLanguage.NEPALI,
            audience = StoryAudience.GENERAL,
            readMinutes = 5,
            moodTag = "Reflective • पोखराको साँझ",
            moral = "मन शान्त भएपछि मात्र पानीमा आकाशको सफा प्रतिबिम्ब देखिन्छ।",
            authorNote = "SauraTV Nepali Stories",
            paragraphs = listOf(
                "साँझ पर्न लाग्दा फेवातालको पानीमा माछापुच्छ्रे हिमालको छायाँ सुनौलो रङमा टल्किन्छ। रङ्गीन डुङ्गाहरू किनारा लाग्दै गर्दा बुढा माझी रामबहादुर सधैँ आफ्नी सानी डुङ्गा पुछपाछ पारेर तालबाराहीतर्फ हेरी मुस्कुराउँछन्।",
                "एक दिन एउटा तनावग्रस्त लेखकले उनको डुङ्गा भाडामा लिएर सोधे, 'तपाईं दिनभरि एउटै तालमा चप्पू चलाएर दिक्क हुनुहुन्न?'",
                "रामबहादुरले तालको बीचमा चप्पू रोके र भने, 'हेर्नुस् सर, जब म चप्पू जोरले चलाउँछु पानी छचल्किन्छ र हिमालको छायाँ भाँचिन्छ। जब म एकछिन शान्त बस्छु, सिङ्गो हिमाल मेरै तालमा आएर बस्छ। जीवन पनि यस्तै त हो।'"
            )
        ),

        // HIGH-END DAILY NIGHT STORIES (NEPALI)
        StoryEntry(
            id = "story_ne_night_sagarmatha",
            title = "सगरमाथाको काखमा मध्यरातको मौनता",
            subtitle = "गहिरो विश्राम र आत्मिक शान्तिका लागि उच्च-स्तरीय नेपाली रात्रि कथा",
            language = StoryLanguage.NEPALI,
            audience = StoryAudience.DAILY_NIGHT,
            readMinutes = 7,
            moodTag = "High-End Night • हिमाली रात्रि शान्ति",
            moral = "रातिको निस्तब्ध आकाशमुनि आजका सबै चिन्ता बिसाएर शान्तिले विश्राम लिनु नै जीवनको कला हो।",
            authorNote = "SauraTV Midnight Sanctuary • Nepali",
            isFeaturedNight = true,
            paragraphs = listOf(
                "रातको बाह्र बज्दा जब उच्च हिमाली उपत्यकाका सबै ढुङ्गे घरहरूमा मट्टीतेल र बिजुलीका बत्ती निभ्छन्, तब सगरमाथा र अमादब्लमका सेता शिखरहरू चन्द्रमाको चिसो चाँदीजस्तो उज्यालोमा चम्किन थाल्छन्। त्यो बेला पहाडको काखमा अनौठो, दिव्य मौनता छाउँछ।",
                "कल्पना गर्नुहोस्—तपाईं न्यानो ऊनी कम्बल ओढेर एउटा शान्त झ्यालनेर विश्राम गरिरहनुभएको छ। बाहिर लाखौँ ताराहरू मखमली आकाशमा झिलमिलाइरहेका छन् र टाढा कतै हिमनदीको मधुर, एकनासको प्रवाह सुनिन्छ।",
                "दिनभरिको दौडधुप, मोबाइलका सन्देश, अनि भोलि के होला भन्ने सारा प्रश्नहरू हिमालको चिसो बतासमा बिस्तारै पग्लिएर हराउँदै छन्। यहाँ समय हतारिँदैन; हजारौँ वर्षदेखि यी पर्वतहरू यसैगरी स्थिर र धैर्यवान् उभिएका छन्।",
                "लम्बा र शान्त सास लिनुहोस्। शरीरको हरेक अङ्ग हल्का हुँदै गइरहेको अनुभव गर्नुहोस्। जब प्रकृतिले नै रातलाई विश्रामका लागि बनाएको छ, तब तपाईंको मन पनि गहिरो, न्यानो निद्रामा अटाउन तयार छ। शुभ रात्रि।"
            )
        ),
        StoryEntry(
            id = "story_ne_night_taraharu",
            title = "घान्द्रुकको आकाश र ताराहरूको मूक संगीत",
            subtitle = "शान्त पहाडी रातमा मनलाई आराम दिने साहित्यिक रात्रि कथा",
            language = StoryLanguage.NEPALI,
            audience = StoryAudience.DAILY_NIGHT,
            readMinutes = 6,
            moodTag = "High-End Night • Cosmic Calm",
            moral = "चकमन्न रातको अँध्यारोमै आकाशका सबैभन्दा उज्याला ताराहरू देखिन्छन्।",
            authorNote = "SauraTV Daily Night Nepali",
            isFeaturedNight = true,
            paragraphs = listOf(
                "ढुङ्गाले छापेको घान्द्रुकको बाटोमा राति अबेर झ्याउँकिरीको एकनासको झङ्कारबाहेक अरू केही सुनिँदैन। माथि आकाशगंगा यति नजिक देखिन्छ मानौँ हात उठाउँदा ताराको धुलो हत्केलामा झर्छ कि जस्तो।",
                "संसारका ठूला सहरहरू निदाउन नमानिरहेको बेला पहाडको सानो आँगनमा चिसो शीत र तातो अदुवा चियाको बाफले समयलाई रोकिदिन्छ। यहाँ कोही जित्न दौडिरहेको छैन, कोही हार्ने डरमा छैन।",
                "आँखा चिम्लिँदा पहाडी सल्लाघारीको सुसेली कुनै पुरानो आमाले गाउने लोरी जस्तै लाग्छ। त्यो मधुर धुनसँगै आजको दिनलाई धन्यवाद दिँदै मनलाई पूर्ण विश्राम दिनुहोस्।"
            )
        ),
        StoryEntry(
            id = "story_ne_night_ratiko_prahar",
            title = "रात्रिको शान्त प्रहर र निद्राको दैलो",
            subtitle = "मनको कोलाहल मेटाएर सुखद निद्रा जगाउने दैनिक रात्रि कथा",
            language = StoryLanguage.NEPALI,
            audience = StoryAudience.DAILY_NIGHT,
            readMinutes = 6,
            moodTag = "High-End Night • Peaceful Sleep",
            moral = "क्षमा र कृतज्ञतासहित सुत्ने मानिसको भोलि सधैँ उज्यालो हुन्छ।",
            authorNote = "SauraTV Night Collection • Nepali",
            isFeaturedNight = true,
            paragraphs = listOf(
                "दिन जतिसुकै व्यस्त या कठिन किन नहोस्, साँझ परेपछि प्रत्येक पन्छी आफ्नो गुँडमा फर्कन्छ। हाम्रो मन पनि दिनभरि विचारका आकाशमा उडेपछि राति शान्तितिर फर्कन चाहन्छ।",
                "अब सिरानीमा टाउको राख्दा सोच्नुहोस्—आज तपाईंले कसैलाई मुस्कान दिनुभयो, कुनै नयाँ कुरा सिक्नुभयो, र सास फेर्न पाउनुभयो। यति नै काफी छ एउटा सुन्दर दिन पूरा हुन।",
                "अधूरा कामहरू भोलिको उज्यालोका लागि छाडिदिनुहोस्। बाहिरको शीतल रात र भित्रको शान्त धड्कनसँगै अब बिस्तारै सपनाको शान्त बगैँचामा प्रवेश गर्नुहोस्।"
            )
        )
    )
}
