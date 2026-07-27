package com.example.kodaapplication.Activities

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.kodaapplication.Classes.TfLiteModel
import com.example.kodaapplication.Classes.TfLiteModel.Companion.loadModel
import com.example.kodaapplication.Classes.TfLiteModel.Companion.loadWordIndexMap
import com.example.kodaapplication.Classes.TfLiteModel.Companion.normalizeText
import com.example.kodaapplication.Classes.TfLiteModel.Companion.preprocessText
import com.example.kodaapplication.R
import com.example.kodaapplication.Services.ChildMainService
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.launch
import org.tensorflow.lite.Interpreter

// Maximum length for padding the tokenized sequence fed to the LSTM model.
private const val MAX_SEQUENCE_LENGTH = 112 //base sa model

// TODO: if this needs to be parent-editable later, mirror the same
private val EXPLICIT_SINGLE_WORD_BLOCKLIST = setOf(
    // English -- combines the original hand-picked set with the public,
    // MIT-style "LDNOOBW" (List of Dirty, Naughty, Obscene, and Otherwise
    // Bad Words) list, a widely-used, actively-cited reference for content
    // filtering (https://github.com/LDNOOBW/List-of-Dirty-Naughty-Obscene-and-Otherwise-Bad-Words),
    // filtered down to single-word entries since this list is matched
    // per-word (multi-word phrases from that list are used in the training
    // dataset instead, where phrase-level matching makes sense).
    "2g1c", "abuse", "acrotomophilia", "anal", "anilingus", "anus", "apeshit", "arsehole", "ass",
    "asshole", "assmunch", "autoerotic", "babeland", "bangbros", "bangbus", "bareback",
    "barenaked", "bastard", "bastardo", "bastinado", "bbw", "bdsm", "beaner", "beaners",
    "beastiality", "bestiality", "bimbos", "birdlock", "bitch", "bitches", "blowjob", "blumpkin",
    "bollocks", "bondage", "boner", "boob", "boobs", "bukkake", "bulldyke", "bullshit", "bunghole",
    "busty", "butt", "buttcheeks", "butthole", "camgirl", "camslut", "camwhore", "carpetmuncher",
    "cialis", "circlejerk", "clit", "clitoris", "clusterfuck", "cocaine", "cock", "cocks", "coon",
    "coons", "coprolagnia", "coprophilia", "cornhole", "creampie", "cum", "cumming", "cumshot",
    "cumshots", "cunnilingus", "cunt", "darkie", "daterape", "deepthroat", "dendrophilia", "dick",
    "dildo", "dingleberries", "dingleberry", "doggiestyle", "doggystyle", "dolcett", "domination",
    "dominatrix", "dommes", "drug", "drugs", "dvda", "ecchi", "ejaculation", "erotic", "erotism",
    "escort", "eunuch", "fag", "faggot", "fecal", "felch", "fellatio", "feltch", "femdom",
    "figging", "fingerbang", "fingering", "fisting", "footjob", "frotting", "fuck", "fucked",
    "fucker", "fuckin", "fucking", "fucktards", "fudgepacker", "futanari", "g-spot", "gangbang",
    "genitals", "goatcx", "goatse", "gokkun", "goodpoop", "goregasm", "grope", "gun", "guro",
    "handjob", "hardcore", "hentai", "heroin", "hoe", "hoes", "homoerotic", "honkey", "hooker",
    "horny", "humping", "incest", "intercourse", "jailbait", "jigaboo", "jiggaboo", "jiggerboo",
    "jizz", "juggs", "kike", "kill", "kinbaku", "kinkster", "kinky", "knobbing", "livesex",
    "lolita", "lovemaking", "marijuana", "masturbate", "masturbating", "masturbation", "meth",
    "milf", "molest", "mong", "motherfucker", "muffdiving", "naked", "nambla", "nawashi", "negro",
    "neonazi", "nigga", "nigger", "nimphomania", "nipple", "nipples", "nsfw", "nude", "nudes",
    "nudity", "nutten", "nympho", "nymphomania", "octopussy", "omorashi", "orgasm", "orgy",
    "paedophile", "paki", "panties", "panty", "pedobear", "pedophile", "pegging", "penis", "pikey",
    "pissing", "pisspig", "playboy", "ponyplay", "poof", "poon", "poontang", "poopchute", "porn",
    "porno", "pornography", "pthc", "pubes", "punany", "pussy", "queaf", "queef", "quim",
    "raghead", "rape", "raping", "rapist", "rectum", "retard", "retarded", "rimjob", "rimming",
    "sadism", "santorum", "scat", "schlong", "scissoring", "semen", "sex", "sexcam", "sexo",
    "sexual", "sexuality", "sexually", "sexy", "shemale", "shibari", "shit", "shitblimp", "shitty",
    "shota", "shrimping", "skeet", "slanteye", "slut", "smut", "snatch", "snowballing", "sodomize",
    "sodomy", "spastic", "spic", "splooge", "spooge", "spunk", "strapon", "strappado", "suck",
    "sucks", "suicide", "swastika", "swinger", "threesome", "throating", "thumbzilla", "tit",
    "tits", "titties", "titty", "topless", "tosser", "towelhead", "tranny", "tribadism", "tubgirl",
    "tushy", "twat", "twink", "twinkie", "undressing", "upskirt", "urophilia", "vagina", "viagra",
    "vibrator", "vorarephilia", "voyeur", "voyeurweb", "voyuer", "vulva", "wank", "weed",
    "wetback", "whore", "worldsex", "xx", "xxx", "yaoi", "yiffy", "zoophilia",

    // Tagalog/Taglish -- profanity and sexual terms for the app's actual
    // Filipino user base (see the Taglish additions to the training
    // dataset for the corresponding benign-side coverage).
    "bobo", "burat", "buwisit", "chupa", "gaga", "gagi", "gago", "gunggong", "hayop",
    "hinayupak", "jakol", "kadyot", "kantot", "kingina", "kupal", "leche", "leteng", "libog",
    "malibog", "pakshet", "pakyu", "puke", "punyeta", "puta", "putangina", "putragis", "puñeta",
    "tanga", "tangina", "tarantado", "titi", "ulol", "yawa",

    // Adult site names -- so searching for the name itself gets caught, not
    // just navigating to the site (which is separately blocked via
    // KNOWN_EXPLICIT_DOMAINS in isSiteBlocked below).
    "pornhub", "xhamster", "xnxx", "xvideos", "redtube", "youporn", "spankbang",
    "tube8", "beeg", "youjizz", "motherless", "chaturbate", "livejasmin",
    "brazzers", "efukt", "hentaihaven", "literotica", "hclips", "drtuber",
    "txxx", "porntrex", "eporner", "camsoda", "stripchat", "myfreecams", "cam4",
    "onlyfans", "rule34", "sulasoktv", "sulasok", "pekpek", "tite", "kantutan",
    "tsupa", "pinayflix",

    // Common compound/concatenated profanity -- exact-word matching means
    // "shitface" won't match a standalone "shit" entry, so common compounds
    // are added directly here rather than switching to substring matching
    // (which would cause real false positives -- e.g. "classic", "brass",
    // "glass", "assist", and "embarrass" all contain "ass" as a substring;
    // this is a well-known problem in content filtering sometimes called
    // the "Scunthorpe problem"). Compounds not covered by this list can be
    // added the same way going forward.
    "shitface", "assface", "fuckface", "dumbass", "jackass", "badass",
    "dumbfuck", "shitfaced"
)

private fun queryWords(preprocessedQuery: String): List<String> {
    return preprocessedQuery.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
}

// Checked against EVERY word in the query, regardless of query length --
// a deliberately cheap, deterministic safety net that runs alongside the
// model rather than only instead of it.
private fun containsExplicitWord(preprocessedQuery: String): Boolean {
    return queryWords(preprocessedQuery).any { EXPLICIT_SINGLE_WORD_BLOCKLIST.contains(it.lowercase()) }
}

// Counts how many words in the query actually resolve to a real (non-zero)
// showed isn't a reliable stand-in for how much real signal the model
// actually receives.
private fun effectiveTokenCount(preprocessedQuery: String, wordIndexMap: Map<String, Int>): Int {
    return queryWords(preprocessedQuery).count { (wordIndexMap[it.lowercase()] ?: 0) != 0 }
}

@Suppress("UNREACHABLE_CODE")
class Childscreen : AppCompatActivity() {

    private lateinit var firebaseFirestore: FirebaseFirestore
    private lateinit var webView: WebView
    private var isServiceRunning = false
    private lateinit var sharedPreferences: SharedPreferences

    private lateinit var wordIndexMap: Map<String, Int>
    private lateinit var interpreter: Interpreter

    @Volatile private var blockedWordsCache: List<String> = emptyList()
    private var blockedKeywordsListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_child_homescreen)

        // Save the childId to SharedPreferences before starting the services
        val sharedPreferences = getSharedPreferences("ChildIdPrefs", Context.MODE_PRIVATE)
        val childId = sharedPreferences.getString("childId", null)
        Log.e("fromGetChildApps", "ID $childId")


        val childId2 = sharedPreferences.getString("childId", "") ?: ""
        Log.d("CHILD ID", childId2)

        //ServicesInitializer = eto na yun pero di ko muna binura ung file baka may need pa dun
        if (!isServiceRunning) { // Run the services
            val serviceIntent = Intent(this, ChildMainService::class.java)
            serviceIntent.action = ChildMainService.CounterAction.START.name
            intent.putExtra("childId", childId) // Pass childId to ChildMainService
            startService(serviceIntent)
            isServiceRunning = true // Set the flag to indicate that the service is running
        }

        firebaseFirestore = FirebaseFirestore.getInstance()
        registerBlockedKeywordsListener()
        // Load the TensorFlow Lite model
        interpreter = loadModel(this, "New_LSTM_Model.tflite")

        // Load word-index mappings frFom word_dict.json
        wordIndexMap = loadWordIndexMap(this, "tokenized_word_dict.json") //dictionary ng words with tokens ex. fuck : 4;

        webView = findViewById(R.id.theWebView)
        val webSettings: WebSettings = webView.settings
        webSettings.javaScriptEnabled = true // Enable JavaScript
        /*webView.loadUrl("https://www.google.com/search?q=&safe=strict")*/
        webView.loadUrl("https://www.google.com")
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: ""
                processUrl(url, view)
                return true
            }
        }
    }

    fun processUrl(url: String, view: WebView?) {
        // lifecycleScope ties this coroutine to the Activity's lifecycle, so it's
        // automatically cancelled on destroy instead of leaking/crashing if it
        // tries to touch the UI after the Activity is gone.
        lifecycleScope.launch {
            try {
                val preprocessedUrl = preprocessText(url) // preprocess the URL
                Log.d("FILTERING LOGIC", "SUCCESSFUL RUN")
                Log.d("text:", url)
                Log.d("preprocessed text:", preprocessedUrl)
                val finalText = preprocessedUrl

                val explicitWordMatch = containsExplicitWord(finalText)
                val modelFlaggedIt: Boolean
                if (effectiveTokenCount(finalText, wordIndexMap) <= 1) {
                    modelFlaggedIt = false // decision rests on explicitWordMatch / parent list below
                    Log.d("LowSignalPath", "'$finalText' has <=1 recognized token -- model not consulted")
                } else {
                    val normalText = normalizeText(finalText)
                    Log.d("Final text:", finalText)
                    Log.d("Normalized:", normalText)

                    val paddedSequence = TfLiteModel.cleanUrl(finalText, MAX_SEQUENCE_LENGTH, wordIndexMap)
                    val predictedLabel = TfLiteModel.modelInference(
                        finalText,
                        interpreter,
                        wordIndexMap,
                        MAX_SEQUENCE_LENGTH,
                        paddedSequence
                    )
                    Log.d("Predicted Label:", predictedLabel.toString())
                    modelFlaggedIt = predictedLabel == 1
                }

                val isBlocked = containsBlockedKeywords(finalText)
                Log.d(
                    "BlockDecision",
                    "query='$finalText' modelFlaggedIt=$modelFlaggedIt explicitWordMatch=$explicitWordMatch isBlocked(parentList)=$isBlocked"
                )
                if (modelFlaggedIt || explicitWordMatch || isBlocked) {
                    startActivity(Intent(this@Childscreen, BlockedActivity::class.java))
                } else {
                    if (url.startsWith("https://www.google.com/")) {
                        view?.loadUrl(url)
                    } else {
                        isSiteBlocked(url) { isBlocked ->
                            if (!isBlocked) {
                                view?.clearCache(true)
                                view?.settings?.cacheMode = WebSettings.LOAD_NO_CACHE
                                view?.settings?.domStorageEnabled = false
                                view?.clearHistory()
                                view?.loadUrl(url)
                            } else {
                                Toast.makeText(
                                    this@Childscreen,
                                    "This site is blocked by KODA App",
                                    Toast.LENGTH_SHORT
                                ).show()
                                startActivity(Intent(this@Childscreen, BlockedActivity::class.java))
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("processUrl", "Error processing URL: $url", e)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Reset the flag when the activity is resumed
        isServiceRunning = false
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::interpreter.isInitialized) {
            interpreter.close()
        }
        blockedKeywordsListener?.remove()
    }


    fun updateBlockedStatus(site: String, isBlocked: Boolean) {
        val url = Uri.parse(site)
        val domain = url.host?: return
        val documentReference = firebaseFirestore.collection("blocked_Sites").document(domain)
        documentReference.set(mapOf("blocked" to isBlocked))
    }

    // para di lng mag exit
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Check if the WebView can go back in its history
        if (webView.canGoBack()) {
            // If so, go back in the WebView's history
            webView.goBack()
        } else {
            // If not, perform the default back button action (exit the activity)
            super.onBackPressed()
        }
    }
    private val KNOWN_EXPLICIT_DOMAINS = setOf(
        "pornhub.com", "xhamster.com", "xnxx.com", "xvideos.com", "redtube.com",
        "youporn.com", "spankbang.com", "tube8.com", "beeg.com", "youjizz.com",
        "motherless.com", "chaturbate.com", "livejasmin.com", "bangbros.com",
        "brazzers.com", "efukt.com", "hentaihaven.xxx", "literotica.com",
        "hclips.com", "drtuber.com", "txxx.com", "porntrex.com", "eporner.com",
        "camsoda.com", "stripchat.com", "myfreecams.com", "cam4.com",
        "onlyfans.com", "thumbzilla.com", "rule34.xxx", "e621.net"
    )

    fun isSiteBlocked(url: String, callback: (Boolean) -> Unit) {
        val site = Uri.parse(url).host
        if (site == null) {
            callback(false)
            return
        }
        val normalizedHost = site.removePrefix("www.").lowercase()
        if (KNOWN_EXPLICIT_DOMAINS.contains(normalizedHost)) {
            callback(true)
            return
        }
        firebaseFirestore.collection("blocked_Sites").document(site).get()
            .addOnSuccessListener { document ->
                callback(document.getBoolean("blocked") ?: false)
            }
    }
    private fun registerBlockedKeywordsListener() {
        blockedKeywordsListener = firebaseFirestore.collection("blocked_Keywords")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("BlockedKeywords", "Error listening for blocked keyword updates", error)
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener

                val words = mutableListOf<String>()
                for (document in snapshot.documents) {
                    val isBlockedInDoc = document.getBoolean("blocked") ?: false
                    if (!isBlockedInDoc) continue
                    val docWords = document["words"] as? List<*> ?: continue
                    docWords
                        .filterIsInstance<String>()
                        .filter { it.isNotBlank() }
                        .forEach { words.add(it) }
                }
                blockedWordsCache = words
                Log.d("BlockedKeywords", "Cache updated: ${words.size} word(s)")
            }
    }

    private fun containsBlockedKeywords(url: String): Boolean {
        return blockedWordsCache.any { word -> word.isNotBlank() && url.contains(word, ignoreCase = true) }
    }
}
