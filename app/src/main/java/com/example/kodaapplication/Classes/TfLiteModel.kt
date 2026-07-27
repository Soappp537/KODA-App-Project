package com.example.kodaapplication.Classes

import android.content.Context
import android.net.Uri
import android.util.Log
import android.util.Patterns
import org.json.JSONObject
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.net.URLDecoder
import java.nio.channels.FileChannel
import java.util.Locale
import java.util.Locale.getDefault
import java.util.regex.Matcher
import java.util.regex.Pattern

class TfLiteModel {

    companion object{

        // Load the TensorFlow Lite model
        fun loadModel(context: Context, modelPath: String): Interpreter {
            val fileDescriptor = context.assets.openFd(modelPath)
            val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
            val fileChannel = inputStream.channel
            val startOffset = fileDescriptor.startOffset
            val declaredLength = fileDescriptor.declaredLength
            val mappedByteBuffer = fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
            fileDescriptor.close()
            return Interpreter(mappedByteBuffer)
        }

        // Function to read word_dict.json file and load word-index mappings
        fun loadWordIndexMap(context: Context, fileName: String): Map<String, Int> {
            val inputStream = context.assets.open(fileName)
            val jsonString = inputStream.bufferedReader().use { it.readText() }
            val jsonObject = JSONObject(jsonString)
            val wordIndexMap = mutableMapOf<String, Int>()
            for (key in jsonObject.keys()) {
                wordIndexMap[key] = jsonObject.getInt(key)
            }
            return wordIndexMap
        }

        fun cleanUrl(url: String, maxLength: Int, wordIndexMap: Map<String, Int>): IntArray {
            val tokens = tokenizeText(url, wordIndexMap)
            Log.d("Tokens:", tokens.joinToString(", "))

            val paddedSequence = padSequence(tokens, maxLength)
            Log.d("Padded sequence shape:", "(1, $maxLength)")
            Log.d("Padded sequence:", "[[${paddedSequence.joinToString(" ")}]]")

            return paddedSequence
        }

        fun preprocessText(text: String): String {
            Log.d("Preprocess", "Original text: $text")
            val result = if (Patterns.WEB_URL.matcher(text).matches()) {
                preprocessUrl(text)
            } else {
                // translateLeetToNormal runs BEFORE the letter-only regex below --
                // it needs to see the original digits/symbols (e.g. "sh1t") to
                // translate them; running it after they've already been
                // stripped down to "sht" would have nothing left to translate.
                var processedText = translateLeetToNormal(text)
                processedText = processedText.replace("[^a-zA-Z\\s]".toRegex(), "")

                val tokens: List<String> = processedText.split("\\s+".toRegex()).filter { it.isNotBlank() }
                val stopWords: Set<String> = setOf("a", "an", "the", "is", "are", "am", "be", "been", "being", "have", "has", "had", "do", "does", "did", "will", "would", "shall", "should", "can", "could", "may", "might", "must")
                val filteredTokens: List<String> = tokens.filter { !stopWords.contains(it) }

                filteredTokens.joinToString(" ")
            }
            Log.d("Preprocess", "Processed text: $result")
            return result
        }



        fun preprocessUrl(url: String): String {
            Log.d("Preprocess", "Original URL: $url")
            return try {
                val decodedUrl = URLDecoder.decode(url, "UTF-8")
                val uri = Uri.parse(decodedUrl)
                val queryString = uri.query ?: ""

                // Extract keywords from the query string
                // (?:^|&) requires "q=" to be at the very start of the query
                // string or right after "&" -- i.e. an actual parameter
                // boundary. Without this, the bare "q=([^&]*)" pattern also
                // matched inside Google's "oq=" parameter (the original,
                // pre-autocomplete query Google includes alongside "q="),
                // silently duplicating the extracted search text (e.g.
                // "jichael mordan jichael mordan" instead of "jichael mordan").
                val keywordPattern: Pattern = Pattern.compile("(?:^|&)q=([^&]*)")
                val keywordMatcher: Matcher = keywordPattern.matcher(queryString)
                val keywords = StringBuilder()
                while (keywordMatcher.find()) {
                    keywords.append(keywordMatcher.group(1)).append(" ")
                }
                // Same reasoning as preprocessText: translate leetspeak in the raw
                // query BEFORE it gets stripped down to letters-only below, since
                // that's where a kid's actual typed search term lives and is the
                // most likely place leetspeak evasion would show up.
                val translatedKeywords = translateLeetToNormal(keywords.toString())

                // Extract meaningful parts from the URL path
                val domain = uri.host ?: ""
                val path = uri.path ?: ""
                val processedDomain =
                    domain.replace("[^a-zA-Z\\s]".toRegex(), " ").lowercase(getDefault())
                val processedPath =
                    path.replace("[^a-zA-Z\\s]".toRegex(), " ").lowercase(getDefault())

                // Combine keywords, domain, and processed path for final result
                val combined =
                    (translatedKeywords + " " + processedDomain + " " + processedPath).lowercase(
                        getDefault()
                    )
                val processedText = combined.replace("[^a-zA-Z\\s]".toRegex(), "")

                val tokens: List<String> = processedText.split("\\s+".toRegex()).filter { it.isNotBlank() }
                val stopWords: Set<String> = setOf("www", "com", "org", "net", "http", "https", "fandom", "search", "google")
                val filteredTokens: List<String> = tokens.filter { !stopWords.contains(it) }

                val result = filteredTokens.joinToString(" ")
                Log.d("Preprocess", "Processed URL text: $result")
                result
            } catch (e: Exception) {
                Log.e("preprocessUrl", "Error preprocessing URL: $url", e)
                ""
            }
        }



        fun tokenizeText(text: String, wordIndexMap: Map<String, Int>): List<Int> {
            val tokens: List<String> = text.split("\\s+".toRegex())
            return tokens.map { wordIndexMap[it] ?: 0 }
        }

        fun padSequence(tokens: List<Int>, maxLength: Int): IntArray {
            val paddedSequence: IntArray = IntArray(maxLength) { 0 }
            val startIdx = maxLength - tokens.size.coerceAtMost(maxLength)
            tokens.take(maxLength).forEachIndexed { index, token ->
                paddedSequence[startIdx + index] = token
            }
            return paddedSequence
        }

        fun translateLeetToNormal(leetText: String): String {
            val leetToNormalMap = mapOf(
                'a' to listOf("4", "@", "/-\\", "^", "Д", "α", "Ã", "ã", "Å", "å", "Ā", "ā", "À", "à", "Á", "á", "Â", "â", "Ä", "ä"),
                'b' to listOf("|3", "ß", "!3", "(3", "/3", ")3", "ẞ", "ദ", "♭", "ḃ", "ḅ", "ḇ", "Ḇ", "Ḅ", "൫", "ⓑ"),
                'c' to listOf("¢", "<", "(", "©", "[", "Ç", "ℂ", "℃", "₡", "∁"),
                'd' to listOf("|)", "[)", "I>", "?", "T)", "I7", "cl", "|}", "|]", "ḋ", "ḍ", "ḏ", "ḑ", "ḓ", "d", "Ḓ", "Ḋ", "Ḍ", "Ḏ", "Ḑ"),
                'e' to listOf("3", "£", "€", "[-", "ë", "£", "Ē", "ē", "Ė", "ė", "Ę", "ę", "Ě", "ě"),
                'f' to listOf("ƒ", "|=", "ph", "|#", "ʃ", "Ⅎ", "ſ"),
                'g' to listOf("6", "&", "(_+", "₲", "ǥ", "ĝ", "ğ", "ġ", "ģ", "Ḡ"),
                'h' to listOf("|-|", "#", "[-]", "<~>", "(-)", "):-:", ")-(", "}{", "ɦ", "ḧ", "ḩ", "ḥ", "Ḥ", "Ḫ"),
                'i' to listOf("1", "!", "|", "][", "]", "!", "ȋ", "ḭ", "ǐ", "ī", "į", "ḯ", "Ḭ"),
                'j' to listOf("._|", "|", "._]", "_]", ")", "ʝ", "ĵ", "ǰ", "ɉ"),
                'k' to listOf("|<", "|{", "ɮ", "ḳ", "ḵ", "ⓚ", "Κ", "к"),
                'l' to listOf("|_", "|", "|'", "1", "ℓ", "ḻ", "ḷ", "ḹ", "Ḽ", "Ḷ", "Ḹ"),
                'm' to listOf("/\\/\\", "|\\/|", "^^", "em", "AA", "[]\\/][", "ḿ", "ṁ", "ṃ", "ⓜ"),
                'n' to listOf("|\\|", "/\\/", "/V", "₪", "ท", "И", "и", "ṉ", "ṅ", "ṇ", "Ṇ", "Ṉ", "Ṋ"),
                'o' to listOf("0", "()", "[]", "{}", "<>", "Ø", "ō", "ő", "ơ", "ø", "ɵ", "Φ"),
                'p' to listOf("|*", "|o", "|º", "|^(o)", "|>", "9", "þ", "ρ", "ṕ", "ṗ", "Ṕ", "Ṗ"),
                'q' to listOf("(_,)", "9", "Ø", "Q", "ℚ", "ɋ", "Ɋ"),
                'r' to listOf("|2", "|?", "/2", "|^", "lz", "®", "ŕ", "ř", "ṙ", "ṛ", "ṟ", "ⓡ"),
                's' to listOf("5", "$", "§", "ŝ", "ṡ", "š", "ş", "ṥ", "ṣ", "ṩ", "Ṣ", "Ṩ"),
                't' to listOf("7", "+", "-|-", "1", "†", "ŧ", "ƭ", "ț", "ṱ", "Ṫ", "Ṭ", "Ṱ"),
                'u' to listOf("|_|", "(_)", "Y", "µ", "บ", "Ц", "ย", "ṳ", "ṷ", "ṵ", "Ṷ", "Ṻ", "Ữ"),
                'v' to listOf("\\/", "|/", "\\|", "Ɣ", "ṽ", "ṿ", "ⅴ", "Ⅴ"),
                'w' to listOf("\\/\\/", "|/\\|", "\\\\'", "'//", "VV", "\\V", "\\_|_/", "\\_:_/", "ш", "щ", "ẃ", "ẁ", "ẅ", "ẇ", "ẉ", "ẘ"),
                'x' to listOf("><", "Ж", "×", "ẋ", "ẍ", "Ẍ"),
                'y' to listOf("`/", "¥", "Ɏ", "ý", "ÿ", "ỳ", "ŷ", "ẏ", "ỵ", "ẙ", "Ỷ", "Ỹ"),
                'z' to listOf("2", "7_", ">_", "≥", "ʒ", "ź", "ž", "ż", "ẑ", "ẓ", "Ẕ", "Ẓ")
            )

            // BUG FIX: the previous version of this loop checked whether each
            // character (lowercased) was itself a KEY in leetToNormalMap --
            // which is just asking "is this already a plain a-z letter?" and
            // is unrelated to whether it's a leet substitute FOR one. That
            // meant leetspeak like "pr0n" or "a55" passed through completely
            // untouched, silently bypassing both the keyword blocklist and
            // the model. This builds a proper reverse lookup (leet variant ->
            // normal letter) and scans the text for the longest matching
            // variant at each position, so multi-character substitutes like
            // "|-|" or "ph" are handled correctly, not just single symbols.
            val reverseMap = mutableListOf<Pair<String, Char>>()
            for ((normalChar, leetVariants) in leetToNormalMap) {
                for (variant in leetVariants) {
                    reverseMap.add(variant to normalChar)
                }
            }
            // Longest substitutes first, so e.g. "|-|" (h) is tried before
            // a shorter substring of it could be misread as something else.
            reverseMap.sortByDescending { it.first.length }

            val translatedText = StringBuilder()
            var i = 0
            while (i < leetText.length) {
                var matched = false
                for ((leetVariant, normalChar) in reverseMap) {
                    if (leetVariant.isNotEmpty() &&
                        leetText.regionMatches(i, leetVariant, 0, leetVariant.length, ignoreCase = true)
                    ) {
                        translatedText.append(normalChar)
                        i += leetVariant.length
                        matched = true
                        break
                    }
                }
                if (!matched) {
                    translatedText.append(leetText[i].lowercaseChar())
                    i++
                }
            }
            return translatedText.toString()
        }

        fun normalizeText(text: String): String {
            return text.lowercase(getDefault()).replace("[^a-z0-9\\s]".toRegex(), "")
        }

        fun modelInference(
            preprocessedUrl: String,
            interpreter: Interpreter,
            wordIndexMap: Map<String, Int>,
            maxLength: Int,
            paddedSequence: IntArray
        ): Int {
            // Perform inference using the TensorFlow Lite model
            val inputShape = interpreter.getInputTensor(0).shape()
            val floatArray = FloatArray(paddedSequence.size) { paddedSequence[it].toFloat() }
            val inputData = Array(1) { floatArray }
            val outputData = Array(1) { FloatArray(interpreter.getOutputTensor(0).shape()[1]) }
            interpreter.run(inputData, outputData)

            // Interpret the model's output
            val output = outputData[0]
            val predictedLabelIndex = output.indexOfMaxOrNull()
            val predictedLabel = if (predictedLabelIndex == 1) 1 else 0

            return predictedLabel
        }
        fun FloatArray.indexOfMaxOrNull(): Int {
            var maxIndex = -1
            var maxValue = Float.MIN_VALUE
            for (i in indices) {
                if (this[i] > maxValue) {
                    maxValue = this[i]
                    maxIndex = i
                }
            }
            return maxIndex
        }

        /* fun containsBlockedKeywords(url: String): Boolean {
             return blockedKeywords.any { keyword -> url.contains(keyword, ignoreCase = true) }
         }*/
    }

}
