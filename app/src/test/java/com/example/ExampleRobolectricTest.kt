package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.SkillType
import com.example.core.model.WordMasteryStage
import com.example.data.local.PreferencesManager
import com.example.data.local.TutorRepository
import com.example.data.local.UzEngDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: UzEngDatabase
    private lateinit var repository: TutorRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, UzEngDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TutorRepository(db, PreferencesManager(context))
        runBlocking { repository.ensureInitialized() }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("UzEng AI", appName)
    }

    @Test
    fun `checkpoint saves and restores exact lesson step`() = runBlocking {
        repository.saveCheckpoint(
            lessonId = "lesson_101",
            activityType = "DAILY_LESSON",
            activityId = "stage_3",
            activityTitle = "Salomlashish va tanishuv",
            step = 3,
            totalSteps = 6,
            stateJson = """{"last_tutor_message":"Endi gap tuzamiz"}"""
        )

        val restored = repository.activeCheckpointFlow.first()
        assertNotNull(restored)
        assertEquals("lesson_101", restored?.lessonId)
        assertEquals(3, restored?.step)
        assertEquals("Salomlashish va tanishuv", restored?.activityTitle)
    }

    @Test
    fun `vocabulary mastery cannot reach MASTERED from translation match alone`() = runBlocking {
        val word = repository.vocabularyFlow.first().first()
        repeat(5) {
            repository.recordWordPractice(word.wordId, isCorrect = true, contextType = "match")
        }
        val afterMatch = repository.vocabularyFlow.first().first { it.wordId == word.wordId }
        assertNotEquals(WordMasteryStage.MASTERED.name, afterMatch.masteryStage)

        // Now add sentence + conversation evidence
        repository.recordWordPractice(word.wordId, isCorrect = true, contextType = "sentence")
        repository.recordWordPractice(word.wordId, isCorrect = true, contextType = "conversation")
        val afterActiveUse = repository.vocabularyFlow.first().first { it.wordId == word.wordId }
        assertEquals(WordMasteryStage.MASTERED.name, afterActiveUse.masteryStage)
    }

    @Test
    fun `skill assessment records evidence count cleanly`() = runBlocking {
        repository.recordSkillEvidence(SkillType.SPEAKING, 85, "Test speaking turn")
        val speaking = repository.skillAssessmentsFlow.first().first { it.skillType == SkillType.SPEAKING.name }
        assertEquals(1, speaking.evidenceCount)
        assertEquals(85, speaking.scorePercent)
    }
}
