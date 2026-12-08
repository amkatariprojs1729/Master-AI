package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MasterAiEngine
import com.example.model.GeneratedRoadmap
import com.example.model.JourneyMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SubjectRoadmapUiState {
    data object Idle : SubjectRoadmapUiState
    data class Loading(val subjectName: String) : SubjectRoadmapUiState
    data class Success(
        val subjectName: String,
        val level: String,
        val roadmap: GeneratedRoadmap
    ) : SubjectRoadmapUiState
    data class Error(
        val subjectName: String,
        val message: String
    ) : SubjectRoadmapUiState
}

class SubjectRoadmapGeneratorViewModel(
    private val aiEngine: MasterAiEngine = MasterAiEngine()
) : ViewModel() {

    private companion object {
        const val TAG = "SubjectRoadmapGenVM"
    }

    private val _uiState = MutableStateFlow<SubjectRoadmapUiState>(SubjectRoadmapUiState.Idle)
    val uiState: StateFlow<SubjectRoadmapUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var lastRequestedKey: Pair<String, String>? = null

    fun generateRoadmap(
        subjectName: String,
        level: String = "Beginner",
        forceRefresh: Boolean = false
    ) {
        val cleanSubject = subjectName.trim()
        if (cleanSubject.isEmpty()) {
            _uiState.value = SubjectRoadmapUiState.Error(
                subjectName = "",
                message = "Please enter a subject name to generate a roadmap."
            )
            return
        }

        val cleanLevel = level.trim().ifBlank { "Beginner" }
        val requestKey = cleanSubject.lowercase() to cleanLevel.lowercase()
        val current = _uiState.value
        if (!forceRefresh &&
            lastRequestedKey == requestKey &&
            (current is SubjectRoadmapUiState.Loading || current is SubjectRoadmapUiState.Success)
        ) {
            return
        }

        lastRequestedKey = requestKey
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = SubjectRoadmapUiState.Loading(cleanSubject)
            try {
                val roadmap = aiEngine.generateRoadmap(
                    subjectOrExam = cleanSubject,
                    mode = JourneyMode.MASTERY,
                    level = cleanLevel,
                    goal = "Build deep, step-by-step mastery of $cleanSubject from fundamentals to applied proficiency.",
                    examDate = "",
                    targetScore = "",
                    dailyHours = 1.5,
                    diagnosticSummary = ""
                )
                if (roadmap.topics.isEmpty()) {
                    _uiState.value = SubjectRoadmapUiState.Error(
                        subjectName = cleanSubject,
                        message = "Gemini returned an empty roadmap. Please try again."
                    )
                } else {
                    _uiState.value = SubjectRoadmapUiState.Success(
                        subjectName = cleanSubject,
                        level = cleanLevel,
                        roadmap = roadmap
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Roadmap generation timed out for $cleanSubject", e)
                lastRequestedKey = null
                _uiState.value = SubjectRoadmapUiState.Error(
                    subjectName = cleanSubject,
                    message = "Generation timed out after 60 seconds. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate roadmap for $cleanSubject: ${e::class.simpleName} | cause=${e.cause}", e)
                lastRequestedKey = null
                _uiState.value = SubjectRoadmapUiState.Error(
                    subjectName = cleanSubject,
                    message = MasterAiEngine.describeError(e, "Failed to generate roadmap with Gemini.")
                )
            }
        }
    }

    fun reset() {
        activeJob?.cancel()
        lastRequestedKey = null
        _uiState.value = SubjectRoadmapUiState.Idle
    }
}
