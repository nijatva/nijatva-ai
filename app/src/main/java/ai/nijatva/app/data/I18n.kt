package ai.nijatva.app.data

/**
 * Text used by the app shell, the composer and the sheets.  Answer content is
 * built in [ContentEn] / [ContentHi]; everything a user reads around it lives
 * here so both languages stay in step.
 */
interface Strings {

    // shell
    val appTitle: String
    val appSubtitle: String
    val newChat: String
    val searchChats: String
    val recent: String
    val language: String
    val english: String
    val hindi: String
    val theme: String
    val light: String
    val dark: String
    val placeholder: String
    val hint: String
    val greeting: String
    val sub: String
    val tryThese: String
    val tags: List<String>
    val untitled: String
    val empty: String
    val deleted: String

    // modes
    val auto: ModeLabel
    val study: ModeLabel
    val research: ModeLabel
    val thinking: ModeLabel
    val suggestions: List<String>
    val modeReasons: ModeReason
    val autoDetected: String

    fun modeLabel(mode: Mode): ModeLabel = when (mode) {
        Mode.AUTO -> auto
        Mode.STUDY -> study
        Mode.RESEARCH -> research
        Mode.THINKING -> thinking
    }

    fun modeReason(mode: Mode): String = when (mode) {
        Mode.AUTO -> modeReasons.forMode(mode)
        Mode.STUDY -> modeReasons.forMode(mode)
        Mode.RESEARCH -> modeReasons.forMode(mode)
        Mode.THINKING -> modeReasons.forMode(mode)
    }

    // message actions
    val copy: String
    val copied: String
    val regenerate: String
    val share: String
    val shareFail: String
    val nothingToShare: String
    val reasoning: String
    val shareTitle: String

    // voice
    val voiceUnsupported: String
    val voiceDenied: String
    val voiceNoStart: String
    val listening: String

    // composer
    val send: String
    val stop: String
    val attachFile: String
    val attachImage: String
    val voiceInput: String
    val cameraCaptureNote: String
    val filesReady: String
    val attachNote: String
    val imageNote: String

    // model sheet
    val chooseModel: String
    val searchModels: String
    val modelsNote: String
    val modelLabel: String
    val tokensUsed: String
    val ctxLabel: String
    val modelChosen: String
    val noModelMatches: String

    // tools sheet
    val features: String
    val photos: String
    val photosDesc: String
    val camera: String
    val avatar: String
    val avatarDesc: String
    val createImages: String
    val createImagesDesc: String
    val video: String
    val videoDesc: String
    val upgrade: String
    val createMusic: String
    val createMusicDesc: String
    val canvas: String
    val canvasDesc: String
    val deepResearch: String
    val deepResearchDesc: String
    val guidedLearning: String
    val guidedLearningDesc: String
    val personalIntelligence: String
    val personalIntelligenceDesc: String
    val labs: String
    val compare: String

    // gems
    val gems: String
    val noGem: String
    val noGemDesc: String
    val gemName: String
    val gemEmoji: String
    val gemInstructions: String
    val createGem: String
    val gemCreated: String
    val gemSelected: String
    val gemOff: String
    val gemNameMissing: String
    val gemInstructionsMissing: String

    // settings
    val settings: String
    val responseStyle: String
    val responseStyleDesc: String
    val concise: String
    val balanced: String
    val detailed: String
    val thinkingLevel: String
    val thinkingLevelDesc: String
    val low: String
    val medium: String
    val high: String
    val searchGrounding: String
    val searchGroundingDesc: String
    val codeExecution: String
    val codeExecutionDesc: String
    val downloadChat: String
    val deleteAllChats: String
    val deleteAllChatsConfirm: String
    val cancel: String
    val confirmDelete: String
    val chatExported: String
    val nothingToExport: String
    val allChatsDeleted: String

    // canvas
    val canvasPanel: String
    val canvasCode: String
    val canvasPlaceholder: String
    val download: String
    val close: String
    val play: String
    val audioUnavailable: String
    val imageSaved: String
    val canvasSaved: String

    // indus ai backend
    val indusAi: String
    val indusOn: String
    val indusOff: String
    val indusApiNotConfigured: String
    val indusApiFailed: String
    val compareOn: String
    val compareOff: String
    val deepResearchOn: String
    val apiEndpoint: String
    val apiKey: String
    val avatarPrompt: String
    val defaultImagePrompt: String
}

object StringsEn : Strings {
    override val appTitle = "Nijatva AI"
    override val appSubtitle = "Prototype"
    override val newChat = "New chat"
    override val searchChats = "Search chats"
    override val recent = "Recent"
    override val language = "Language"
    override val english = "English"
    override val hindi = "हिंदी"
    override val theme = "Theme"
    override val light = "Light"
    override val dark = "Dark"
    override val placeholder = "Ask anything…"
    override val hint = "Nijatva AI can make mistakes. Check important information."
    override val greeting = "Namaste, %s"
    override val sub = "I'm Nijatva — your AI companion for studying, research and hard decisions. Pick a mode, or just type and I'll choose one for you."
    override val tryThese = "Try one of these"
    override val tags = listOf("On-device", "No account", "No ads")
    override val untitled = "New chat"
    override val empty = "No chats yet. Start a new one."
    override val deleted = "Chat deleted"

    override val auto = ModeLabel("Auto", "Nijatva picks the right mode for your question.", "Recommended")
    override val study = ModeLabel("Study", "Step-by-step explanations, examples and practice questions.", "Learn")
    override val research = ModeLabel("Deep Research", "Multi-source research with verification and citations.", "Investigate")
    override val thinking = ModeLabel("Thinking", "Long reasoning for complex, high-stakes questions.", "Reason")
    override val suggestions = listOf(
        "Explain photosynthesis like I have an exam tomorrow",
        "Should I buy a hybrid or an EV in India?",
        "Deep research: the state of India's semiconductor mission",
        "Solve: a train covers 240 km in 3 hours, then 180 km in 2 — find the average speed",
    )
    override val modeReasons = ModeReason("asked for sources", "decision question", "learning question")
    override val autoDetected = "Auto → %s"

    override val copy = "Copy"
    override val copied = "Copied to clipboard"
    override val regenerate = "Regenerate"
    override val share = "Share"
    override val shareFail = "Nothing to share yet"
    override val nothingToShare = "Nothing to share yet"
    override val reasoning = "Reasoning"
    override val shareTitle = "Nijatva AI answer"

    override val voiceUnsupported = "Voice input is not available on this device."
    override val voiceDenied = "Microphone access was blocked. Allow it in your device settings and try again."
    override val voiceNoStart = "Voice input is not responding on this device — you can type instead."
    override val listening = "Listening… tap the mic again to stop"

    override val send = "Send"
    override val stop = "Stop"
    override val attachFile = "Attach file"
    override val attachImage = "Attach image"
    override val voiceInput = "Voice input"
    override val cameraCaptureNote = "Choose a photo. Taking a photo inside the app is not wired up in this prototype."
    override val filesReady = "Attached"
    override val attachNote = "Attached file"
    override val imageNote = "Image"

    override val chooseModel = "Choose a model"
    override val searchModels = "Search models…"
    override val modelsNote = "Sample catalogue for the prototype — names, context windows and prices are from each provider's public docs (Dec 2026). Wire your API keys before shipping; check current limits with the provider."
    override val modelLabel = "Model"
    override val tokensUsed = "%s tokens"
    override val ctxLabel = "%s ctx"
    override val modelChosen = "Model: %s"
    override val noModelMatches = "No model matches \"%s\"."

    override val features = "Features"
    override val photos = "Photos"
    override val photosDesc = "Browse and add photos"
    override val camera = "Camera"
    override val avatar = "Avatar"
    override val avatarDesc = "Create a profile picture"
    override val createImages = "Create images"
    override val createImagesDesc = "Visualise and edit"
    override val video = "Video"
    override val videoDesc = "Generate with Veo"
    override val upgrade = "Upgrade"
    override val createMusic = "Create music"
    override val createMusicDesc = "Make audio tracks"
    override val canvas = "Canvas"
    override val canvasDesc = "Code, write or make slides"
    override val deepResearch = "Deep Research"
    override val deepResearchDesc = "Get detailed reports"
    override val guidedLearning = "Guided Learning"
    override val guidedLearningDesc = "Get step-by-step help"
    override val personalIntelligence = "Personal Intelligence"
    override val personalIntelligenceDesc = "Personalise chat if helpful"
    override val labs = "Labs"
    override val compare = "Compare"

    override val gems = "Gems"
    override val noGem = "No gem"
    override val noGemDesc = "Plain Nijatva, no extra instructions"
    override val gemName = "Gem name (e.g. Physics tutor)"
    override val gemEmoji = "Emoji (optional)"
    override val gemInstructions = "Instructions: how should it answer?"
    override val createGem = "Create gem"
    override val gemCreated = "Gem created: %s"
    override val gemSelected = "Gem: %s"
    override val gemOff = "Gem off"
    override val gemNameMissing = "Give the gem a name"
    override val gemInstructionsMissing = "Add instructions"

    override val settings = "Settings"
    override val responseStyle = "Response style"
    override val responseStyleDesc = "How long Nijatva writes"
    override val concise = "Concise"
    override val balanced = "Balanced"
    override val detailed = "Detailed"
    override val thinkingLevel = "Thinking level"
    override val thinkingLevelDesc = "Reasoning budget for thinking models"
    override val low = "Low"
    override val medium = "Med"
    override val high = "High"
    override val searchGrounding = "Search grounding"
    override val searchGroundingDesc = "Attach web sources to research answers"
    override val codeExecution = "Code execution"
    override val codeExecutionDesc = "Let the model run code and show output"
    override val downloadChat = "Download this chat (.md)"
    override val deleteAllChats = "Delete all chats"
    override val deleteAllChatsConfirm = "Delete every chat on this device? This cannot be undone."
    override val cancel = "Cancel"
    override val confirmDelete = "Delete"
    override val chatExported = "Chat exported"
    override val nothingToExport = "Nothing to export yet"
    override val allChatsDeleted = "All chats deleted"

    override val canvasPanel = "Canvas"
    override val canvasCode = "Code · %s"
    override val canvasPlaceholder = "Canvas\n\nWrite, paste or edit here. Changes stay in this panel until you copy or download them."
    override val download = "Download"
    override val close = "Close"
    override val play = "Play"
    override val audioUnavailable = "Audio is not available on this device."
    override val imageSaved = "Image saved"
    override val canvasSaved = "Canvas saved"

    override val indusAi = "Indus AI"
    override val indusOn = "Connected · answers from your Indus app"
    override val indusOff = "Not connected · running local demo"
    override val indusApiNotConfigured = "The Indus AI endpoint is not set, so the answer comes from the built-in demo."
    override val indusApiFailed = "The Indus AI request failed (%s). The answer comes from the built-in demo."
    override val compareOn = "Compare on — %s vs %s"
    override val compareOff = "Compare off"
    override val deepResearchOn = "Deep Research on — ask a question"
    override val apiEndpoint = "Indus AI API endpoint"
    override val apiKey = "API key"
    override val avatarPrompt = "Make me an avatar"
    override val defaultImagePrompt = "a green valley at sunrise, poster art"
}

object StringsHi : Strings {
    override val appTitle = "Nijatva AI"
    override val appSubtitle = "प्रोटोटाइप"
    override val newChat = "नई चैट"
    override val searchChats = "चैट खोजें"
    override val recent = "हाल की चैट"
    override val language = "भाषा"
    override val english = "English"
    override val hindi = "हिंदी"
    override val theme = "थीम"
    override val light = "लाइट"
    override val dark = "डार्क"
    override val placeholder = "कुछ भी पूछें…"
    override val hint = "Nijatva AI गलती कर सकता है। महत्वपूर्ण जानकारी जाँच लें।"
    override val greeting = "नमस्ते, %s"
    override val sub = "मैं Nijatva हूँ — पढ़ाई, शोध और मुश्किल फैसलों के लिए आपका AI साथी। कोई मोड चुनें, या सीधे लिखें — मैं खुद सही मोड चुन लूँगा।"
    override val tryThese = "इनमें से कुछ आज़माएँ"
    override val tags = listOf("डिवाइस पर", "कोई अकाउंट नहीं", "कोई विज्ञापन नहीं")
    override val untitled = "नई चैट"
    override val empty = "अभी कोई चैट नहीं। नई चैट शुरू करें।"
    override val deleted = "चैट हटा दी गई"

    override val auto = ModeLabel("स्वतः", "Nijatva आपके सवाल के लिए सही मोड चुनता है।", "सुझाया गया")
    override val study = ModeLabel("अध्ययन", "चरण-दर-चरण समझाना, उदाहरण और अभ्यास प्रश्न।", "सीखें")
    override val research = ModeLabel("गहन शोध", "कई स्रोतों से शोध, तथ्य-जाँच और संदर्भ।", "खोजें")
    override val thinking = ModeLabel("विचार", "जटिल सवालों के लिए गहरा तर्क और तुलना।", "सोचें")
    override val suggestions = listOf(
        "प्रकाश संश्लेषण समझाओ, कल परीक्षा है",
        "भारत में हाइब्रिड या EV — क्या लेना चाहिए?",
        "गहन शोध: भारत का सेमीकंडक्टर मिशन",
        "हल करो: ट्रेन 3 घंटे में 240 किमी, फिर 2 घंटे में 180 किमी — औसत चाल?",
    )
    override val modeReasons = ModeReason("स्रोत माँगे", "फैसले का सवाल", "सीखने का सवाल")
    override val autoDetected = "स्वतः → %s"

    override val copy = "कॉपी"
    override val copied = "कॉपी हो गया"
    override val regenerate = "फिर बनाएँ"
    override val share = "साझा करें"
    override val shareFail = "साझा करने के लिए कुछ नहीं"
    override val nothingToShare = "साझा करने के लिए कुछ नहीं"
    override val reasoning = "तर्क"
    override val shareTitle = "Nijatva AI का जवाब"

    override val voiceUnsupported = "इस डिवाइस पर वॉइस इनपुट उपलब्ध नहीं है।"
    override val voiceDenied = "माइक्रोफ़ोन की अनुमति नहीं मिली। डिवाइस सेटिंग में अनुमति दें और फिर कोशिश करें।"
    override val voiceNoStart = "इस डिवाइस पर वॉइस इनपुट काम नहीं कर रहा — आप टाइप कर सकते हैं।"
    override val listening = "सुन रहा हूँ… रोकने के लिए माइक दबाएँ"

    override val send = "भेजें"
    override val stop = "रोकें"
    override val attachFile = "फ़ाइल जोड़ें"
    override val attachImage = "तस्वीर जोड़ें"
    override val voiceInput = "वॉइस इनपुट"
    override val cameraCaptureNote = "फ़ोटो चुनें। इस प्रोटोटाइप में ऐप के अंदर फ़ोटो लेना जुड़ा नहीं है।"
    override val filesReady = "अटैच"
    override val attachNote = "अटैच फ़ाइल"
    override val imageNote = "तस्वीर"

    override val chooseModel = "मॉडल चुनें"
    override val searchModels = "मॉडल खोजें…"
    override val modelsNote = "प्रोटोटाइप के लिए नमूना सूची — नाम, कॉन्टेक्स्ट विंडो और कीमतें हर प्रोवाइडर के सार्वजनिक डॉक्यूमेंटेशन (दिसंबर 2026) के आधार पर दी गई हैं, जो किसी एक प्रोवाइडर के आधिकारिक डेटा नहीं हैं।"
    override val modelLabel = "मॉडल"
    override val tokensUsed = "%s टोकन"
    override val ctxLabel = "%s कॉन्टेक्स्ट"
    override val modelChosen = "मॉडल: %s"
    override val noModelMatches = "“%s” से कोई मॉडल मेल नहीं खाता।"

    override val features = "फ़ीचर"
    override val photos = "फ़ोटो"
    override val photosDesc = "फ़ोटो देखें और जोड़ें"
    override val camera = "कैमरा"
    override val avatar = "अवतार"
    override val avatarDesc = "एक प्रोफ़ाइल तस्वीर बनाएँ"
    override val createImages = "तस्वीरें बनाएँ"
    override val createImagesDesc = "बनाएँ और संपादित करें"
    override val video = "वीडियो"
    override val videoDesc = "Veo से बनाएँ"
    override val upgrade = "अपग्रेड"
    override val createMusic = "संगीत बनाएँ"
    override val createMusicDesc = "ऑडियो ट्रैक बनाएँ"
    override val canvas = "कैनवास"
    override val canvasDesc = "कोड, लेख या स्लाइड बनाएँ"
    override val deepResearch = "गहन शोध"
    override val deepResearchDesc = "विस्तृत रिपोर्ट पाएँ"
    override val guidedLearning = "निर्देशित शिक्षा"
    override val guidedLearningDesc = "चरण-दर-चरण मदद पाएँ"
    override val personalIntelligence = "व्यक्तिगत बुद्धि"
    override val personalIntelligenceDesc = "ज़रूरत पड़ने पर चैट को निजीकृत करें"
    override val labs = "लैब्स"
    override val compare = "तुलना"

    override val gems = "जेम्स"
    override val noGem = "कोई जेम नहीं"
    override val noGemDesc = "सादा Nijatva, बिना अतिरिक्त निर्देशों के"
    override val gemName = "जेम का नाम (जैसे Physics tutor)"
    override val gemEmoji = "इमोजी (वैकल्पिक)"
    override val gemInstructions = "निर्देश: जवाब कैसे देना चाहिए?"
    override val createGem = "जेम बनाएँ"
    override val gemCreated = "जेम बन गया: %s"
    override val gemSelected = "जेम: %s"
    override val gemOff = "जेम बंद"
    override val gemNameMissing = "जेम को नाम दें"
    override val gemInstructionsMissing = "निर्देश जोड़ें"

    override val settings = "सेटिंग्स"
    override val responseStyle = "जवाब की शैली"
    override val responseStyleDesc = "Nijatva कितना विस्तार से लिखता है"
    override val concise = "संक्षिप्त"
    override val balanced = "संतुलित"
    override val detailed = "विस्तृत"
    override val thinkingLevel = "सोच का स्तर"
    override val thinkingLevelDesc = "थिंकिंग मॉडल्स के लिए तर्क का बजट"
    override val low = "कम"
    override val medium = "मध्यम"
    override val high = "उच्च"
    override val searchGrounding = "सर्च ग्राउंडिंग"
    override val searchGroundingDesc = "रिसर्च जवाबों के साथ वेब स्रोत जोड़ें"
    override val codeExecution = "कोड निष्पादन"
    override val codeExecutionDesc = "मॉडल को कोड चलाने दें और आउटपुट दिखाएँ"
    override val downloadChat = "यह चैट डाउनलोड करें (.md)"
    override val deleteAllChats = "सभी चैट हटाएँ"
    override val deleteAllChatsConfirm = "इस डिवाइस की सभी चैट हटा दें? इसे वापस नहीं लाया जा सकता।"
    override val cancel = "रद्द करें"
    override val confirmDelete = "हटाएँ"
    override val chatExported = "चैट एक्सपोर्ट हो गई"
    override val nothingToExport = "एक्सपोर्ट करने के लिए अभी कुछ नहीं"
    override val allChatsDeleted = "सभी चैट हट गईं"

    override val canvasPanel = "कैनवास"
    override val canvasCode = "कोड · %s"
    override val canvasPlaceholder = "कैनवास\n\nयहाँ लिखें, पेस्ट करें या संपादित करें। जब तक आप इसे कॉपी या डाउनलोड नहीं करते, बदलाव इसी पैनल में रहेंगे।"
    override val download = "डाउनलोड"
    override val close = "बंद करें"
    override val play = "चलाएँ"
    override val audioUnavailable = "इस डिवाइस पर ऑडियो उपलब्ध नहीं है।"
    override val imageSaved = "तस्वीर सेव हो गई"
    override val canvasSaved = "कैनवास सेव हो गया"

    override val indusAi = "Indus AI"
    override val indusOn = "जुड़ा है · जवाब आपके Indus ऐप से"
    override val indusOff = "नहीं जुड़ा · लोकल डेमो चल रहा है"
    override val indusApiNotConfigured = "Indus AI का endpoint सेट नहीं है। जवाब बिल्ट-इन डेमो से मिला है।"
    override val indusApiFailed = "Indus AI रिक्वेस्ट कामयाब नहीं हुई (%s)। जवाब बिल्ट-इन डेमो से मिला है।"
    override val compareOn = "तुलना चालू — %s बनाम %s"
    override val compareOff = "तुलना बंद"
    override val deepResearchOn = "गहन शोध चालू — सवाल पूछें"
    override val apiEndpoint = "Indus AI API endpoint"
    override val apiKey = "API key"
    override val avatarPrompt = "मेरी एक अवतार बनाओ"
    override val defaultImagePrompt = "सूर्योदय की एक हरी घाटी, पोस्टर कला"
}

/** Language selector used by the app shell. */
fun stringsFor(language: Language): Strings = when (language) {
    Language.ENGLISH -> StringsEn
    Language.HINDI -> StringsHi
}
