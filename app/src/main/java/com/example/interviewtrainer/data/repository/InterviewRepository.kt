package com.example.interviewtrainer.data.repository

import android.content.Context
import com.example.interviewtrainer.data.model.*
import com.example.interviewtrainer.data.remote.QuestionApiService
import com.google.gson.Gson
import kotlinx.coroutines.delay

class InterviewRepository(private val context: Context? = null) {

    private val apiService = QuestionApiService.create()
    private val gson = Gson()
    private var cachedQuestionBank: QuestionBankResponse? = null

    private var currentSessionQuestions: List<QuestionDto> = emptyList()
    private var questionIndex = 0

    suspend fun fetchQuestionBank(rawGistUrl: String, forceRefresh: Boolean = false): QuestionBankResponse {
        if (cachedQuestionBank != null && !forceRefresh) {
            return cachedQuestionBank!!
        }

        // 1. Încercăm mai întâi să citim instant din app/src/main/assets/questions.json (0ms latență, merge offline)
        val localBank = context?.let { ctx ->
            runCatching {
                val jsonString = ctx.assets.open("questions.json").bufferedReader().use { it.readText() }
                gson.fromJson(jsonString, QuestionBankResponse::class.java)
            }.getOrNull()
        }

        if (localBank != null) {
            cachedQuestionBank = localBank
        }

        // 2. Încercăm sincronizarea cu Gist-ul (dacă ai modificat ceva pe GitHub și ai internet)
        val remoteBank = runCatching {
            apiService.getQuestionBank(rawGistUrl)
        }.getOrNull()

        if (remoteBank != null && remoteBank.domains.isNotEmpty()) {
            cachedQuestionBank = remoteBank
        }

        return cachedQuestionBank ?: QuestionBankResponse(domains = emptyList())
    }

    suspend fun startInterview(
        config: InterviewConfig,
        rawGistUrl: String,
        customQuestions: List<QuestionDto> = emptyList()
    ): Pair<String, QuestionDto?> {
        delay(250)
        val bank = fetchQuestionBank(rawGistUrl)

        val domain = bank.domains.find { it.name == config.domain }
        val spec = domain?.specializations?.find { it.name == config.specialization }
        val role = spec?.roles?.find { it.title == config.role }

        val remoteQuestions = role?.questions ?: emptyList()
        currentSessionQuestions = (customQuestions + remoteQuestions.shuffled()).take(config.questionLimit)
        questionIndex = 0

        return if (currentSessionQuestions.isNotEmpty()) {
            val q0 = currentSessionQuestions[0]
            val qText = if (config.language == "Engleză") q0.questionEn else q0.questionRo
            val greeting = if (config.language == "Engleză")
                "Hello! I will be your interviewer for ${config.role} (${config.experienceLevel}).\n\nQuestion #1: $qText"
            else
                "Salut! Voi fi intervievatorul tău pentru poziția de ${config.role} (${config.experienceLevel}).\n\nÎntrebarea #1: $qText"

            Pair(greeting, q0)
        } else {
            Pair("Nu s-au găsit întrebări pentru această poziție.", null)
        }
    }

    suspend fun sendMessage(userMessage: String, config: InterviewConfig): Pair<String, QuestionDto?> {
        delay(400)
        questionIndex++
        val isEn = config.language == "Engleză"

        return if (questionIndex < currentSessionQuestions.size) {
            val qNext = currentSessionQuestions[questionIndex]
            val qText = if (isEn) qNext.questionEn else qNext.questionRo
            val text = if (isEn) "Thank you.\n\nQuestion #${questionIndex + 1}: $qText"
            else "Am înregistrat răspunsul tău.\n\nÎntrebarea #${questionIndex + 1}: $qText"
            Pair(text, qNext)
        } else {
            val text = if (isEn) "You have completed all questions! Click 'Finish' to view your report."
            else "Ai parcurs toate întrebările! Apasă pe 'Încheie' pentru a genera raportul evaluat."
            Pair(text, null)
        }
    }

    fun getHintForCurrentQuestion(language: String): String {
        val q = currentSessionQuestions.getOrNull(questionIndex) ?: return ""
        return if (language == "Engleză") q.hintEn else q.hintRo
    }

    fun generateReport(messages: List<ChatMessage>, language: String): InterviewReport {
        val userMessages = messages.filter { it.role == MessageRole.USER }
        val isEn = language == "Engleză"

        if (userMessages.isEmpty()) {
            return InterviewReport(
                score = 0,
                summary = if (isEn) "No user responses recorded." else "Nu au fost înregistrate răspunsuri.",
                strengths = emptyList(),
                improvements = listOf(if (isEn) "Try answering the questions in detail." else "Răspunde mai detaliat la întrebări.")
            )
        }

        val pairedEntries = mutableListOf<Pair<QuestionDto, String>>()
        var activeQuestion: QuestionDto? = null
        val activeAnswers = mutableListOf<String>()

        for (msg in messages) {
            if (msg.role == MessageRole.INTERVIEWER && msg.questionData != null) {
                if (activeQuestion != null && activeAnswers.isNotEmpty()) {
                    pairedEntries.add(activeQuestion to activeAnswers.joinToString("\n"))
                }
                activeQuestion = msg.questionData
                activeAnswers.clear()
            } else if (msg.role == MessageRole.USER && activeQuestion != null) {
                activeAnswers.add(msg.text.trim())
            }
        }
        if (activeQuestion != null && activeAnswers.isNotEmpty()) {
            pairedEntries.add(activeQuestion to activeAnswers.joinToString("\n"))
        }

        val finalPairs: List<Pair<QuestionDto, String>> = if (pairedEntries.isNotEmpty()) {
            pairedEntries
        } else {
            currentSessionQuestions.mapIndexedNotNull { idx, q ->
                val ans = userMessages.getOrNull(idx)?.text ?: return@mapIndexedNotNull null
                q to ans
            }
        }

        var matchedKeywordsCount = 0
        var totalKeywords = 0
        val questionReviews = mutableListOf<QuestionReview>()

        finalPairs.forEach { (question, userAns) ->
            val userAnsLower = userAns.lowercase()
            val keywords = if (isEn) question.keywordsEn else question.keywordsRo
            totalKeywords += keywords.size

            val matched = mutableListOf<String>()
            val missed = mutableListOf<String>()

            keywords.forEach { kw ->
                if (userAnsLower.contains(kw.lowercase())) {
                    matched.add(kw)
                    matchedKeywordsCount++
                } else {
                    missed.add(kw)
                }
            }

            questionReviews.add(
                QuestionReview(
                    questionId = question.id,
                    questionText = if (isEn) question.questionEn else question.questionRo,
                    userResponse = if (userAns.isBlank()) (if (isEn) "No answer provided" else "Fără răspuns") else userAns,
                    referenceAnswer = if (isEn) question.referenceAnswerEn else question.referenceAnswerRo,
                    matchedKeywords = matched,
                    missedKeywords = missed,
                    interviewerTip = if (isEn) question.interviewerTipEn else question.interviewerTipRo
                )
            )
        }

        val calculatedScore = if (totalKeywords > 0) {
            ((matchedKeywordsCount.toDouble() / totalKeywords) * 100).toInt().coerceIn(20, 98)
        } else 50

        val summaryText = when {
            calculatedScore >= 80 -> if (isEn) "Excellent technical proficiency!" else "Cunoștințe tehnice excelente!"
            calculatedScore >= 50 -> if (isEn) "Solid understanding, room for specific details." else "Răspunsuri bune, dar este loc de mai multe detalii tehnice."
            else -> if (isEn) "Needs further preparation on core concepts." else "Necesită mai multă pregătire pe concepte fundamentale."
        }

        return InterviewReport(
            score = calculatedScore,
            summary = summaryText,
            strengths = if (calculatedScore >= 70) listOf(if (isEn) "Used correct terminology" else "Terminologie tehnică corectă") else emptyList(),
            improvements = if (calculatedScore < 70) listOf(if (isEn) "Include missing keywords" else "Include cuvintele cheie omise") else emptyList(),
            reviews = questionReviews
        )
    }
}