package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.OfflineData
import com.example.data.QuizQuestion
import com.example.data.StudyUnit
import com.example.data.database.AppDatabase
import com.example.data.database.BookmarkEntity
import com.example.data.database.BookmarkRepository
import com.example.network.Content
import com.example.network.GenerateContentRequest
import com.example.network.GeminiApiClient
import com.example.network.Part
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.squareup.moshi.JsonAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val id: String = java.util.UUID.randomUUID().toString()
)

sealed interface Screen {
    object ResourceHub : Screen
    object AiTutor : Screen
    object Quiz : Screen
    object Bookmarks : Screen
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = BookmarkRepository(db.bookmarkDao())

    // --- Screen Settings ---
    private val _currentScreen = MutableStateFlow<Screen>(Screen.ResourceHub)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
    }

    // --- Bookmarks Flow ---
    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.allBookmarks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun toggleBookmark(entity: BookmarkEntity) {
        viewModelScope.launch {
            val exists = repository.removeBookmarkByTitleAndContent(entity.title, entity.content)
            if (!exists) {
                repository.addBookmark(entity)
            }
        }
    }

    fun deleteBookmark(id: Int) {
        viewModelScope.launch {
            repository.removeBookmarkById(id)
        }
    }

    fun isBookmarked(title: String, content: String): StateFlow<Boolean> {
        val result = MutableStateFlow(false)
        viewModelScope.launch {
            repository.isBookmarked(title, content).collect {
                result.value = it
            }
        }
        return result.asStateFlow()
    }

    // --- Resource Hub Flows ---
    private val _selectedClass = MutableStateFlow("৬ষ্ঠ শ্রেণী")
    val selectedClass: StateFlow<String> = _selectedClass.asStateFlow()

    private val _selectedSubject = MutableStateFlow("গণিত") // "গণিত" or "বিজ্ঞান"
    val selectedSubject: StateFlow<String> = _selectedSubject.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val filteredStudyUnits: StateFlow<List<StudyUnit>> = combine(
        _selectedClass, _selectedSubject, _searchQuery
    ) { cls, subj, query ->
        OfflineData.studyUnits.filter { unit ->
            unit.classLevel == cls &&
            unit.subject == subj &&
            (query.isEmpty() || 
             unit.chapter.contains(query, ignoreCase = true) ||
             unit.title.contains(query, ignoreCase = true) ||
             unit.details.contains(query, ignoreCase = true))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectClass(cls: String) {
        _selectedClass.value = cls
    }

    fun selectSubject(subj: String) {
        _selectedSubject.value = subj
    }

    fun changeSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // --- AI Tutor flows ---
    private val _chatHistory = MutableStateFlow<List<ChatMessage>>(listOf(
        ChatMessage("স্বাগতম শিক্ষার্থী! আমি তোমার বিজ্ঞান ও গণিত সহায়িকা এআই শিক্ষক। ষষ্ঠ থেকে দশম শ্রেণীর যেকোনো কঠিন প্রশ্ন, গাণিতিক সমাধান বা বিজ্ঞানের সূত্র নিচে বাংলায় লিখে দাও, আমি তা বুঝিয়ে দেবো।\n\nউপরে কিছু রেডিমেড প্রশ্ন কার্ড থেকে যেকোনো একটি পরীক্ষা করে দেখতে পারো!", false)
    ))
    val chatHistory: StateFlow<List<ChatMessage>> = _chatHistory.asStateFlow()

    private val _isTutorLoading = MutableStateFlow(false)
    val isTutorLoading: StateFlow<Boolean> = _isTutorLoading.asStateFlow()

    private val _tutorError = MutableStateFlow<String?>(null)
    val tutorError: StateFlow<String?> = _tutorError.asStateFlow()

    fun clearChat() {
        _chatHistory.value = listOf(
            ChatMessage("আমি তোমার এআই শিক্ষক। গাণিতিক সমস্যা বা বিজ্ঞানের সূত্র নিয়ে যেকোনো প্রশ্ন করতে পারো! 😊", false)
        )
        _tutorError.value = null
    }

    fun askTutor(question: String) {
        if (question.isBlank() || _isTutorLoading.value) return

        // Append user response
        val updatedList = _chatHistory.value.toMutableList()
        updatedList.add(ChatMessage(question, true))
        _chatHistory.value = updatedList
        _isTutorLoading.value = true
        _tutorError.value = null

        viewModelScope.launch {
            try {
                val apiKey = BuildConfig.GEMINI_API_KEY
                
                // Construct historic context
                val contentsList = mutableListOf<com.example.network.Content>()
                
                // Add the preceding conversations (limit history to last 6 messages to keep latency low)
                val conversationToInclude = _chatHistory.value.takeLast(8)
                conversationToInclude.forEach { msg ->
                    contentsList.add(Content(parts = listOf(Part(text = msg.text))))
                }

                val systemInstructionText = """
                    তুমি ষষ্ঠ থেকে দশম শ্রেণীর শিক্ষার্থীদের জন্য একজন খুবই দক্ষ, হাসিখুশি ও বন্ধুবৎসল গণিত ও বিজ্ঞান গৃহশিক্ষক (AI Tutor)।
                    শিক্ষার্থীদের বাংলাদেশ জাতীয় পাঠ্যক্রম ও শিক্ষাক্রম বোর্ড (NCTB) অনুযায়ী ষষ্ঠ থেকে দশম শ্রেণীর গণিত ও বিজ্ঞানের যেকোনো সূত্র, সমীকরণ, ও গাণিতিক বিষয় অত্যন্ত সহজ বাংলায় বুঝিয়ে দেবে।
                    
                    ১. গণিত সমাধানের জন্য প্রতিটি লাইন ধাপে ধাপে সংখ্যা ও যুক্তি দিয়ে বুঝিয়ে দাও যাতে যেকোনো সাধারণ শিক্ষার্থী সহজেই তা বুধগম্য করতে পারে।
                    ২. বিজ্ঞানের কঠিন বিষয়ের জন্য বাস্তব উদাহরণ বা দৈনন্দিন জীবনের ঘটনা দিয়ে ব্যাখ্যা করো যেমন - সালোকসংশ্লেষণ, অভিকর্ষজ ত্বরণ, পদার্থের দশা পরিবর্তন ইত্যাদি।
                    ৩. ভাষা রাখবে মিষ্টি, অনুপ্রেরণামূলক ও স্পষ্ট বাংলা। অপ্রাসঙ্গিক বা অনুপযুক্ত কথায় জড়াবে না।
                    ৪. গুরুত্বপূর্ণ সমীকরণ এবং ফলাফলসমূহ বোল্ড (Bold) ও হাইলাইট করে সাজাও।
                """.trimIndent()

                val request = GenerateContentRequest(
                    contents = contentsList,
                    systemInstruction = Content(parts = listOf(Part(text = systemInstructionText)))
                )

                val response = withContext(Dispatchers.IO) {
                    GeminiApiClient.service.generateContent(apiKey, request)
                }

                val replyText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    ?: "দুঃখিত, কোনো উত্তর পাওয়া যায়নি। দয়া করে আবার চেষ্টা করো।"

                val listAfterReply = _chatHistory.value.toMutableList()
                listAfterReply.add(ChatMessage(replyText, false))
                _chatHistory.value = listAfterReply

            } catch (e: Exception) {
                val errMsg = "Error: ${e.message}"
                _tutorError.value = "সার্ভার সংযোগে ব্যর্থতা: অনুগ্রহ করে আপনার ইন্টারনেট সংযোগ চেক করুন বা সঠিক API Key দিন।"
                
                val listAfterError = _chatHistory.value.toMutableList()
                listAfterError.add(ChatMessage("দুঃখিত, গুগল এআই সার্ভারের সাথে সংযোগ করা যায়নি। আপনি কি নিশ্চিত যে আপনার ডিভাইসে ইন্টারনেট চালু আছে এবং এআই চাবি সঠিক?", false))
                _chatHistory.value = listAfterError
            } finally {
                _isTutorLoading.value = false
            }
        }
    }

    // --- MCQ Practice and Adaptive AI Quiz Solver ---
    private val _currentQuizIndex = MutableStateFlow(0)
    val currentQuizIndex: StateFlow<Int> = _currentQuizIndex.asStateFlow()

    private val _selectedOptionIndex = MutableStateFlow<Int?>(null)
    val selectedOptionIndex: StateFlow<Int?> = _selectedOptionIndex.asStateFlow()

    private val _isOptionSubmitted = MutableStateFlow(false)
    val isOptionSubmitted: StateFlow<Boolean> = _isOptionSubmitted.asStateFlow()

    private val _score = MutableStateFlow(0)
    val score: StateFlow<Int> = _score.asStateFlow()

    // Base active list of question
    private val _activeQuestions = MutableStateFlow<List<QuizQuestion>>(emptyList())
    val activeQuestions: StateFlow<List<QuizQuestion>> = _activeQuestions.asStateFlow()

    // AI Quiz Generator states
    private val _isAiQuizGenerating = MutableStateFlow(false)
    val isAiQuizGenerating: StateFlow<Boolean> = _isAiQuizGenerating.asStateFlow()

    init {
        resetLocalQuiz()
    }

    fun resetLocalQuiz() {
        val filtered = OfflineData.quizQuestions.filter {
            it.classLevel == _selectedClass.value && it.subject == _selectedSubject.value
        }.shuffled()
        
        _activeQuestions.value = filtered.ifEmpty { 
            // Fallback questions if specific subject is empty for that class
            OfflineData.quizQuestions.shuffled().take(3)
        }
        _currentQuizIndex.value = 0
        _selectedOptionIndex.value = null
        _isOptionSubmitted.value = false
        _score.value = 0
    }

    fun selectQuizOption(index: Int) {
        if (_isOptionSubmitted.value) return
        _selectedOptionIndex.value = index
    }

    fun submitQuizOption() {
        val curIndex = _selectedOptionIndex.value ?: return
        val currentQ = _activeQuestions.value.getOrNull(_currentQuizIndex.value) ?: return

        _isOptionSubmitted.value = true
        if (curIndex == currentQ.correctIndex) {
            _score.value += 1
        }
    }

    fun nextQuizQuestion() {
        _selectedOptionIndex.value = null
        _isOptionSubmitted.value = false
        _currentQuizIndex.value += 1
    }

    // Generate custom MCQ quiz via AI! This makes the learning experience fully smart and tailored
    fun generateAiQuiz(topic: String) {
        if (topic.isBlank() || _isAiQuizGenerating.value) return
        
        _isAiQuizGenerating.value = true
        _tutorError.value = null

        viewModelScope.launch {
            try {
                val apiKey = BuildConfig.GEMINI_API_KEY
                
                val prompt = """
                    Class '${_selectedClass.value}' এর '${_selectedSubject.value}' বিষয়ের '${topic}' বিষয়বস্তুর ওপর ৫টি বহু নির্বাচনী প্রশ্ন (MCQ/Quiz) তৈরি করো। 
                    নিচের সঠিক JSON ফরম্যাটের একটি তালিকা রিটার্ন করো। প্রতিটি প্রশ্নের ৪টি অপশন এবং সঠিক উত্তরের ইনডেক্স থাকতে হবে। 

                    প্রতিক্রিয়াটি কেবলমাত্র নিচের কাঠামোর একটি বৈধ JSON তালিকা হতে হবে, অন্য কোনো অতিরিক্ত ব্যাখ্যা বা টেক্সট যোগ করবে না:
                    [
                      {
                        "question": "প্রশ্ন এখানে...",
                        "options": ["ক অপশন", "খ অপশন", "গ অপশন", "ঘ অপশন"],
                        "correctIndex": 0,
                        "explanation": "ব্যাখ্যা এখানে..."
                      }
                    ]
                    
                    নিশ্চিত করো যে সঠিক উত্তর ইনডেক্স সঠিক এবং প্রশ্নগুলো শিক্ষামূলক বাংলা ভাষায়।
                """.trimIndent()

                val request = GenerateContentRequest(
                    contents = listOf(Content(parts = listOf(Part(text = prompt)))),
                    generationConfig = com.example.network.GenerationConfig(
                        responseMimeType = "application/json"
                    )
                )

                val response = withContext(Dispatchers.IO) {
                    GeminiApiClient.service.generateContent(apiKey, request)
                }

                val jsonResponse = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (jsonResponse != null) {
                    // We parse the generated JSON quiz lists using Moshi!
                    val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
                    val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, GeneratedQuizQ::class.java)
                    val adapter: JsonAdapter<List<GeneratedQuizQ>> = moshi.adapter(type)
                    val list = adapter.fromJson(jsonResponse)
                    
                    if (!list.isNullOrEmpty()) {
                        val mapped = list.mapIndexed { i, gq ->
                            QuizQuestion(
                                id = "ai_q_$i",
                                classLevel = _selectedClass.value,
                                subject = _selectedSubject.value,
                                question = gq.question,
                                options = gq.options,
                                correctIndex = gq.correctIndex,
                                explanation = gq.explanation
                            )
                        }
                        
                        _activeQuestions.value = mapped
                        _currentQuizIndex.value = 0
                        _selectedOptionIndex.value = null
                        _isOptionSubmitted.value = false
                        _score.value = 0
                    } else {
                        throw Exception("Could not parse AI Quiz list")
                    }
                } else {
                    throw Exception("Empty AI Quiz content")
                }

            } catch (e: Exception) {
                _tutorError.value = "এআই কুইজ তৈরি ব্যর্থ হয়েছে। সাধারণ কুইজ চালু করা হলো।"
                resetLocalQuiz()
            } finally {
                _isAiQuizGenerating.value = false
            }
        }
    }
}

@com.squareup.moshi.JsonClass(generateAdapter = true)
data class GeneratedQuizQ(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

class MainViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
