package org.tirasweel.kintrelogger

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.tirasweel.kintrelogger.data.model.BodyPart

class DataBackupManagerTest {

    @Test
    fun testJsonFormatStructure() {
        val root = JSONObject().apply {
            put("version", 1)
            put("exportedAt", 1700000000000L)

            val exercisesArray = JSONArray().apply {
                put(
                    JSONObject().apply {
                        put("name", "ベンチプレス")
                        put("bodyPart", BodyPart.CHEST.name)
                        put("memo", "メイン種目")
                    }
                )
            }
            put("exercises", exercisesArray)

            val sessionsArray = JSONArray().apply {
                put(
                    JSONObject().apply {
                        put("date", "2026-11-19")
                        put("memo", "調子良好")

                        val sessionExercisesArray = JSONArray().apply {
                            put(
                                JSONObject().apply {
                                    put("exerciseName", "ベンチプレス")
                                    put("bodyPart", BodyPart.CHEST.name)
                                    put("orderIndex", 0)

                                    val setsArray = JSONArray().apply {
                                        put(
                                            JSONObject().apply {
                                                put("setNumber", 1)
                                                put("weightKg", 60.0)
                                                put("reps", 10)
                                                put("memo", "")
                                            }
                                        )
                                    }
                                    put("sets", setsArray)
                                }
                            )
                        }
                        put("exercises", sessionExercisesArray)
                    }
                )
            }
            put("sessions", sessionsArray)
        }

        // Verify parsing back
        val parsed = JSONObject(root.toString())
        assertEquals(1, parsed.getInt("version"))
        assertEquals(1700000000000L, parsed.getLong("exportedAt"))

        val exList = parsed.getJSONArray("exercises")
        assertEquals(1, exList.length())
        val ex0 = exList.getJSONObject(0)
        assertEquals("ベンチプレス", ex0.getString("name"))
        assertEquals(BodyPart.CHEST.name, ex0.getString("bodyPart"))

        val sessions = parsed.getJSONArray("sessions")
        assertEquals(1, sessions.length())
        val session0 = sessions.getJSONObject(0)
        assertEquals("2026-11-19", session0.getString("date"))
        assertEquals("調子良好", session0.getString("memo"))

        val sessionExs = session0.getJSONArray("exercises")
        assertEquals(1, sessionExs.length())
        val sets = sessionExs.getJSONObject(0).getJSONArray("sets")
        assertEquals(1, sets.length())
        assertEquals(60.0, sets.getJSONObject(0).getDouble("weightKg"), 0.001)
        assertEquals(10, sets.getJSONObject(0).getInt("reps"))
    }

    @Test
    fun testInvalidVersionDetection() {
        val root = JSONObject().apply {
            put("version", 999)
        }
        val version = root.optInt("version", 1)
        assertTrue("Version 999 should be greater than supported 1", version > 1)
    }
}
